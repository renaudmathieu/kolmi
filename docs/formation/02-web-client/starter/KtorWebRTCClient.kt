package com.renaudmathieu.kolmi.webrtc

import io.ktor.client.plugins.webrtc.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * TODO 2: Client WebRTC utilisant Ktor WebRTC
 *
 * Ce client :
 * - Gère l'accès à la caméra/micro via getUserMedia
 * - Crée et gère les PeerConnections
 * - Écoute les événements de signalisation
 * - Émet l'état de l'appel via StateFlow
 */
class KtorWebRTCClient(
    private val roomId: String,
    private val userId: String,
    private val scope: CoroutineScope
) {
    // TODO 2.1: Créer le WebRtcClient Ktor
    private val webRtcClient = WebRtcClient()

    // Client de signalisation
    private val signalingClient = KtorSignalingClient(roomId, userId)

    // Map des PeerConnections par userId distant
    private val peerConnections = mutableMapOf<String, WebRtcPeerConnection>()

    // Buffer pour les ICE candidates arrivant avant la PeerConnection
    private val pendingIceCandidates = mutableMapOf<String, MutableList<PendingIceCandidate>>()

    // États observables
    private val _state = MutableStateFlow<CallState>(CallState.Idle)
    val state: StateFlow<CallState> = _state.asStateFlow()

    private val _localAudioTrack = MutableStateFlow<WebRtcMedia.Track?>(null)
    private val _localVideoTrack = MutableStateFlow<WebRtcMedia.Track?>(null)
    val localVideoTrack: StateFlow<WebRtcMedia.Track?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, WebRtcMedia.Track>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, WebRtcMedia.Track>> = _remoteVideoTracks.asStateFlow()

    private val _events = MutableSharedFlow<CallEvent>()
    val events: SharedFlow<CallEvent> = _events.asSharedFlow()

    // Data class pour les ICE candidates en attente
    data class PendingIceCandidate(
        val candidate: String,
        val sdpMid: String?,
        val sdpMLineIndex: Int?
    )

    /**
     * TODO 2.2: Démarrer l'appel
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

            // TODO: Obtenir les médias locaux
            // val media = webRtcClient.getUserMedia(audio = true, video = true)
            // _localAudioTrack.value = media.audioTrack
            // _localVideoTrack.value = media.videoTrack

            _state.value = CallState.CameraReady

            // TODO: Se connecter à la signalisation
            // signalingClient.connect(scope)

            // TODO: Écouter les événements
            // collectSignalingEvents()

            _state.value = CallState.Connecting

        } catch (e: Exception) {
            handleError(e)
        }
    }

    /**
     * TODO 2.3: Écouter les événements de signalisation
     */
    private fun collectSignalingEvents() {
        scope.launch {
            signalingClient.events.collect { event ->
                when (event) {
                    is SignalingEvent.UserJoined -> {
                        // TODO: Créer une PeerConnection et initier si nécessaire
                    }

                    is SignalingEvent.UserLeft -> {
                        // TODO: Fermer la PeerConnection et retirer les tracks
                    }

                    is SignalingEvent.OfferReceived -> {
                        // TODO: Traiter l'offre reçue
                    }

                    is SignalingEvent.AnswerReceived -> {
                        // TODO: Traiter la réponse reçue
                    }

                    is SignalingEvent.IceCandidateReceived -> {
                        // TODO: Ajouter le candidat ICE
                    }

                    is SignalingEvent.Connected -> {
                        println("WebRTCClient: Signaling connected")
                    }

                    is SignalingEvent.Disconnected -> {
                        println("WebRTCClient: Signaling disconnected")
                    }

                    is SignalingEvent.Error -> {
                        _state.value = CallState.Error(event.message)
                    }
                }
            }
        }
    }

    /**
     * TODO 2.4: Créer une PeerConnection pour un utilisateur distant
     */
    private suspend fun createPeerConnection(remoteUserId: String): WebRtcPeerConnection {
        // TODO: Créer la configuration ICE
        val config = WebRtcConfiguration(
            iceServers = WebRTCConfig.iceServers.map { url ->
                WebRtcIceServer(urls = url)
            }
        )

        // TODO: Créer la PeerConnection
        val pc = webRtcClient.createPeerConnection(config)
        peerConnections[remoteUserId] = pc

        // TODO: Ajouter les tracks locaux
        // _localAudioTrack.value?.let { pc.addTrack(it) }
        // _localVideoTrack.value?.let { pc.addTrack(it) }

        // TODO: Collecter les ICE candidates
        // scope.launch { collectIceCandidates(remoteUserId, pc) }

        // TODO: Collecter les track events
        // scope.launch { collectTrackEvents(remoteUserId, pc) }

        // TODO: Flush les ICE candidates en attente
        // flushPendingIceCandidates(remoteUserId, pc)

        return pc
    }

    /**
     * TODO 2.5: Collecter et envoyer les ICE candidates
     */
    private suspend fun collectIceCandidates(remoteUserId: String, pc: WebRtcPeerConnection) {
        pc.iceCandidates.collect { candidate ->
            // TODO: Envoyer le candidat via signaling
        }
    }

    /**
     * TODO 2.6: Collecter les événements de track (ajout/suppression)
     */
    private suspend fun collectTrackEvents(remoteUserId: String, pc: WebRtcPeerConnection) {
        pc.trackEvents.collect { event ->
            when (event) {
                is TrackEvent.Add -> {
                    // TODO: Ajouter le track aux remoteVideoTracks
                }
                is TrackEvent.Remove -> {
                    // TODO: Retirer le track
                }
            }
        }
    }

    /**
     * TODO 2.7: Initier une connexion (créer et envoyer une offre)
     */
    private suspend fun initiateConnection(remoteUserId: String) {
        val pc = createPeerConnection(remoteUserId)

        // TODO: Créer l'offre
        // val offer = pc.createOffer()

        // TODO: Définir la description locale
        // pc.setLocalDescription(offer)

        // TODO: Envoyer l'offre via signaling
        // signalingClient.sendOffer(remoteUserId, offer.sdp)
    }

    /**
     * TODO 2.8: Traiter une offre reçue
     */
    private suspend fun handleOffer(fromUserId: String, sdp: String) {
        val pc = peerConnections[fromUserId] ?: createPeerConnection(fromUserId)

        // TODO: Définir la description distante
        // pc.setRemoteDescription(SessionDescription(type = "offer", sdp = sdp))

        // TODO: Créer la réponse
        // val answer = pc.createAnswer()

        // TODO: Définir la description locale
        // pc.setLocalDescription(answer)

        // TODO: Envoyer la réponse
        // signalingClient.sendAnswer(fromUserId, answer.sdp)

        updateConnectionState()
    }

    /**
     * TODO 2.9: Traiter une réponse reçue
     */
    private suspend fun handleAnswer(fromUserId: String, sdp: String) {
        val pc = peerConnections[fromUserId] ?: return

        // TODO: Définir la description distante
        // pc.setRemoteDescription(SessionDescription(type = "answer", sdp = sdp))

        updateConnectionState()
    }

    /**
     * TODO 2.10: Ajouter un ICE candidate (avec buffering)
     */
    private suspend fun addIceCandidate(
        fromUserId: String,
        candidate: String,
        sdpMid: String?,
        sdpMLineIndex: Int?
    ) {
        val pc = peerConnections[fromUserId]

        if (pc == null) {
            // TODO: Buffer le candidat
            pendingIceCandidates.getOrPut(fromUserId) { mutableListOf() }
                .add(PendingIceCandidate(candidate, sdpMid, sdpMLineIndex))
        } else {
            // TODO: Ajouter directement
            // pc.addIceCandidate(IceCandidate(candidate, sdpMid, sdpMLineIndex))
        }
    }

    /**
     * TODO 2.11: Flush les ICE candidates en attente
     */
    private suspend fun flushPendingIceCandidates(remoteUserId: String, pc: WebRtcPeerConnection) {
        pendingIceCandidates[remoteUserId]?.forEach { pending ->
            // TODO: Ajouter chaque candidat
        }
        pendingIceCandidates.remove(remoteUserId)
    }

    /**
     * Activer/désactiver l'audio
     */
    fun toggleAudio(enable: Boolean) {
        _localAudioTrack.value?.enabled = enable
    }

    /**
     * Activer/désactiver la vidéo
     */
    fun toggleVideo(enable: Boolean) {
        _localVideoTrack.value?.enabled = enable
    }

    /**
     * Se déconnecter
     */
    suspend fun disconnect() {
        peerConnections.values.forEach { it.close() }
        peerConnections.clear()
        _remoteVideoTracks.value = emptyMap()
        signalingClient.disconnect()
        _state.value = CallState.Idle
    }

    private fun updateConnectionState() {
        if (peerConnections.isNotEmpty()) {
            _state.value = CallState.Connected
        }
    }

    private fun handleError(e: Exception) {
        val message = when {
            e.message?.contains("NotAllowedError") == true -> "Permission denied"
            e.message?.contains("NotFoundError") == true -> "No camera/microphone found"
            e.message?.contains("NotReadableError") == true -> "Device already in use"
            else -> e.message ?: "Unknown error"
        }
        _state.value = CallState.Error(message)
    }
}
