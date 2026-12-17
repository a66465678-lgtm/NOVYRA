package com.example.novyra

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

data class ChatPreview(
    val chatId: String = "",
    val friendUid: String = "",
    val lastMessage: String = "",
    val updatedAt: Long = 0L,
    val unread: Boolean = false
)

data class ChatMessage(
    val id: String = "",
    val senderUid: String = "",
    val text: String = "",
    val createdAt: Long = 0L,
    val deletedFor: List<String> = emptyList()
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

    fun listenMyChatPreviews(
        uid: String,
        onChanged: (List<ChatPreview>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return chats.whereArrayContains("participants", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }
                val result = snapshot?.documents?.mapNotNull { document ->
                    val participants = (document.get("participants") as? List<*>)
                        ?.filterIsInstance<String>().orEmpty()
                    val friendUid = participants.firstOrNull { it != uid } ?: return@mapNotNull null
                    val updatedAt = document.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
                    val readAt = (document.get("readAt") as? Map<*, *>)
                        ?.get(uid) as? com.google.firebase.Timestamp
                    val readAtMillis = readAt?.toDate()?.time ?: 0L
                    ChatPreview(
                        chatId = document.id,
                        friendUid = friendUid,
                        lastMessage = document.getString("lastMessage").orEmpty(),
                        updatedAt = updatedAt,
                        unread = !document.getString("lastSenderUid").isNullOrBlank() &&
                            document.getString("lastSenderUid") != uid &&
                            updatedAt > 0L && updatedAt > readAtMillis
                    )
                }.orEmpty().sortedByDescending { it.updatedAt }
                onChanged(result)
            }
    }

    fun markRead(chatId: String, uid: String) {
        if (chatId.isBlank() || uid.isBlank()) return
        chats.document(chatId).update("readAt.$uid", FieldValue.serverTimestamp())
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
                            ?.filterIsInstance<String>().orEmpty()
                    )
                }.orEmpty()

                onChanged(result)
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
                "lastMessage" to if (cleanText.startsWith("__NOVYRA_ATTACHMENT__:")) "📎 Вложение" else cleanText,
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
    fun deleteManyForMe(
        chatId: String,
        messages: List<ChatMessage>,
        myUid: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        if (myUid.isBlank() || messages.isEmpty() || messages.any { it.id.isBlank() }) {
            onResult(Result.failure(IllegalArgumentException("Не удалось определить выбранные сообщения.")))
            return
        }

        val chunks = messages.distinctBy { it.id }.chunked(450)
        fun commitChunk(index: Int) {
            if (index >= chunks.size) {
                onResult(Result.success(Unit))
                return
            }
            val batch = db.batch()
            chunks[index].forEach { message ->
                batch.update(
                    chats.document(chatId).collection("messages").document(message.id),
                    "deletedFor",
                    FieldValue.arrayUnion(myUid)
                )
            }
            batch.commit()
                .addOnSuccessListener { commitChunk(index + 1) }
                .addOnFailureListener { onResult(Result.failure(it)) }
        }
        commitChunk(0)
    }

    fun deleteManyForEveryone(
        chatId: String,
        messages: List<ChatMessage>,
        myUid: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        val selected = messages.distinctBy { it.id }
        val maxAge = 24L * 60L * 60L * 1000L
        if (myUid.isBlank() || selected.isEmpty() || selected.any {
                it.id.isBlank() || it.senderUid != myUid ||
                    it.createdAt <= 0L ||
                    System.currentTimeMillis() - it.createdAt > maxAge
            }
        ) {
            onResult(Result.failure(SecurityException("Удалить у всех можно только свои сообщения, отправленные не более 24 часов назад.")))
            return
        }

        val parentRef = chats.document(chatId)
        val chunks = selected.chunked(450)
        fun commitChunk(index: Int) {
            if (index >= chunks.size) {
                parentRef.get()
                    .addOnSuccessListener { parent ->
                        val parentUpdatedAt = parent.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
                        val removedLatest = selected.any { message ->
                            parent.getString("lastMessage") == message.text &&
                                parent.getString("lastSenderUid") == myUid &&
                                parentUpdatedAt == message.createdAt
                        }
                        if (removedLatest) {
                            parentRef.update(
                                mapOf(
                                    "lastMessage" to "Сообщение удалено",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).addOnCompleteListener { onResult(Result.success(Unit)) }
                        } else {
                            onResult(Result.success(Unit))
                        }
                    }
                    .addOnFailureListener { onResult(Result.success(Unit)) }
                return
            }

            val batch = db.batch()
            chunks[index].forEach { message ->
                batch.delete(parentRef.collection("messages").document(message.id))
            }
            batch.commit()
                .addOnSuccessListener { commitChunk(index + 1) }
                .addOnFailureListener { onResult(Result.failure(it)) }
        }
        commitChunk(0)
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
