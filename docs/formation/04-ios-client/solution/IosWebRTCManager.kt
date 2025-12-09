package com.renaudmathieu.kolmi.webrtc

import com.shepeliev.webrtckmp.IceCandidate
import com.shepeliev.webrtckmp.MediaDevices
import com.shepeliev.webrtckmp.MediaStream
import com.shepeliev.webrtckmp.MediaStreamTrackKind
import com.shepeliev.webrtckmp.OfferAnswerOptions
import com.shepeliev.webrtckmp.PeerConnection
import com.shepeliev.webrtckmp.RtcConfiguration
import com.shepeliev.webrtckmp.SessionDescription
import com.shepeliev.webrtckmp.SessionDescriptionType
import com.shepeliev.webrtckmp.VideoTrack
import com.shepeliev.webrtckmp.onConnectionStateChange
import com.shepeliev.webrtckmp.onIceCandidate
import com.shepeliev.webrtckmp.onIceConnectionStateChange
import com.shepeliev.webrtckmp.onSignalingStateChange
import com.shepeliev.webrtckmp.onTrack
import com.shepeliev.webrtckmp.videoTracks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import platform.Foundation.NSLog

class IosWebRTCManager(
    private val signalingClient: IosSignalingClient,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow<CallState>(CallState.Idle)
    val state: StateFlow<CallState> = _state.asStateFlow()

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> = _remoteVideoTracks.asStateFlow()

    private val _events = MutableSharedFlow<CallEvent>(extraBufferCapacity = 10)
    val events: SharedFlow<CallEvent> = _events.asSharedFlow()

    private var localStream: MediaStream? = null
    private val peerConnections = mutableMapOf<String, PeerConnection>()
    private val pendingIceCandidates = mutableMapOf<String, MutableList<IceCandidate>>()

    private val rtcConfig = RtcConfiguration(
        iceServers = WebRTCConfig.iceServers.map {
            com.shepeliev.webrtckmp.IceServer(urls = listOf(it))
        }
    )

    suspend fun startCall() {
        try {
            _state.value = CallState.RequestingCamera

            // Get local media
            localStream = MediaDevices.getUserMedia(audio = true, video = true)
            _localVideoTrack.value = localStream?.videoTracks?.firstOrNull()

            _state.value = CallState.CameraReady

            // Connect to signaling server
            _state.value = CallState.Connecting
            signalingClient.connect(scope)

            // Listen for signaling events
            scope.launch {
                signalingClient.events.collect { event ->
                    handleSignalingEvent(event)
                }
            }

        } catch (e: Exception) {
            NSLog("IosWebRTCManager: Failed to start call: ${e.message}")
            _state.value = CallState.Error(e.message ?: "Failed to start call")
        }
    }

    private suspend fun handleSignalingEvent(event: SignalingEvent) {
        when (event) {
            is SignalingEvent.Connected -> {
                NSLog("IosWebRTCManager: Connected to signaling server")
                _state.value = CallState.Connected
            }
            is SignalingEvent.Disconnected -> {
                NSLog("IosWebRTCManager: Disconnected from signaling server")
            }
            is SignalingEvent.Error -> {
                NSLog("IosWebRTCManager: Signaling error: ${event.message}")
                _state.value = CallState.Error(event.message)
            }
            is SignalingEvent.UserJoined -> {
                NSLog("IosWebRTCManager: User joined: ${event.userId}, shouldInitiate: ${event.shouldInitiate}")
                handleUserJoined(event.userId, event.shouldInitiate)
            }
            is SignalingEvent.UserLeft -> {
                NSLog("IosWebRTCManager: User left: ${event.userId}")
                handleUserLeft(event.userId)
            }
            is SignalingEvent.OfferReceived -> {
                NSLog("IosWebRTCManager: Offer received from: ${event.fromUserId}")
                handleOffer(event.fromUserId, event.sdp)
            }
            is SignalingEvent.AnswerReceived -> {
                NSLog("IosWebRTCManager: Answer received from: ${event.fromUserId}")
                handleAnswer(event.fromUserId, event.sdp)
            }
            is SignalingEvent.IceCandidateReceived -> {
                NSLog("IosWebRTCManager: ICE candidate received from: ${event.fromUserId}")
                handleRemoteIceCandidate(event.fromUserId, event.candidate, event.sdpMid, event.sdpMLineIndex)
            }
        }
    }

    private suspend fun handleUserJoined(userId: String, shouldInitiate: Boolean) {
        val pc = createPeerConnection(userId)
        peerConnections[userId] = pc

        if (shouldInitiate) {
            // Add local tracks
            localStream?.tracks?.forEach { track ->
                pc.addTrack(track)
            }

            // Create and send offer
            val offer = pc.createOffer(OfferAnswerOptions(offerToReceiveVideo = true, offerToReceiveAudio = true))
            pc.setLocalDescription(offer)
            signalingClient.sendOffer(userId, offer.sdp)
        }
    }

    private suspend fun handleOffer(fromUserId: String, sdp: String) {
        val pc = peerConnections[fromUserId] ?: createPeerConnection(fromUserId).also {
            peerConnections[fromUserId] = it
        }

        // Add local tracks
        localStream?.tracks?.forEach { track ->
            pc.addTrack(track)
        }

        // Set remote description
        pc.setRemoteDescription(SessionDescription(SessionDescriptionType.Offer, sdp))

        // Apply any pending ICE candidates
        pendingIceCandidates[fromUserId]?.forEach { candidate ->
            pc.addIceCandidate(candidate)
        }
        pendingIceCandidates.remove(fromUserId)

        // Create and send answer
        val answer = pc.createAnswer(OfferAnswerOptions())
        pc.setLocalDescription(answer)
        signalingClient.sendAnswer(fromUserId, answer.sdp)
    }

    private suspend fun handleAnswer(fromUserId: String, sdp: String) {
        val pc = peerConnections[fromUserId] ?: return
        pc.setRemoteDescription(SessionDescription(SessionDescriptionType.Answer, sdp))

        // Apply any pending ICE candidates
        pendingIceCandidates[fromUserId]?.forEach { candidate ->
            pc.addIceCandidate(candidate)
        }
        pendingIceCandidates.remove(fromUserId)
    }

    private suspend fun handleRemoteIceCandidate(fromUserId: String, candidate: String, sdpMid: String?, sdpMLineIndex: Int?) {
        val pc = peerConnections[fromUserId]
        val iceCandidate = IceCandidate(
            sdpMid = sdpMid ?: "",
            sdpMLineIndex = sdpMLineIndex ?: 0,
            candidate = candidate
        )

        if (pc != null) {
            pc.addIceCandidate(iceCandidate)
        } else {
            // Store for later if PC not yet created
            pendingIceCandidates.getOrPut(fromUserId) { mutableListOf() }.add(iceCandidate)
        }
    }

    private fun handleUserLeft(userId: String) {
        peerConnections[userId]?.close()
        peerConnections.remove(userId)
        _remoteVideoTracks.value = _remoteVideoTracks.value - userId
        scope.launch {
            _events.emit(CallEvent.PeerDisconnected(userId))
        }
    }

    private fun createPeerConnection(userId: String): PeerConnection {
        val pc = PeerConnection(rtcConfig)

        // Handle ICE candidates
        pc.onIceCandidate
            .onEach { candidate ->
                NSLog("IosWebRTCManager: Local ICE candidate for $userId: ${candidate.candidate}")
                signalingClient.sendIceCandidate(
                    userId,
                    candidate.candidate,
                    candidate.sdpMid,
                    candidate.sdpMLineIndex
                )
            }
            .launchIn(scope)

        // Handle incoming tracks
        pc.onTrack
            .map { it.track }
            .filterNotNull()
            .onEach { track ->
                NSLog("IosWebRTCManager: Remote track received: ${track.kind}")
                if (track.kind == MediaStreamTrackKind.Video) {
                    _remoteVideoTracks.value = _remoteVideoTracks.value + (userId to track as VideoTrack)
                    _events.emit(CallEvent.RemoteTrackReceived(userId))
                }
            }
            .launchIn(scope)

        // Log connection state changes
        pc.onConnectionStateChange
            .onEach { NSLog("IosWebRTCManager: Connection state for $userId: $it") }
            .launchIn(scope)

        pc.onIceConnectionStateChange
            .onEach { NSLog("IosWebRTCManager: ICE connection state for $userId: $it") }
            .launchIn(scope)

        pc.onSignalingStateChange
            .onEach { NSLog("IosWebRTCManager: Signaling state for $userId: $it") }
            .launchIn(scope)

        return pc
    }

    fun toggleAudio(enable: Boolean) {
        localStream?.tracks
            ?.filter { it.kind == MediaStreamTrackKind.Audio }
            ?.forEach { (it as? com.shepeliev.webrtckmp.AudioTrack)?.let { track -> track.enabled = enable } }
    }

    fun toggleVideo(enable: Boolean) {
        localStream?.videoTracks?.forEach { it.enabled = enable }
    }

    suspend fun disconnect() {
        peerConnections.values.forEach { it.close() }
        peerConnections.clear()
        localStream?.release()
        localStream = null
        _localVideoTrack.value = null
        _remoteVideoTracks.value = emptyMap()
        signalingClient.disconnect()
        _state.value = CallState.Idle
    }
}
