
package com.example.novyra

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoTrack
import org.webrtc.AudioTrack
import org.webrtc.VideoSource
import org.webrtc.AudioSource

class NovyraWebRtcClient(
    private val context: Context,
    private val onIceCandidate: (IceCandidate) -> Unit,
    private val onRemoteVideo: (VideoTrack) -> Unit,
    private val onConnectionState: (String) -> Unit
) {

    private val eglBase = EglBase.create()

    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var remoteDescriptionSet = false
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()

    private var cameraCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var videoSource: VideoSource? = null
    private var audioSource: AudioSource? = null

    var localVideoTrack: VideoTrack? = null
        private set

    var localAudioTrack: AudioTrack? = null
        private set

    private var frontCamera = true

    companion object {
        private var initialized = false

        @Synchronized
        fun initialize(context: Context) {
            if (initialized) return

            val options = PeerConnectionFactory.InitializationOptions
                .builder(context.applicationContext)
                .createInitializationOptions()

            PeerConnectionFactory.initialize(options)
            initialized = true
        }
    }

    fun initializeMedia(enableVideo: Boolean = true): Boolean {
        val audioGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (!audioGranted || (enableVideo && !cameraGranted)) {
            return false
        }

        initialize(context)

        val encoderFactory = DefaultVideoEncoderFactory(
            eglBase.eglBaseContext,
            true,
            true
        )

        val decoderFactory = DefaultVideoDecoderFactory(
            eglBase.eglBaseContext
        )

        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(encoderFactory)
            .setVideoDecoderFactory(decoderFactory)
            .createPeerConnectionFactory()

        val audioConstraints = MediaConstraints()
        audioSource = factory?.createAudioSource(audioConstraints)

        localAudioTrack = factory?.createAudioTrack(
            "novyra_audio",
            audioSource
        )

        if (enableVideo) {
            val enumerator = Camera2Enumerator(context)

            val cameraName = enumerator.deviceNames.firstOrNull {
                if (frontCamera) {
                    enumerator.isFrontFacing(it)
                } else {
                    enumerator.isBackFacing(it)
                }
            } ?: return false

            cameraCapturer = enumerator.createCapturer(
                cameraName,
                null
            ) ?: return false

            surfaceTextureHelper = SurfaceTextureHelper.create(
                "NovyraCameraThread",
                eglBase.eglBaseContext
            )

            videoSource = factory?.createVideoSource(false)

            cameraCapturer?.initialize(
                surfaceTextureHelper,
                context,
                videoSource?.capturerObserver
            )

            cameraCapturer?.startCapture(1280, 720, 30)

            localVideoTrack = factory?.createVideoTrack(
                "novyra_video",
                videoSource
            )
        }

        return localAudioTrack != null && (!enableVideo || localVideoTrack != null)
    }
    fun createPeerConnection(): Boolean {
        val rtcConfig = PeerConnection.RTCConfiguration(
            listOf(
                PeerConnection.IceServer.builder(
                    "stun:stun.l.google.com:19302"
                ).createIceServer()
            )
        )

        val observer = object : PeerConnection.Observer {

            override fun onSignalingChange(
                state: PeerConnection.SignalingState
            ) {}

            override fun onIceConnectionChange(
                state: PeerConnection.IceConnectionState
            ) {
                onConnectionState(state.name)
            }

            override fun onIceConnectionReceivingChange(
                receiving: Boolean
            ) {}

            override fun onIceGatheringChange(
                state: PeerConnection.IceGatheringState
            ) {}

            override fun onIceCandidate(candidate: IceCandidate) {
                onIceCandidate.invoke(candidate)
            }

            override fun onIceCandidatesRemoved(
                candidates: Array<IceCandidate>
            ) {}

            override fun onAddStream(stream: org.webrtc.MediaStream) {}

            override fun onRemoveStream(stream: org.webrtc.MediaStream) {}

            override fun onDataChannel(channel: org.webrtc.DataChannel) {}

            override fun onRenegotiationNeeded() {}

            override fun onAddTrack(
                receiver: org.webrtc.RtpReceiver,
                mediaStreams: Array<out org.webrtc.MediaStream>
            ) {}

            override fun onTrack(transceiver: RtpTransceiver) {
                when (val track = transceiver.receiver.track()) {
                    is AudioTrack -> track.setEnabled(true)
                    is VideoTrack -> onRemoteVideo.invoke(track)
                }
            }
        }

        peerConnection = factory?.createPeerConnection(
            rtcConfig,
            observer
        )

        val connection = peerConnection ?: return false

        // Явно создаём двусторонний аудиоканал, чтобы и звонящий, и отвечающий
        // могли одновременно отправлять и принимать звук.
        localAudioTrack?.let { track ->
            track.setEnabled(true)
            connection.addTransceiver(
                track,
                RtpTransceiver.RtpTransceiverInit(
                    RtpTransceiver.RtpTransceiverDirection.SEND_RECV
                )
            )
        }

        localVideoTrack?.let {
            connection.addTrack(it, listOf("novyra_stream"))
        }

        return true
    }

    fun createOffer(onCreated: (String?) -> Unit) {
        val connection = peerConnection ?: run {
            onCreated(null)
            return
        }

        connection.createOffer(object : SdpObserver {
            override fun onCreateSuccess(description: SessionDescription) {
                connection.setLocalDescription(object : SdpObserver {
                    override fun onSetSuccess() {
                        onCreated(description.description)
                    }

                    override fun onSetFailure(error: String) {
                        onCreated(null)
                    }

                    override fun onCreateSuccess(description: SessionDescription) {}
                    override fun onCreateFailure(error: String) {}
                }, description)
            }

            override fun onSetSuccess() {}
            override fun onCreateFailure(error: String) {
                onCreated(null)
            }
            override fun onSetFailure(error: String) {}
        }, MediaConstraints())
    }

    fun acceptOffer(
        offerSdp: String,
        onCreated: (String?) -> Unit
    ) {
        val connection = peerConnection ?: run {
            onCreated(null)
            return
        }

        val offer = SessionDescription(
            SessionDescription.Type.OFFER,
            offerSdp
        )

        connection.setRemoteDescription(object : SdpObserver {
            override fun onSetSuccess() {
                remoteDescriptionSet = true
                flushRemoteCandidates()
                connection.createAnswer(object : SdpObserver {
                    override fun onCreateSuccess(answer: SessionDescription) {
                        connection.setLocalDescription(object : SdpObserver {
                            override fun onSetSuccess() {
                                onCreated(answer.description)
                            }

                            override fun onSetFailure(error: String) {
                                onCreated(null)
                            }

                            override fun onCreateSuccess(description: SessionDescription) {}
                            override fun onCreateFailure(error: String) {}
                        }, answer)
                    }

                    override fun onSetSuccess() {}
                    override fun onCreateFailure(error: String) {
                        onCreated(null)
                    }
                    override fun onSetFailure(error: String) {}
                }, MediaConstraints())
            }

            override fun onSetFailure(error: String) {
                onCreated(null)
            }

            override fun onCreateSuccess(description: SessionDescription) {}
            override fun onCreateFailure(error: String) {}
        }, offer)
    }

    fun setRemoteAnswer(answerSdp: String) {
        val answer = SessionDescription(
            SessionDescription.Type.ANSWER,
            answerSdp
        )

        peerConnection?.setRemoteDescription(
            object : SdpObserver {
                override fun onSetSuccess() {
                    remoteDescriptionSet = true
                    flushRemoteCandidates()
                }
                override fun onSetFailure(error: String) {}
                override fun onCreateSuccess(description: SessionDescription) {}
                override fun onCreateFailure(error: String) {}
            },
            answer
        )
    }

    fun addRemoteIceCandidate(candidate: IceCandidate) {
        val connection = peerConnection ?: return
        if (remoteDescriptionSet) connection.addIceCandidate(candidate)
        else pendingRemoteCandidates.add(candidate)
    }

    private fun flushRemoteCandidates() {
        val connection = peerConnection ?: return
        pendingRemoteCandidates.forEach { connection.addIceCandidate(it) }
        pendingRemoteCandidates.clear()
    }

    fun switchCamera() {
        cameraCapturer?.switchCamera(null)
        frontCamera = !frontCamera
    }

    fun setMicrophoneEnabled(enabled: Boolean) {
        localAudioTrack?.setEnabled(enabled)
    }

    fun setCameraEnabled(enabled: Boolean) {
        localVideoTrack?.setEnabled(enabled)
    }

    fun close() {
        try {
            cameraCapturer?.stopCapture()
        } catch (_: Exception) {
        }

        peerConnection?.close()
        peerConnection?.dispose()
        peerConnection = null
        remoteDescriptionSet = false
        pendingRemoteCandidates.clear()

        cameraCapturer?.dispose()
        cameraCapturer = null

        localVideoTrack?.dispose()
        localVideoTrack = null

        localAudioTrack?.dispose()
        localAudioTrack = null

        videoSource?.dispose()
        videoSource = null

        audioSource?.dispose()
        audioSource = null

        surfaceTextureHelper?.dispose()
        surfaceTextureHelper = null

        factory?.dispose()
        factory = null

        eglBase.release()
    }

    fun getEglContext(): EglBase.Context {
        return eglBase.eglBaseContext
    }
}