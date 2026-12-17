
package com.example.novyra

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import org.json.JSONObject
import org.json.JSONArray
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection
import org.webrtc.VideoTrack
import java.net.HttpURLConnection
import java.net.URL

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
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val supabaseFunctionUrl =
        "https://mcxhxpiksobulixyuwfd.supabase.co/functions/v1/super-handler"

    private val supabasePublishableKey =
        "sb_publishable__mEhtekKeKCe4Z3spvJUMw_3CEtgTCW"

    private var client: NovyraWebRtcClient? = null
    private var callListener: ListenerRegistration? = null
    private var iceListener: ListenerRegistration? = null
    private var callId: String = ""
    private var remoteUid: String = ""
    private var isCaller = false
    private var callAccepted = false
    private var closed = false
    private var sessionVersion = 0L

    private val pendingLocalCandidates =
        mutableListOf<IceCandidate>()

    private fun publish(state: NovyraCallState) {
        mainHandler.post {
            if (!closed) onState(state)
        }
    }

    private fun createClient(
        withVideo: Boolean,
        session: Long,
        iceServers: List<PeerConnection.IceServer>
    ): Boolean {
        val rtc = NovyraWebRtcClient(
            context = context,
            onIceCandidate = { candidate ->
                synchronized(pendingLocalCandidates) {
                    if (callId.isBlank()) {
                        pendingLocalCandidates.add(candidate)
                    } else {
                        sendCandidate(candidate)
                    }
                }
            },
            onRemoteVideo = { _: VideoTrack -> },
            onConnectionState = { state ->
                if (session == sessionVersion && !closed) {
                    if (state == "CONNECTED" || state == "COMPLETED") {
                        publish(currentState("connected"))
                    } else if (
                        state == "FAILED" || state == "DISCONNECTED"
                    ) {
                        publish(
                            currentState(
                                "connection_lost",
                                "Соединение прервано."
                            )
                        )
                    }
                }
            }
        )

        if (
            !rtc.initializeMedia(withVideo) ||
            !rtc.createPeerConnection(iceServers)
        ) {
            rtc.close()
            publish(
                currentState(
                    "error",
                    "Не удалось включить микрофон или создать соединение."
                )
            )
            return false
        }

        client = rtc
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION

        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = false

        return true
    }

    /**
     * Получает временные ICE/STUN/TURN настройки через Supabase.
     * Firebase ID Token проверяется на стороне Edge Function.
     */
    private fun prepareClient(
        withVideo: Boolean,
        session: Long,
        onReady: (Boolean) -> Unit
    ) {
        if (supabasePublishableKey.startsWith("PASTE_")) {
            publish(
                currentState(
                    "error",
                    "Сначала укажи Supabase Publishable Key в NovyraCallController.kt."
                )
            )
            onReady(false)
            return
        }

        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            publish(
                currentState(
                    "error",
                    "Необходимо войти в аккаунт NOVYRA."
                )
            )
            onReady(false)
            return
        }

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->

                if (session != sessionVersion || closed) return@addOnSuccessListener

                val firebaseToken = tokenResult.token

                if (firebaseToken.isNullOrBlank()) {
                    publish(
                        currentState(
                            "error",
                            "Не удалось получить токен авторизации."
                        )
                    )
                    onReady(false)
                    return@addOnSuccessListener
                }

                Thread {
                    var connection: HttpURLConnection? = null

                    try {
                        connection =
                            URL(supabaseFunctionUrl).openConnection()
                                    as HttpURLConnection

                        connection.requestMethod = "POST"
                        connection.connectTimeout = 15000
                        connection.readTimeout = 20000
                        connection.doOutput = true

                        connection.setRequestProperty(
                            "Content-Type",
                            "application/json"
                        )

                        connection.setRequestProperty(
                            "Authorization",
                            "Bearer $firebaseToken"
                        )

                        connection.setRequestProperty(
                            "apikey",
                            supabasePublishableKey
                        )

                        connection.outputStream.use { output ->
                            output.write("{}".toByteArray(Charsets.UTF_8))
                        }

                        val responseCode = connection.responseCode

                        if (responseCode !in 200..299) {
                            throw Exception(
                                "Supabase вернул HTTP $responseCode"
                            )
                        }

                        val responseText =
                            connection.inputStream.bufferedReader().use {
                                it.readText()
                            }

                        val payload = JSONObject(responseText)
                        val rawServers =
                            payload.optJSONArray("iceServers")
                                ?: throw Exception(
                                    "Ответ сервера не содержит iceServers."
                                )

                        val iceServers =
                            parseIceServers(rawServers)

                        if (iceServers.isEmpty()) {
                            throw Exception(
                                "Сервер вернул пустой список ICE-серверов."
                            )
                        }

                        mainHandler.post {
                            if (session != sessionVersion || closed) {
                                return@post
                            }

                            onReady(
                                createClient(
                                    withVideo,
                                    session,
                                    iceServers
                                )
                            )
                        }

                    } catch (error: Exception) {
                        mainHandler.post {
                            if (session != sessionVersion || closed) {
                                return@post
                            }

                            publish(
                                currentState(
                                    "error",
                                    "Не удалось получить настройки сервера звонков: " +
                                            (error.message ?: "ошибка подключения")
                                )
                            )

                            onReady(false)
                        }
                    } finally {
                        connection?.disconnect()
                    }
                }.start()
            }
            .addOnFailureListener { error ->
                if (session != sessionVersion || closed) {
                    return@addOnFailureListener
                }

                publish(
                    currentState(
                        "error",
                        "Не удалось авторизоваться для получения TURN-настроек."
                    )
                )

                onReady(false)
            }
    }

    private fun parseIceServers(
        rawServers: JSONArray
    ): List<PeerConnection.IceServer> {

        val result = mutableListOf<PeerConnection.IceServer>()

        for (index in 0 until rawServers.length()) {
            val server = rawServers.optJSONObject(index) ?: continue

            val urlsValue = server.opt("urls")

            val urls = when (urlsValue) {
                is String -> listOf(urlsValue)
                is JSONArray -> {
                    (0 until urlsValue.length()).mapNotNull {
                        urlsValue.optString(it).takeIf { url ->
                            url.isNotBlank()
                        }
                    }
                }
                else -> emptyList()
            }.filter { it.isNotBlank() }

            if (urls.isEmpty()) continue

            val builder = PeerConnection.IceServer.builder(urls)

            val username = server.optString("username")
            val credential = server.optString("credential")

            if (username.isNotBlank()) {
                builder.setUsername(username)
            }

            if (credential.isNotBlank()) {
                builder.setPassword(credential)
            }

            result.add(builder.createIceServer())
        }

        return result
    }

    private fun currentState(
        status: String,
        error: String = ""
    ) = NovyraCallState(
        callId,
        remoteUid,
        isCaller,
        status,
        error
    )

    fun startOutgoing(calleeUid: String, chatId: String) {
        if (client != null || callId.isNotBlank()) return

        if (
            myUid.isBlank() ||
            calleeUid.isBlank() ||
            calleeUid == myUid
        ) {
            publish(
                currentState(
                    "error",
                    "Не удалось определить собеседника."
                )
            )
            return
        }

        val session = ++sessionVersion

        isCaller = true
        callAccepted = false
        remoteUid = calleeUid

        publish(currentState("calling"))

        prepareClient(withVideo = false, session = session) { ready ->
            if (session != sessionVersion || !ready) {
                return@prepareClient
            }

            client?.createOffer { offer ->
                if (session != sessionVersion) return@createOffer

                if (offer.isNullOrBlank()) {
                    publish(
                        currentState(
                            "error",
                            "Не удалось создать предложение звонка."
                        )
                    )
                    cleanup()
                    return@createOffer
                }

                repository.createCall(
                    myUid,
                    calleeUid,
                    chatId,
                    offer
                ) { createdId, error ->

                    if (session != sessionVersion) return@createCall

                    if (error != null || createdId.isNullOrBlank()) {
                        publish(
                            currentState(
                                "error",
                                error?.localizedMessage
                                    ?: "Не удалось начать звонок."
                            )
                        )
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
    }

    fun acceptIncoming(snapshot: DocumentSnapshot) {
        if (client != null || callId.isNotBlank()) return

        val session = ++sessionVersion
        val id = snapshot.id

        val caller =
            snapshot.getString("callerUid").orEmpty()

        val offer =
            (snapshot.get("offer") as? Map<*, *>)
                ?.get("sdp") as? String ?: ""

        if (
            id.isBlank() ||
            caller.isBlank() ||
            offer.isBlank()
        ) {
            publish(
                currentState(
                    "error",
                    "Данные входящего вызова повреждены."
                )
            )
            return
        }

        callId = id
        remoteUid = caller
        isCaller = false
        callAccepted = false

        publish(currentState("connecting"))

        prepareClient(withVideo = false, session = session) { ready ->
            if (session != sessionVersion) return@prepareClient

            if (!ready) {
                cleanup()
                return@prepareClient
            }

            client?.acceptOffer(offer) { answer ->
                if (session != sessionVersion) return@acceptOffer

                if (answer.isNullOrBlank()) {
                    publish(
                        currentState(
                            "error",
                            "Не удалось принять звонок."
                        )
                    )
                    cleanup()
                    return@acceptOffer
                }

                repository.acceptCall(id, answer) { error ->
                    if (session != sessionVersion) return@acceptCall

                    if (error != null) {
                        publish(
                            currentState(
                                "error",
                                error.localizedMessage
                                    ?: "Не удалось подтвердить звонок."
                            )
                        )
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
    }

    private fun observeCallDocument() {
        callListener?.remove()

        val observedId = callId
        val session = sessionVersion

        callListener = repository.observeCall(observedId) { snapshot ->
            if (
                session != sessionVersion ||
                callId != observedId
            ) return@observeCall

            if (snapshot == null || !snapshot.exists()) return@observeCall

            val status = snapshot.getString("status").orEmpty()

            if (isCaller && status == "accepted") {
                callAccepted = true

                val answer =
                    (snapshot.get("answer") as? Map<*, *>)
                        ?.get("sdp") as? String

                if (!answer.isNullOrBlank()) {
                    client?.setRemoteAnswer(answer)
                }

                publish(currentState("connecting"))

            } else if (
                status == "rejected" ||
                status == "cancelled" ||
                status == "ended"
            ) {
                cleanup()
                publish(NovyraCallState())
            }
        }
    }

    private fun observeRemoteCandidates() {
        iceListener?.remove()

        val observedId = callId
        val session = sessionVersion

        iceListener = repository.observeIceCandidates(
            observedId,
            isCaller
        ) { document ->

            if (
                session != sessionVersion ||
                callId != observedId
            ) return@observeIceCandidates

            val candidate =
                document.getString("candidate").orEmpty()

            val mid = document.getString("sdpMid")

            val line =
                (document.getLong("sdpMLineIndex") ?: 0L).toInt()

            if (candidate.isNotBlank()) {
                client?.addRemoteIceCandidate(
                    IceCandidate(mid, line, candidate)
                )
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

            if (error != null) {
                publish(
                    currentState(
                        "error",
                        error.localizedMessage
                            ?: "Не удалось передать сетевые данные звонка."
                    )
                )
            }
        }
    }

    private fun flushLocalCandidates() {
        val queued = synchronized(pendingLocalCandidates) {
            pendingLocalCandidates.toList().also {
                pendingLocalCandidates.clear()
            }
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
                    if (error != null) {
                        repository.endCall(id) { }
                    }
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

        synchronized(pendingLocalCandidates) {
            pendingLocalCandidates.clear()
        }

        audioManager.mode = AudioManager.MODE_NORMAL

        @Suppress("DEPRECATION")
        run {
            audioManager.isSpeakerphoneOn = false
        }
    }

    fun dispose() {
        closed = true
        cleanup()
    }
}
