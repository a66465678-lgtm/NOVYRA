package com.example.novyra

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import org.webrtc.IceCandidate
import org.webrtc.VideoTrack

data class NovyraCallState(
    val callId: String = "",
    val remoteUid: String = "",
    val isCaller: Boolean = false,
    val status: String = "idle",
    val error: String = ""
)

class NovyraCallController(
    private val context: Context,
    private val myUid: String,
    private val repository: CallRepository,
    private val onState: (NovyraCallState) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var client: NovyraWebRtcClient? = null
    private var callListener: ListenerRegistration? = null
    private var iceListener: ListenerRegistration? = null
    private var callId: String = ""
    private var remoteUid: String = ""
    private var isCaller = false
    private var callAccepted = false
    private var closed = false
    private var sessionVersion = 0L
    private val pendingLocalCandidates = mutableListOf<IceCandidate>()

    private fun publish(state: NovyraCallState) {
        mainHandler.post { if (!closed) onState(state) }
    }

    private fun createClient(withVideo: Boolean, session: Long): Boolean {
        val rtc = NovyraWebRtcClient(
            context = context,
            onIceCandidate = { candidate ->
                synchronized(pendingLocalCandidates) {
                    if (callId.isBlank()) pendingLocalCandidates.add(candidate)
                    else sendCandidate(candidate)
                }
            },
            onRemoteVideo = { _: VideoTrack -> },
            onConnectionState = { state ->
                // Игнорируем запоздалые события от уже завершённого WebRTC-соединения.
                if (session == sessionVersion && !closed) {
                    if (state == "CONNECTED") publish(currentState("connected"))
                    else if (state == "FAILED" || state == "DISCONNECTED") {
                        publish(currentState("connection_lost", "Соединение прервано."))
                    }
                }
            }
        )
        if (!rtc.initializeMedia(withVideo) || !rtc.createPeerConnection()) {
            rtc.close()
            publish(currentState("error", "Не удалось включить микрофон или создать соединение."))
            return false
        }
        client = rtc
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = false
        return true
    }

    private fun currentState(status: String, error: String = "") =
        NovyraCallState(callId, remoteUid, isCaller, status, error)

    fun startOutgoing(calleeUid: String, chatId: String) {
        if (client != null || callId.isNotBlank()) return
        if (myUid.isBlank() || calleeUid.isBlank() || calleeUid == myUid) {
            publish(currentState("error", "Не удалось определить собеседника."))
            return
        }
        val session = ++sessionVersion
        if (!createClient(false, session)) return
        isCaller = true
        callAccepted = false
        remoteUid = calleeUid
        publish(currentState("calling"))
        client?.createOffer { offer ->
            if (session != sessionVersion) return@createOffer
            if (offer.isNullOrBlank()) {
                publish(currentState("error", "Не удалось создать предложение звонка."))
                cleanup()
                return@createOffer
            }
            repository.createCall(myUid, calleeUid, chatId, offer) { createdId, error ->
                if (session != sessionVersion) return@createCall
                if (error != null || createdId.isNullOrBlank()) {
                    publish(currentState("error", error?.localizedMessage ?: "Не удалось начать звонок."))
                    cleanup()
                    return@createCall
                }
                callId = createdId
                flushLocalCandidates()
                observeCallDocument()
                observeRemoteCandidates()
                publish(currentState("ringing"))
            }
        }
    }

    fun acceptIncoming(snapshot: DocumentSnapshot) {
        if (client != null || callId.isNotBlank()) return
        val session = ++sessionVersion
        val id = snapshot.id
        val caller = snapshot.getString("callerUid").orEmpty()
        val offer = (snapshot.get("offer") as? Map<*, *>)?.get("sdp") as? String
            ?: ""
        if (id.isBlank() || caller.isBlank() || offer.isBlank()) {
            publish(currentState("error", "Данные входящего вызова повреждены."))
            return
        }
        callId = id
        remoteUid = caller
        isCaller = false
        callAccepted = false
        if (!createClient(false, session)) {
            cleanup()
            return
        }
        publish(currentState("connecting"))
        client?.acceptOffer(offer) { answer ->
            if (session != sessionVersion) return@acceptOffer
            if (answer.isNullOrBlank()) {
                publish(currentState("error", "Не удалось принять звонок."))
                cleanup()
                return@acceptOffer
            }
            repository.acceptCall(id, answer) { error ->
                if (session != sessionVersion) return@acceptCall
                if (error != null) {
                    publish(currentState("error", error.localizedMessage ?: "Не удалось подтвердить звонок."))
                    cleanup()
                } else {
                    callAccepted = true
                    observeCallDocument()
                    observeRemoteCandidates()
                    publish(currentState("connecting"))
                }
            }
        }
    }

    private fun observeCallDocument() {
        callListener?.remove()
        val observedId = callId
        val session = sessionVersion
        callListener = repository.observeCall(observedId) { snapshot ->
            if (session != sessionVersion || callId != observedId) return@observeCall
            if (snapshot == null || !snapshot.exists()) return@observeCall
            val status = snapshot.getString("status").orEmpty()
            if (isCaller && status == "accepted") {
                callAccepted = true
                val answer = (snapshot.get("answer") as? Map<*, *>)?.get("sdp") as? String
                if (!answer.isNullOrBlank()) client?.setRemoteAnswer(answer)
                publish(currentState("connecting"))
            } else if (status == "rejected" || status == "cancelled" || status == "ended") {
                cleanup()
                publish(NovyraCallState())
            }
        }
    }

    private fun observeRemoteCandidates() {
        iceListener?.remove()
        val observedId = callId
        val session = sessionVersion
        iceListener = repository.observeIceCandidates(observedId, isCaller) { document ->
            if (session != sessionVersion || callId != observedId) return@observeIceCandidates
            val candidate = document.getString("candidate").orEmpty()
            val mid = document.getString("sdpMid")
            val line = (document.getLong("sdpMLineIndex") ?: 0L).toInt()
            if (candidate.isNotBlank()) {
                client?.addRemoteIceCandidate(IceCandidate(mid, line, candidate))
            }
        }
    }

    private fun sendCandidate(candidate: IceCandidate) {
        val id = callId
        if (id.isBlank()) return
        repository.addIceCandidate(
            callId = id,
            isCaller = isCaller,
            candidate = candidate.sdp,
            sdpMid = candidate.sdpMid,
            sdpMLineIndex = candidate.sdpMLineIndex
        ) { error ->
            if (error != null) publish(currentState("error", error.localizedMessage ?: "Не удалось передать сетевые данные звонка."))
        }
    }

    private fun flushLocalCandidates() {
        val queued = synchronized(pendingLocalCandidates) {
            pendingLocalCandidates.toList().also { pendingLocalCandidates.clear() }
        }
        queued.forEach(::sendCandidate)
    }

    fun setMicrophoneEnabled(enabled: Boolean) {
        client?.setMicrophoneEnabled(enabled)
    }

    @Suppress("DEPRECATION")
    fun setSpeakerphoneEnabled(enabled: Boolean) {
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isSpeakerphoneOn = enabled
    }

    fun endCall() {
        val id = callId
        if (id.isNotBlank()) {
            if (isCaller && !callAccepted) {
                repository.cancelCall(id) { error ->
                    // If the other person accepted a moment earlier, finish the active call instead.
                    if (error != null) repository.endCall(id) { }
                }
            } else {
                repository.endCall(id) { }
            }
        }
        publish(currentState("ended"))
        cleanup()
    }

    fun rejectIncoming(snapshot: DocumentSnapshot) {
        repository.rejectCall(snapshot.id) { }
    }

    private fun cleanup() {
        sessionVersion++
        callListener?.remove()
        callListener = null
        iceListener?.remove()
        iceListener = null
        client?.close()
        client = null
        callId = ""
        remoteUid = ""
        callAccepted = false
        synchronized(pendingLocalCandidates) { pendingLocalCandidates.clear() }
        audioManager.mode = AudioManager.MODE_NORMAL
        @Suppress("DEPRECATION")
        run { audioManager.isSpeakerphoneOn = false }
    }

    fun dispose() {
        closed = true
        cleanup()
    }
}
