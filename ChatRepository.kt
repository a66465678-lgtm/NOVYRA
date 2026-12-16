package com.example.novyra

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import android.util.Log

data class ChatMessage(
    val id: String = "",
    val senderUid: String = "",
    val text: String = "",
    val createdAt: Long = 0L,
    val deletedFor: List<String> = emptyList(),
    val type: String = "text"
)

class ChatRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val chats = db.collection("chats")

    fun getChatId(firstUid: String, secondUid: String): String {
        return listOf(firstUid, secondUid)
            .sorted()
            .joinToString("_")
    }

    fun ensureChat(
        myUid: String,
        friendUid: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        if (myUid.isBlank() || friendUid.isBlank() || myUid == friendUid) {
            onResult(Result.failure(IllegalArgumentException("Не удалось определить участников чата.")))
            return
        }
        val chatId = getChatId(myUid, friendUid)
        val chatRef = chats.document(chatId)
        chatRef.get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    onResult(Result.success(Unit))
                } else {
                    chatRef.set(mapOf("participants" to listOf(myUid, friendUid).sorted()))
                        .addOnSuccessListener { onResult(Result.success(Unit)) }
                        .addOnFailureListener { onResult(Result.failure(it)) }
                }
            }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun listenMessages(
        chatId: String,
        onChanged: (List<ChatMessage>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {

        return chats.document(chatId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                val result = snapshot?.documents?.map { document ->
                    ChatMessage(
                        id = document.id,
                        senderUid = document.getString("senderUid").orEmpty(),
                        text = document.getString("text").orEmpty(),
                        createdAt = document.getTimestamp("createdAt")
                            ?.toDate()?.time ?: 0L,
                        deletedFor = (document.get("deletedFor") as? List<*>)
                            ?.filterIsInstance<String>().orEmpty(),
                        type = document.getString("type").orEmpty().ifBlank { "text" }
                    )
                }.orEmpty()

                onChanged(result)
            }
    }

    /**
     * Adds one durable missed-call event to the recipient's personal chat.
     * The deterministic message ID prevents duplicate events for the same call.
     */
    fun createMissedCallEvent(
        callId: String,
        chatId: String,
        callerUid: String,
        calleeUid: String,
        callCreatedAt: com.google.firebase.Timestamp
    ) {
        if (callId.isBlank() || chatId.isBlank() || callerUid.isBlank() ||
            calleeUid.isBlank() || callerUid == calleeUid ||
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid != calleeUid
        ) return

        val chatRef = chats.document(chatId)
        val messageRef = chatRef.collection("messages").document("missed_call_$callId")

        messageRef.get()
            .addOnSuccessListener { existing ->
                if (existing.exists()) return@addOnSuccessListener

                val batch = db.batch()
                batch.set(
                    messageRef,
                    mapOf(
                        "senderUid" to callerUid,
                        "text" to "Пропущенный звонок",
                        "type" to "missed_call",
                        "callId" to callId,
                        "createdAt" to callCreatedAt,
                        // The caller started this call, so the event is shown only to the recipient.
                        "deletedFor" to listOf(callerUid)
                    )
                )
                batch.set(
                    chatRef,
                    mapOf(
                        "lastMessage" to "Пропущенный звонок",
                        "lastSenderUid" to calleeUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
                batch.commit()
                    .addOnSuccessListener {
                        Log.i("NOVYRA_MISSED_CALL", "Missed-call event saved: $callId")
                        PushNotificationSender.send(
                            type = "chat",
                            chatId = chatId,
                            messageId = messageRef.id
                        )
                    }
                    .addOnFailureListener { error ->
                        Log.e("NOVYRA_MISSED_CALL", "Could not save missed-call event. Check Firestore rules.", error)
                    }
            }
            .addOnFailureListener { error ->
                Log.e("NOVYRA_MISSED_CALL", "Could not check existing missed-call event.", error)
            }
    }

    fun sendMessage(
        myUid: String,
        friendUid: String,
        text: String,
        onResult: (Result<Unit>) -> Unit
    ) {

        val cleanText = text.trim()

        if (myUid.isBlank() || friendUid.isBlank() || myUid == friendUid) {
            onResult(
                Result.failure(
                    Exception("Не удалось определить собеседников.")
                )
            )
            return
        }

        if (cleanText.isBlank()) {
            onResult(Result.failure(Exception("Введите сообщение.")))
            return
        }

        if (cleanText.length > 4000) {
            onResult(Result.failure(Exception("Сообщение слишком длинное.")))
            return
        }

        val chatId = getChatId(myUid, friendUid)
        val chatRef = chats.document(chatId)
        val messageRef = chatRef.collection("messages").document()

        val participants = listOf(myUid, friendUid).sorted()

        val batch = db.batch()

        batch.set(
            chatRef,
            mapOf(
                "participants" to participants,
                "lastMessage" to cleanText,
                "lastSenderUid" to myUid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )

        batch.set(
            messageRef,
            mapOf(
                "senderUid" to myUid,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit()
            .addOnSuccessListener {

                PushNotificationSender.send(
                    type = "chat",
                    chatId = chatId,
                    messageId = messageRef.id
                )

                onResult(Result.success(Unit))
            }
            .addOnFailureListener { error ->
                onResult(Result.failure(error))
            }
    }
    fun deleteForMe(
        chatId: String,
        message: ChatMessage,
        myUid: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        if (myUid.isBlank() || message.id.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Не удалось определить сообщение.")))
            return
        }

        chats.document(chatId).collection("messages").document(message.id)
            .update("deletedFor", FieldValue.arrayUnion(myUid))
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun deleteForEveryone(
        chatId: String,
        message: ChatMessage,
        myUid: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        if (myUid.isBlank() || message.senderUid != myUid) {
            onResult(Result.failure(SecurityException("Можно удалить у всех только своё сообщение.")))
            return
        }
        if (message.createdAt <= 0L ||
            System.currentTimeMillis() - message.createdAt > 24L * 60L * 60L * 1000L
        ) {
            onResult(Result.failure(IllegalStateException("Прошло больше 24 часов. Удаление у всех недоступно.")))
            return
        }

        val parentRef = chats.document(chatId)
        parentRef.collection("messages").document(message.id)
            .delete()
            .addOnSuccessListener {
                // Remove the deleted text from the conversation preview too,
                // but only if this exact message is still the latest one.
                parentRef.get()
                    .addOnSuccessListener { parent ->
                        val parentUpdatedAt = parent.getTimestamp("updatedAt")
                            ?.toDate()?.time ?: 0L
                        val isCurrentPreview = parent.getString("lastMessage") == message.text &&
                            parent.getString("lastSenderUid") == myUid &&
                            parentUpdatedAt == message.createdAt
                        if (isCurrentPreview) {
                            parentRef.update(
                                mapOf(
                                    "lastMessage" to "Сообщение удалено",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).addOnCompleteListener {
                                onResult(Result.success(Unit))
                            }
                        } else {
                            onResult(Result.success(Unit))
                        }
                    }
                    .addOnFailureListener {
                        // The message itself has already been deleted successfully.
                        onResult(Result.success(Unit))
                    }
            }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }
}
