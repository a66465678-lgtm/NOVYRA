
package com.example.novyra

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class CallRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val calls = db.collection("calls")

    // Создание исходящего звонка
    fun createCall(
        callerUid: String,
        calleeUid: String,
        chatId: String,
        offerSdp: String,
        onResult: (String?, Exception?) -> Unit
    ) {
        val callId = calls.document().id

        val data = hashMapOf<String, Any>(
            "callerUid" to callerUid,
            "calleeUid" to calleeUid,
            "chatId" to chatId,
            "status" to "ringing",
            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
            "offer" to mapOf(
                "type" to "offer",
                "sdp" to offerSdp
            )
        )

        calls.document(callId)
            .set(data)
            .addOnSuccessListener {
                onResult(callId, null)
            }
            .addOnFailureListener {
                onResult(null, it)
            }
    }

    // Принятие звонка
    fun acceptCall(
        callId: String,
        answerSdp: String,
        onResult: (Exception?) -> Unit
    ) {
        calls.document(callId)
            .update(
                mapOf(
                    "status" to "accepted",
                    "answer" to mapOf(
                        "type" to "answer",
                        "sdp" to answerSdp
                    ),
                    "answeredAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener {
                onResult(null)
            }
            .addOnFailureListener {
                onResult(it)
            }
    }

    // Отклонение входящего звонка
    fun rejectCall(
        callId: String,
        onResult: (Exception?) -> Unit
    ) {
        updateStatus(callId, "rejected", onResult)
    }

    // Отмена исходящего звонка
    fun cancelCall(
        callId: String,
        onResult: (Exception?) -> Unit
    ) {
        updateStatus(callId, "cancelled", onResult)
    }

    // Завершение принятого звонка
    fun endCall(
        callId: String,
        onResult: (Exception?) -> Unit
    ) {
        updateStatus(callId, "ended", onResult)
    }

    private fun updateStatus(
        callId: String,
        status: String,
        onResult: (Exception?) -> Unit
    ) {
        val callRef = calls.document(callId)

        // Завершение звонка выполняется атомарно: повторный сигнал
        // отклонения/отмены не может вернуть звонок в состояние ringing.
        db.runTransaction { transaction ->
            val snapshot = transaction.get(callRef)
            if (!snapshot.exists()) {
                throw IllegalStateException("Звонок больше не существует.")
            }

            val currentStatus = snapshot.getString("status").orEmpty()
            if (currentStatus in listOf("rejected", "cancelled", "ended")) {
                return@runTransaction null
            }

            val allowed = when (status) {
                "rejected", "cancelled" -> currentStatus == "ringing"
                "ended" -> currentStatus == "accepted"
                else -> false
            }

            if (!allowed) {
                throw IllegalStateException("Звонок уже завершён или его состояние изменилось.")
            }

            transaction.update(
                callRef,
                mapOf(
                    "status" to status,
                    "endedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            )
            null
        }.addOnSuccessListener {
            onResult(null)
        }.addOnFailureListener {
            onResult(it)
        }
    }

    // Наблюдение за конкретным звонком
    fun observeCall(
        callId: String,
        onChanged: (DocumentSnapshot?) -> Unit
    ): ListenerRegistration {
        return calls.document(callId)
            .addSnapshotListener { snapshot, error ->
                if (error == null) {
                    onChanged(snapshot)
                }
            }
    }

    // Получение входящих звонков
    fun observeIncomingCalls(
        userUid: String,
        onChanged: (List<DocumentSnapshot>) -> Unit
    ): ListenerRegistration {
        return calls
            .whereEqualTo("calleeUid", userUid)
            .whereEqualTo("status", "ringing")
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    onChanged(snapshot.documents)
                }
            }
    }

    // Отправка ICE-кандидата
    fun addIceCandidate(
        callId: String,
        isCaller: Boolean,
        candidate: String,
        sdpMid: String?,
        sdpMLineIndex: Int,
        onResult: (Exception?) -> Unit
    ) {
        val collection = if (isCaller) {
            "callerCandidates"
        } else {
            "calleeCandidates"
        }

        val data = hashMapOf<String, Any?>(
            "candidate" to candidate,
            "sdpMid" to sdpMid,
            "sdpMLineIndex" to sdpMLineIndex
        )

        calls.document(callId)
            .collection(collection)
            .add(data)
            .addOnSuccessListener {
                onResult(null)
            }
            .addOnFailureListener {
                onResult(it)
            }
    }

    // Получение ICE-кандидатов собеседника
    fun observeIceCandidates(
        callId: String,
        isCaller: Boolean,
        onCandidate: (DocumentSnapshot) -> Unit
    ): ListenerRegistration {
        val collection = if (isCaller) {
            "calleeCandidates"
        } else {
            "callerCandidates"
        }

        return calls.document(callId)
            .collection(collection)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    for (document in snapshot.documentChanges) {
                        if (document.type ==
                            com.google.firebase.firestore.DocumentChange.Type.ADDED
                        ) {
                            onCandidate(document.document)
                        }
                    }
                }
            }
    }
}