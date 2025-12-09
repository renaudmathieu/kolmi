package com.renaudmathieu.kolmi.webrtc

import io.ktor.client.webrtc.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class KtorWebRTCClient(
    private val signalingClient: SignalingClient,
    private val scope: CoroutineScope
) : AutoCloseable {

    private val webRtcClient = WebRtcClient(JsWebRtc) {
        defaultConnectionConfig = {
            iceServers = WebRTCConfig.iceServers.map { WebRtc.IceServer(it) }
        }
    }

    private val peerConnections = mutableMapOf<String, WebRtcPeerConnection>()

    // State flows - single source of truth
    private val _state = MutableStateFlow<CallState>(CallState.Idle)
    val state: StateFlow<CallState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<CallEvent>(replay = 1, extraBufferCapacity = 10)
    val events: SharedFlow<CallEvent> = _events.asSharedFlow()

    // Local tracks - StateFlow is the single source of truth
    private val _localAudioTrack = MutableStateFlow<WebRtcMedia.Track?>(null)
    private val _localVideoTrack = MutableStateFlow<WebRtcMedia.Track?>(null)
    val localVideoTrackFlow: StateFlow<WebRtcMedia.Track?> = _localVideoTrack.asStateFlow()

    // Convenience getters
    private val localAudioTrack: WebRtcMedia.Track? get() = _localAudioTrack.value
    private val localVideoTrack: WebRtcMedia.Track? get() = _localVideoTrack.value

    // Remote tracks
    private val _remoteVideoTracks = MutableStateFlow<Map<String, WebRtcMedia.Track>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, WebRtcMedia.Track>> = _remoteVideoTracks.asStateFlow()

    init {
        setupSignalingEventHandler()
    }

    private fun setupSignalingEventHandler() {
        scope.launch {
            signalingClient.events.collect { event ->
                when (event) {
                    is SignalingEvent.Connected -> println("Signaling connected")
                    is SignalingEvent.Disconnected -> println("Signaling disconnected")
                    is SignalingEvent.Error -> {
                        println("Signaling error: ${event.message}")
                        _state.value = CallState.Error(event.message)
                    }
                    is SignalingEvent.UserJoined -> {
                        println("User joined: ${event.userId}, shouldInitiate=${event.shouldInitiate}")
                        handleUserJoined(event.userId, event.shouldInitiate)
                    }
                    is SignalingEvent.UserLeft -> {
                        println("User left: ${event.userId}")
                        handleUserLeft(event.userId)
                    }
                    is SignalingEvent.OfferReceived -> {
                        println("Received offer from: ${event.fromUserId}")
                        handleOffer(event.fromUserId, event.sdp)
                    }
                    is SignalingEvent.AnswerReceived -> {
                        println("Received answer from: ${event.fromUserId}")
                        handleAnswer(event.fromUserId, event.sdp)
                    }
                    is SignalingEvent.IceCandidateReceived -> {
                        println("Received ICE candidate from: ${event.fromUserId}")
                        handleIceCandidate(event.fromUserId, event.candidate, event.sdpMid, event.sdpMLineIndex)
                    }
                }
            }
        }
    }

    suspend fun startLocalMedia() {
        _state.value = CallState.RequestingCamera
        try {
            _localAudioTrack.value = webRtcClient.createAudioTrack()
            _localVideoTrack.value = webRtcClient.createVideoTrack()
            _state.value = CallState.CameraReady
            println("Local media started successfully")
        } catch (e: Exception) {
            val errorMsg = when {
                e.message?.contains("NotAllowedError") == true ||
                e.message?.contains("Permission") == true ->
                    "Camera/microphone permission denied. Please allow access and try again."
                e.message?.contains("NotFoundError") == true ->
                    "No camera or microphone found. Please connect a device and try again."
                e.message?.contains("NotReadableError") == true ->
                    "Camera/microphone is already in use by another application."
                else -> "Failed to access camera: ${e.message}"
            }
            _state.value = CallState.Error(errorMsg)
            println("Failed to start local media: ${e.message}")
        }
    }

    suspend fun startCall() {
        try {
            startLocalMedia()
            if (_state.value is CallState.Error) return

            _state.value = CallState.Connecting
            println("Connecting to signaling server...")

            signalingClient.connect(scope)
            delay(500) // Wait for connection to establish

            _state.value = CallState.Connected
            println("Call started successfully")
        } catch (e: Exception) {
            println("Failed to start call: ${e.message}")
            _state.value = CallState.Error("Failed to start call: ${e.message}")
        }
    }

    private fun handleUserJoined(userId: String, shouldInitiate: Boolean) {
        scope.launch {
            createPeerConnection(userId)
            if (shouldInitiate) {
                println("We are initiator, creating offer for: $userId")
                createAndSendOffer(userId)
            } else {
                println("Waiting for offer from: $userId")
            }
        }
    }

    private fun handleUserLeft(userId: String) {
        closePeerConnection(userId)
        _events.tryEmit(CallEvent.PeerDisconnected(userId))
        _remoteVideoTracks.update { it - userId }
    }

    private suspend fun createPeerConnection(userId: String): WebRtcPeerConnection {
        val pc = webRtcClient.createPeerConnection()

        // Add local tracks
        localAudioTrack?.let { pc.addTrack(it) }
        localVideoTrack?.let { pc.addTrack(it) }

        // Collect ICE candidates
        scope.launch {
            pc.iceCandidates.collect { candidate ->
                println("Sending ICE candidate to: $userId")
                signalingClient.sendIceCandidate(
                    targetUserId = userId,
                    candidate = candidate.candidate,
                    sdpMid = candidate.sdpMid,
                    sdpMLineIndex = candidate.sdpMLineIndex
                )
            }
        }

        // Collect track events
        scope.launch {
            pc.trackEvents.collect { event ->
                when (event) {
                    is TrackEvent.Add -> {
                        println("Remote track added from: $userId, kind: ${event.track.kind}")
                        if (event.track.kind == WebRtcMedia.TrackType.VIDEO) {
                            _remoteVideoTracks.update { it + (userId to event.track) }
                        }
                        _events.emit(CallEvent.RemoteTrackReceived(userId))
                    }
                    is TrackEvent.Remove -> println("Remote track removed from: $userId")
                }
            }
        }

        peerConnections[userId] = pc
        return pc
    }

    private suspend fun createAndSendOffer(userId: String) {
        val pc = peerConnections[userId] ?: createPeerConnection(userId)
        try {
            val offer = pc.createOffer()
            pc.setLocalDescription(offer)
            println("Sending offer to: $userId")
            signalingClient.sendOffer(userId, offer.sdp)
        } catch (e: Exception) {
            println("Failed to create/send offer: ${e.message}")
        }
    }

    private suspend fun handleOffer(fromUserId: String, sdp: String) {
        println("handleOffer from $fromUserId, sdp length: ${sdp.length}")
        val pc = peerConnections[fromUserId] ?: createPeerConnection(fromUserId)

        try {
            pc.setRemoteDescription(WebRtc.SessionDescription(WebRtc.SessionDescriptionType.OFFER, sdp))
            println("Set remote description for: $fromUserId")

            val answer = pc.createAnswer()
            pc.setLocalDescription(answer)
            println("Sending answer to: $fromUserId")
            signalingClient.sendAnswer(fromUserId, answer.sdp)
        } catch (e: Exception) {
            println("Failed to handle offer: ${e.message}")
        }
    }

    private suspend fun handleAnswer(fromUserId: String, sdp: String) {
        println("handleAnswer from $fromUserId, sdp length: ${sdp.length}")
        val pc = peerConnections[fromUserId] ?: run {
            println("No peer connection found for $fromUserId")
            return
        }

        try {
            pc.setRemoteDescription(WebRtc.SessionDescription(WebRtc.SessionDescriptionType.ANSWER, sdp))
            println("Set remote description (answer) for: $fromUserId")
        } catch (e: Exception) {
            println("Failed to handle answer: ${e.message}")
        }
    }

    private suspend fun handleIceCandidate(fromUserId: String, candidate: String, sdpMid: String?, sdpMLineIndex: Int?) {
        val pc = peerConnections[fromUserId] ?: run {
            println("No peer connection found for $fromUserId, ignoring ICE candidate")
            return
        }

        try {
            pc.addIceCandidate(WebRtc.IceCandidate(candidate, sdpMid ?: "", sdpMLineIndex ?: 0))
        } catch (e: Exception) {
            println("Failed to add ICE candidate: ${e.message}")
        }
    }

    private fun closePeerConnection(userId: String) {
        peerConnections.remove(userId)?.close()
    }

    /**
     * Toggle audio track enabled state
     */
    fun toggleAudio(enabled: Boolean) {
        localAudioTrack?.enable(enabled)
    }

    /**
     * Toggle video track enabled state
     */
    fun toggleVideo(enabled: Boolean) {
        localVideoTrack?.enable(enabled)
    }

    suspend fun disconnect() {
        peerConnections.keys.toList().forEach { closePeerConnection(it) }

        localAudioTrack?.close()
        localVideoTrack?.close()
        _localAudioTrack.value = null
        _localVideoTrack.value = null
        _remoteVideoTracks.value = emptyMap()

        signalingClient.disconnect()
        _state.value = CallState.Idle
    }

    override fun close() {
        scope.launch { disconnect() }
        webRtcClient.close()
    }
}
