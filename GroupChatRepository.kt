
package com.example.novyra

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

data class GroupChat(
    val id: String = "",
    val name: String = "",
    val memberUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val updatedAt: Long = 0L,
    val lastSenderUid: String = "",
    val unread: Boolean = false
)

data class GroupChatMessage(
    val id: String = "",
    val senderUid: String = "",
    val text: String = "",
    val createdAt: Long = 0L,
    val deletedFor: List<String> = emptyList(),
    val type: String = "",
    val senderName: String = "",
    val senderSurname: String = "",
    val senderAvatarUrl: String = ""
)

class GroupChatRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val groups = db.collection("groups")

    fun listenMyGroups(
        uid: String,
        onChanged: (List<GroupChat>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {

        return groups
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                val result = snapshot?.documents
                    ?.map { d ->
                        GroupChat(
                            id = d.id,
                            name = d.getString("name").orEmpty(),
                            memberUids = (d.get("memberUids") as? List<*>)
                                ?.filterIsInstance<String>()
                                .orEmpty(),
                            lastMessage = d.getString("lastMessage").orEmpty(),
                            lastSenderUid = d.getString("lastSenderUid").orEmpty(),
                            updatedAt = if (d.getString("lastSenderUid").isNullOrBlank()) 0L
                                else d.getTimestamp("updatedAt")?.toDate()?.time ?: 0L,
                            unread = !d.getString("lastSenderUid").isNullOrBlank() &&
                                d.getString("lastSenderUid") != uid &&
                                (d.getTimestamp("updatedAt")?.toDate()?.time ?: 0L) >
                                (((d.get("readAt") as? Map<*, *>)?.get(uid) as? com.google.firebase.Timestamp)
                                    ?.toDate()?.time ?: 0L)
                        )
                    }
                    .orEmpty()
                    .sortedByDescending { it.updatedAt }

                onChanged(result)
            }
    }

    fun markRead(groupId: String, uid: String) {
        if (groupId.isBlank() || uid.isBlank()) return
        groups.document(groupId).update("readAt.$uid", FieldValue.serverTimestamp())
    }

    fun createGroup(
        name: String,
        creatorUid: String,
        memberUids: List<String>,
        onResult: (Result<Unit>) -> Unit
    ) {

        val cleanName = name.trim()

        val members = (memberUids + creatorUid)
            .filter { it.isNotBlank() }
            .distinct()

        if (cleanName.isBlank()) {
            onResult(
                Result.failure(
                    IllegalArgumentException("Укажи название группы.")
                )
            )
            return
        }

        if (creatorUid.isBlank()) {
            onResult(
                Result.failure(
                    IllegalArgumentException("Не удалось определить создателя группы.")
                )
            )
            return
        }

        if (members.size < 2) {
            onResult(
                Result.failure(
                    IllegalArgumentException("Добавь хотя бы одного друга.")
                )
            )
            return
        }

        groups.add(
            mapOf(
                "name" to cleanName,
                "creatorUid" to creatorUid,
                "memberUids" to members,
                "lastMessage" to "Группа создана",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
            .addOnSuccessListener {
                onResult(Result.success(Unit))
            }
            .addOnFailureListener {
                onResult(Result.failure(it))
            }
    }

    fun listenMessages(
        groupId: String,
        onChanged: (List<GroupChatMessage>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {

        return groups.document(groupId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                val messages = snapshot?.documents
                    ?.map { d ->
                        GroupChatMessage(
                            id = d.id,
                            senderUid = d.getString("senderUid").orEmpty(),
                            text = d.getString("text").orEmpty(),
                            createdAt = d.getTimestamp("createdAt")
                                ?.toDate()?.time ?: 0L,
                            deletedFor = (d.get("deletedFor") as? List<*>)
                                ?.filterIsInstance<String>().orEmpty(),
                            type = d.getString("type").orEmpty(),
                            senderName = d.getString("senderName").orEmpty(),
                            senderSurname = d.getString("senderSurname").orEmpty(),
                            senderAvatarUrl = d.getString("senderAvatarUrl").orEmpty()
                        )
                    }
                    .orEmpty()

                onChanged(messages)
            }
    }

    fun sendMessage(
        group: GroupChat,
        senderUid: String,
        text: String,
        onResult: (Result<Unit>) -> Unit
    ) {

        val clean = text.trim()

        if (senderUid.isBlank() || senderUid !in group.memberUids) {
            onResult(
                Result.failure(
                    SecurityException("Нет доступа к этой группе.")
                )
            )
            return
        }

        if (clean.isBlank() || clean.length > 4000) {
            onResult(
                Result.failure(
                    IllegalArgumentException("Проверь текст сообщения.")
                )
            )
            return
        }

        val groupRef = groups.document(group.id)
        val messageRef = groupRef.collection("messages").document()

        val batch = db.batch()

        batch.set(
            groupRef,
            mapOf(
                "lastMessage" to if (clean.startsWith("__NOVYRA_ATTACHMENT__:")) "📎 Вложение" else clean,
                "lastSenderUid" to senderUid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )

        batch.set(
            messageRef,
            mapOf(
                "senderUid" to senderUid,
                "text" to clean,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit()
            .addOnSuccessListener {

                PushNotificationSender.send(
                    type = "group",
                    chatId = group.id,
                    messageId = messageRef.id
                )

                onResult(Result.success(Unit))
            }
            .addOnFailureListener { error ->
                onResult(Result.failure(error))
            }
    }
    fun leaveGroup(
        group: GroupChat,
        uid: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        if (uid.isBlank() || uid !in group.memberUids) {
            onResult(Result.failure(SecurityException("Ты уже не состоишь в этой группе.")))
            return
        }

        db.collection("users").document(uid).get()
            .addOnSuccessListener { profile ->
                val name = profile.getString("name").orEmpty()
                val surname = profile.getString("surname").orEmpty()
                val avatarUrl = profile.getString("avatarUrl").orEmpty()
                val groupRef = groups.document(group.id)
                val eventRef = groupRef.collection("messages").document()
                val batch = db.batch()

                batch.update(groupRef, mapOf(
                    "memberUids" to FieldValue.arrayRemove(uid),
                    "lastMessage" to "Участник вышел(а) из группы",
                    "lastSenderUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                batch.set(eventRef, mapOf(
                    "senderUid" to uid,
                    "senderName" to name,
                    "senderSurname" to surname,
                    "senderAvatarUrl" to avatarUrl,
                    "text" to "вышел(а) из группы",
                    "type" to "member_left",
                    "createdAt" to FieldValue.serverTimestamp()
                ))

                batch.commit()
                    .addOnSuccessListener { onResult(Result.success(Unit)) }
                    .addOnFailureListener { onResult(Result.failure(it)) }
            }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun deleteManyForMe(
        groupId: String,
        messages: List<GroupChatMessage>,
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
                    groups.document(groupId).collection("messages").document(message.id),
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
        groupId: String,
        messages: List<GroupChatMessage>,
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

        val parentRef = groups.document(groupId)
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
        groupId: String,
        message: GroupChatMessage,
        myUid: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        if (myUid.isBlank() || message.id.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Не удалось определить сообщение.")))
            return
        }

        groups.document(groupId).collection("messages").document(message.id)
            .update("deletedFor", FieldValue.arrayUnion(myUid))
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun deleteForEveryone(
        groupId: String,
        message: GroupChatMessage,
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

        val parentRef = groups.document(groupId)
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
