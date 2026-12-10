package com.gattacricket.app

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.concurrent.TimeUnit

/** One-to-one WebRTC audio; microphone opens only after explicit player consent. */
object VoiceChatController {
    private val client = OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).build()
    private var socket: WebSocket? = null
    private var factory: PeerConnectionFactory? = null
    private var audioModule: JavaAudioDeviceModule? = null
    private var audioSource: AudioSource? = null
    private var audioTrack: AudioTrack? = null
    private var peer: PeerConnection? = null
    private var listener: ((String) -> Unit)? = null
    private val queuedIce = mutableListOf<IceCandidate>()
    private var remoteReady = false

    @Synchronized fun connect(context: Context, playerId: String, playerKey: String, isHost: Boolean, onState: (String) -> Unit) {
        disconnect(); listener = onState
        try {
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(context.applicationContext).createInitializationOptions())
            audioModule = JavaAudioDeviceModule.builder(context.applicationContext).createAudioDeviceModule()
            factory = PeerConnectionFactory.builder().setAudioDeviceModule(audioModule).createPeerConnectionFactory()
            val config = PeerConnection.RTCConfiguration(listOf(
                PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
                PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()))
            peer = factory?.createPeerConnection(config, object : PeerConnection.Observer {
                override fun onSignalingChange(state: PeerConnection.SignalingState?) {}
                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED, PeerConnection.IceConnectionState.COMPLETED -> listener?.invoke("Voice connected")
                        PeerConnection.IceConnectionState.FAILED -> listener?.invoke("Voice failed · network may block direct audio")
                        PeerConnection.IceConnectionState.DISCONNECTED -> listener?.invoke("Voice reconnecting…")
                        else -> Unit
                    }
                }
                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidate(candidate: IceCandidate?) { if (candidate != null) send(JSONObject().put("type","ice").put("candidate",candidate.sdp).put("mid",candidate.sdpMid).put("mline",candidate.sdpMLineIndex)) }
                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {}
                override fun onRemoveStream(stream: MediaStream?) {}
                override fun onDataChannel(channel: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {}
            })
            audioSource = factory?.createAudioSource(MediaConstraints())
            audioTrack = audioSource?.let { factory?.createAudioTrack("gatta-room-audio", it) }
            audioTrack?.setEnabled(true)
            audioTrack?.let { peer?.addTrack(it, listOf("gatta-room-audio")) }
            val request = Request.Builder().url("wss://gatta-cricket-api.choudharylumba51.workers.dev/api/room/voice")
                .header("x-player-id", playerId).header("x-player-key", playerKey).build()
            socket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) { listener?.invoke("Voice room joined · mic ON"); if (isHost) createOffer() }
                override fun onMessage(webSocket: WebSocket, text: String) { handleSignal(text) }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { listener?.invoke("Voice unavailable · " + (t.message ?: "connection error").take(70)) }
                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { listener?.invoke("Voice disconnected") }
            })
        } catch (e: Exception) { listener?.invoke("Voice setup failed · " + (e.message ?: "error").take(80)); disconnect() }
    }

    @Synchronized fun disconnect() {
        try { socket?.close(1000, "voice off") } catch (_: Exception) {}
        socket = null
        try { peer?.close(); peer?.dispose() } catch (_: Exception) {}
        peer = null
        try { audioTrack?.dispose() } catch (_: Exception) {}
        audioTrack = null
        try { audioSource?.dispose() } catch (_: Exception) {}
        audioSource = null
        try { factory?.dispose() } catch (_: Exception) {}
        factory = null
        try { audioModule?.release() } catch (_: Exception) {}
        audioModule = null; queuedIce.clear(); remoteReady = false
    }

    private fun send(message: JSONObject) { socket?.send(message.toString()) }
    private fun sdpObserver(onCreated: (SessionDescription) -> Unit = {}, onSet: () -> Unit = {}): SdpObserver = object : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) { if (desc != null) onCreated(desc) }
        override fun onSetSuccess() { onSet() }
        override fun onCreateFailure(error: String?) { listener?.invoke("Voice SDP create failed") }
        override fun onSetFailure(error: String?) { listener?.invoke("Voice SDP setup failed") }
    }
    private fun createOffer() {
        val pc = peer ?: return
        pc.createOffer(sdpObserver({ desc -> pc.setLocalDescription(sdpObserver(onSet = { send(JSONObject().put("type","offer").put("sdp",desc.description)) }), desc) }), MediaConstraints())
    }
    private fun createAnswer() {
        val pc = peer ?: return
        pc.createAnswer(sdpObserver({ desc -> pc.setLocalDescription(sdpObserver(onSet = { send(JSONObject().put("type","answer").put("sdp",desc.description)) }), desc) }), MediaConstraints())
    }
    private fun handleSignal(text: String) {
        try {
            val message = JSONObject(text)
            when (message.optString("type")) {
                "offer" -> {
                    val desc = SessionDescription(SessionDescription.Type.OFFER, message.getString("sdp"))
                    peer?.setRemoteDescription(sdpObserver(onSet = { remoteReady = true; flushIce(); createAnswer() }), desc)
                }
                "answer" -> {
                    val desc = SessionDescription(SessionDescription.Type.ANSWER, message.getString("sdp"))
                    peer?.setRemoteDescription(sdpObserver(onSet = { remoteReady = true; flushIce() }), desc)
                }
                "ice" -> {
                    val c = IceCandidate(message.optString("mid"), message.optInt("mline"), message.getString("candidate"))
                    if (remoteReady) peer?.addIceCandidate(c) else queuedIce.add(c)
                }
                "hangup" -> listener?.invoke("Opponent left voice")
            }
        } catch (_: Exception) { listener?.invoke("Voice signal error") }
    }
    private fun flushIce() { queuedIce.toList().forEach { peer?.addIceCandidate(it) }; queuedIce.clear() }
}
