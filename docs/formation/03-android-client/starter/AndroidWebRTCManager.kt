package com.renaudmathieu.kolmi.webrtc

import android.util.Log
import com.aspect.webrtc.kmp.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * TODO: Implémenter le gestionnaire WebRTC pour Android
 *
 * Ce gestionnaire :
 * - Accède à la caméra et au microphone via webrtc-kmp
 * - Gère les PeerConnections avec les participants distants
 * - Écoute les événements de signalisation
 * - Émet l'état de l'appel via StateFlow
 */
class AndroidWebRTCManager(
    private val roomId: String,
    private val userId: String,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "AndroidWebRTCManager"
    }

    // TODO 1: Créer le client de signalisation
    // private val signalingClient = AndroidSignalingClient(...)

    // Map des PeerConnections par userId distant
    private val peerConnections = mutableMapOf<String, PeerConnection>()

    // Buffer pour les ICE candidates arrivant avant la PeerConnection
    private val pendingIceCandidates = mutableMapOf<String, MutableList<IceCandidate>>()

    // États observables
    private val _state = MutableStateFlow<CallState>(CallState.Idle)
    val state: StateFlow<CallState> = _state.asStateFlow()

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> = _remoteVideoTracks.asStateFlow()

    private val _events = MutableSharedFlow<CallEvent>()
    val events: SharedFlow<CallEvent> = _events.asSharedFlow()

    private var localAudioTrack: AudioTrack? = null

    /**
     * TODO 2: Démarrer l'appel
     *
     * Étapes :
     * 1. Changer l'état à RequestingCamera
     * 2. Appeler getUserMedia pour obtenir les tracks locaux
     * 3. Changer l'état à CameraReady
     * 4. Se connecter au serveur de signalisation
     * 5. Écouter les événements de signalisation
     * 6. Changer l'état à Connecting
     */
    suspend fun startCall() {
        try {
            _state.value = CallState.RequestingCamera
            Log.d(TAG, "Requesting camera access...")

            // TODO: Obtenir les médias locaux avec webrtc-kmp
            // val mediaStream = WebRtc.getUserMedia(audio = true, video = true)
            // localAudioTrack = mediaStream.audioTracks.firstOrNull()
            // _localVideoTrack.value = mediaStream.videoTracks.firstOrNull()

            _state.value = CallState.CameraReady
            Log.d(TAG, "Camera ready")

            // TODO: Se connecter à la signalisation
            // signalingClient.connect(scope)

            // TODO: Écouter les événements
            // collectSignalingEvents()

            _state.value = CallState.Connecting
            Log.d(TAG, "Connecting to signaling server...")

        } catch (e: Exception) {
            Log.e(TAG, "Failed to start call", e)
            _state.value = CallState.Error(e.message ?: "Unknown error")
        }
    }

    /**
     * TODO 3: Écouter les événements de signalisation
     */
    private fun collectSignalingEvents() {
        scope.launch {
            // TODO: Collecter les événements du signalingClient
            // signalingClient.events.collect { event ->
            //     when (event) {
            //         is SignalingEvent.UserJoined -> handleUserJoined(event)
            //         is SignalingEvent.UserLeft -> handleUserLeft(event)
            //         is SignalingEvent.OfferReceived -> handleOffer(event)
            //         is SignalingEvent.AnswerReceived -> handleAnswer(event)
            //         is SignalingEvent.IceCandidateReceived -> handleIceCandidate(event)
            //         ...
            //     }
            // }
        }
    }

    /**
     * TODO 4: Créer une PeerConnection pour un utilisateur distant
     */
    private suspend fun createPeerConnection(remoteUserId: String): PeerConnection {
        Log.d(TAG, "Creating peer connection for: $remoteUserId")

        // TODO: Créer la configuration RTC
        val rtcConfig = RtcConfiguration(
            iceServers = WebRTCConfig.iceServers.map { url ->
                IceServer(urls = listOf(url))
            }
        )

        // TODO: Créer la PeerConnection
        // val pc = WebRtc.createPeerConnection(rtcConfig) { ... }

        // TODO: Ajouter les tracks locaux
        // localAudioTrack?.let { pc.addTrack(it) }
        // _localVideoTrack.value?.let { pc.addTrack(it) }

        // TODO: Configurer les callbacks (onIceCandidate, onTrack, etc.)

        // TODO: Stocker et retourner la PeerConnection
        // peerConnections[remoteUserId] = pc
        // return pc

        throw NotImplementedError("TODO: Implement createPeerConnection")
    }

    /**
     * TODO 5: Gérer l'arrivée d'un utilisateur
     */
    private suspend fun handleUserJoined(userId: String, shouldInitiate: Boolean) {
        Log.d(TAG, "User joined: $userId, shouldInitiate: $shouldInitiate")

        // TODO: Créer la PeerConnection
        // createPeerConnection(userId)

        // TODO: Si on doit initier, créer et envoyer une offre
        // if (shouldInitiate) {
        //     createAndSendOffer(userId)
        // }
    }

    /**
     * TODO 6: Créer et envoyer une offre
     */
    private suspend fun createAndSendOffer(remoteUserId: String) {
        val pc = peerConnections[remoteUserId] ?: return

        // TODO: Créer l'offre
        // val offer = pc.createOffer()

        // TODO: Définir la description locale
        // pc.setLocalDescription(offer)

        // TODO: Envoyer via signaling
        // signalingClient.sendOffer(remoteUserId, offer.sdp)
    }

    /**
     * TODO 7: Traiter une offre reçue
     */
    private suspend fun handleOffer(fromUserId: String, sdp: String) {
        Log.d(TAG, "Handling offer from: $fromUserId")

        // TODO: Créer ou récupérer la PeerConnection
        // val pc = peerConnections[fromUserId] ?: createPeerConnection(fromUserId)

        // TODO: Définir la description distante
        // pc.setRemoteDescription(SessionDescription(SessionDescription.Type.OFFER, sdp))

        // TODO: Créer la réponse
        // val answer = pc.createAnswer()

        // TODO: Définir la description locale
        // pc.setLocalDescription(answer)

        // TODO: Envoyer la réponse
        // signalingClient.sendAnswer(fromUserId, answer.sdp)

        updateConnectionState()
    }

    /**
     * TODO 8: Traiter une réponse reçue
     */
    private suspend fun handleAnswer(fromUserId: String, sdp: String) {
        Log.d(TAG, "Handling answer from: $fromUserId")
        val pc = peerConnections[fromUserId] ?: return

        // TODO: Définir la description distante
        // pc.setRemoteDescription(SessionDescription(SessionDescription.Type.ANSWER, sdp))

        updateConnectionState()
    }

    /**
     * TODO 9: Ajouter un ICE candidate
     */
    private suspend fun handleIceCandidate(
        fromUserId: String,
        candidate: String,
        sdpMid: String?,
        sdpMLineIndex: Int?
    ) {
        val pc = peerConnections[fromUserId]

        if (pc == null) {
            // Buffer le candidat
            Log.d(TAG, "Buffering ICE candidate for: $fromUserId")
            pendingIceCandidates.getOrPut(fromUserId) { mutableListOf() }
                .add(IceCandidate(sdpMid ?: "", sdpMLineIndex ?: 0, candidate))
        } else {
            // Ajouter directement
            // TODO: pc.addIceCandidate(IceCandidate(...))
        }
    }

    /**
     * Activer/désactiver l'audio
     */
    fun toggleAudio(enable: Boolean) {
        localAudioTrack?.setEnabled(enable)
        Log.d(TAG, "Audio ${if (enable) "enabled" else "disabled"}")
    }

    /**
     * Activer/désactiver la vidéo
     */
    fun toggleVideo(enable: Boolean) {
        _localVideoTrack.value?.setEnabled(enable)
        Log.d(TAG, "Video ${if (enable) "enabled" else "disabled"}")
    }

    /**
     * Se déconnecter
     */
    suspend fun disconnect() {
        Log.d(TAG, "Disconnecting...")

        peerConnections.values.forEach { it.close() }
        peerConnections.clear()

        localAudioTrack?.dispose()
        _localVideoTrack.value?.dispose()

        _localVideoTrack.value = null
        _remoteVideoTracks.value = emptyMap()

        // TODO: signalingClient.disconnect()

        _state.value = CallState.Idle
    }

    private fun updateConnectionState() {
        if (peerConnections.isNotEmpty()) {
            _state.value = CallState.Connected
        }
    }
}
