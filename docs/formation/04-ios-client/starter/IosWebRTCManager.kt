package com.renaudmathieu.kolmi.webrtc

import com.shepeliev.webrtckmp.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import platform.Foundation.NSLog

/**
 * TODO: Implémenter le gestionnaire WebRTC pour iOS
 *
 * Ce gestionnaire est quasi-identique à AndroidWebRTCManager.
 * Les principales différences :
 * - Logging avec NSLog au lieu de android.util.Log
 * - Ktor client utilise le moteur Darwin au lieu de OkHttp
 */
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

    // TODO 1: Configuration RTC avec les serveurs ICE
    private val rtcConfig = RtcConfiguration(
        iceServers = WebRTCConfig.iceServers.map {
            IceServer(urls = listOf(it))
        }
    )

    /**
     * TODO 2: Démarrer l'appel
     *
     * Même logique que AndroidWebRTCManager
     */
    suspend fun startCall() {
        try {
            _state.value = CallState.RequestingCamera
            NSLog("IosWebRTCManager: Requesting camera access...")

            // TODO: Obtenir les médias locaux
            // localStream = MediaDevices.getUserMedia(audio = true, video = true)
            // _localVideoTrack.value = localStream?.videoTracks?.firstOrNull()

            _state.value = CallState.CameraReady
            NSLog("IosWebRTCManager: Camera ready")

            // TODO: Se connecter au serveur de signalisation
            _state.value = CallState.Connecting
            // signalingClient.connect(scope)

            // TODO: Écouter les événements de signalisation
            // collectSignalingEvents()

        } catch (e: Exception) {
            NSLog("IosWebRTCManager: Failed to start call: ${e.message}")
            _state.value = CallState.Error(e.message ?: "Failed to start call")
        }
    }

    /**
     * TODO 3: Écouter les événements de signalisation
     */
    private fun collectSignalingEvents() {
        scope.launch {
            // TODO: Collecter et traiter les événements
            // signalingClient.events.collect { event ->
            //     handleSignalingEvent(event)
            // }
        }
    }

    /**
     * TODO 4: Traiter les événements de signalisation
     */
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
                // TODO: handleUserJoined(event.userId, event.shouldInitiate)
            }
            is SignalingEvent.UserLeft -> {
                // TODO: handleUserLeft(event.userId)
            }
            is SignalingEvent.OfferReceived -> {
                // TODO: handleOffer(event.fromUserId, event.sdp)
            }
            is SignalingEvent.AnswerReceived -> {
                // TODO: handleAnswer(event.fromUserId, event.sdp)
            }
            is SignalingEvent.IceCandidateReceived -> {
                // TODO: handleRemoteIceCandidate(...)
            }
        }
    }

    /**
     * TODO 5: Créer une PeerConnection
     */
    private fun createPeerConnection(userId: String): PeerConnection {
        val pc = PeerConnection(rtcConfig)

        // TODO: Configurer les callbacks (onIceCandidate, onTrack, etc.)
        // Même logique que Android avec NSLog au lieu de Log.d

        return pc
    }

    /**
     * TODO 6: Gérer l'arrivée d'un utilisateur
     */
    private suspend fun handleUserJoined(userId: String, shouldInitiate: Boolean) {
        NSLog("IosWebRTCManager: User joined: $userId, shouldInitiate: $shouldInitiate")
        // TODO: Créer la PeerConnection et initier si nécessaire
    }

    /**
     * TODO 7: Traiter une offre reçue
     */
    private suspend fun handleOffer(fromUserId: String, sdp: String) {
        NSLog("IosWebRTCManager: Handling offer from: $fromUserId")
        // TODO: Même logique que Android
    }

    /**
     * TODO 8: Traiter une réponse reçue
     */
    private suspend fun handleAnswer(fromUserId: String, sdp: String) {
        NSLog("IosWebRTCManager: Handling answer from: $fromUserId")
        // TODO: Même logique que Android
    }

    /**
     * TODO 9: Ajouter un ICE candidate
     */
    private suspend fun handleRemoteIceCandidate(
        fromUserId: String,
        candidate: String,
        sdpMid: String?,
        sdpMLineIndex: Int?
    ) {
        // TODO: Même logique que Android avec buffering
    }

    /**
     * TODO 10: Gérer le départ d'un utilisateur
     */
    private fun handleUserLeft(userId: String) {
        // TODO: Fermer la PeerConnection et nettoyer
    }

    fun toggleAudio(enable: Boolean) {
        localStream?.tracks
            ?.filter { it.kind == MediaStreamTrackKind.Audio }
            ?.forEach { (it as? AudioTrack)?.let { track -> track.enabled = enable } }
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
