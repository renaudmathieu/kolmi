package com.renaudmathieu.kolmi.webrtc

import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * TODO 1: Client de signalisation WebSocket pour JS/WASM
 *
 * Ce client :
 * - Se connecte au serveur de signalisation via WebSocket
 * - Envoie les messages JOIN, OFFER, ANSWER, ICE-CANDIDATE, LEAVE
 * - Parse les messages reçus et émet des SignalingEvent
 */

/**
 * Événements émis par le client de signalisation
 */
sealed class SignalingEvent {
    data object Connected : SignalingEvent()
    data object Disconnected : SignalingEvent()
    data class Error(val message: String) : SignalingEvent()
    data class UserJoined(val userId: String, val shouldInitiate: Boolean) : SignalingEvent()
    data class UserLeft(val userId: String) : SignalingEvent()
    data class OfferReceived(val fromUserId: String, val sdp: String) : SignalingEvent()
    data class AnswerReceived(val fromUserId: String, val sdp: String) : SignalingEvent()
    data class IceCandidateReceived(
        val fromUserId: String,
        val candidate: String,
        val sdpMid: String?,
        val sdpMLineIndex: Int?
    ) : SignalingEvent()
}

class KtorSignalingClient(
    private val roomId: String,
    private val userId: String
) {
    private val json = Json { ignoreUnknownKeys = true }

    // TODO 1.1: Créer le HttpClient avec le plugin WebSockets
    private val httpClient = HttpClient {
        install(WebSockets)
    }

    private var webSocketSession: WebSocketSession? = null

    // Flow pour émettre les événements
    private val _events = MutableSharedFlow<SignalingEvent>()
    val events: SharedFlow<SignalingEvent> = _events.asSharedFlow()

    /**
     * TODO 1.2: Se connecter au serveur de signalisation
     *
     * Étapes :
     * 1. Établir une connexion WebSocket vers ws://host:port/signaling/{roomId}
     * 2. Envoyer le message JOIN
     * 3. Émettre SignalingEvent.Connected
     * 4. Lancer une coroutine pour lire les messages entrants
     */
    suspend fun connect(scope: CoroutineScope) {
        try {
            // TODO: Implémenter la connexion WebSocket
            // Hint: httpClient.webSocket(host, port, path) { ... }

            // TODO: Envoyer le message JOIN
            // sendJoin()

            // TODO: Émettre l'événement Connected
            // _events.emit(SignalingEvent.Connected)

            // TODO: Lancer la boucle de lecture des messages
            // scope.launch { readMessages() }

        } catch (e: Exception) {
            println("SignalingClient: Connection error - ${e.message}")
            _events.emit(SignalingEvent.Error("Connection failed: ${e.message}"))
        }
    }

    /**
     * TODO 1.3: Lire les messages entrants
     */
    private suspend fun readMessages() {
        try {
            webSocketSession?.let { session ->
                for (frame in session.incoming) {
                    if (frame is Frame.Text) {
                        val text = frame.readText()
                        // TODO: Parser et traiter le message
                        // parseAndEmitEvent(text)
                    }
                }
            }
        } catch (e: Exception) {
            println("SignalingClient: Read error - ${e.message}")
        } finally {
            _events.emit(SignalingEvent.Disconnected)
        }
    }

    /**
     * TODO 1.4: Parser un message JSON et émettre l'événement correspondant
     */
    private suspend fun parseAndEmitEvent(text: String) {
        try {
            val jsonObject = json.decodeFromString<JsonObject>(text)
            val type = jsonObject["type"]?.jsonPrimitive?.content

            when (type) {
                "user-joined" -> {
                    // TODO: Extraire userId et existingUsers
                    // Émettre SignalingEvent.UserJoined pour chaque existingUser
                    // puis pour le nouveau userId
                }

                "user-left" -> {
                    // TODO: Émettre SignalingEvent.UserLeft
                }

                "offer" -> {
                    // TODO: Émettre SignalingEvent.OfferReceived
                }

                "answer" -> {
                    // TODO: Émettre SignalingEvent.AnswerReceived
                }

                "ice-candidate" -> {
                    // TODO: Émettre SignalingEvent.IceCandidateReceived
                }

                "error" -> {
                    // TODO: Émettre SignalingEvent.Error
                }
            }
        } catch (e: Exception) {
            println("SignalingClient: Parse error - ${e.message}")
        }
    }

    /**
     * TODO 1.5: Envoyer le message JOIN
     */
    private suspend fun sendJoin() {
        val message = """{"type": "join", "userId": "$userId"}"""
        // TODO: Envoyer via WebSocket
    }

    /**
     * TODO 1.6: Envoyer une offre SDP
     */
    suspend fun sendOffer(targetUserId: String, sdp: String) {
        // TODO: Construire et envoyer le message JSON
    }

    /**
     * TODO 1.7: Envoyer une réponse SDP
     */
    suspend fun sendAnswer(targetUserId: String, sdp: String) {
        // TODO: Construire et envoyer le message JSON
    }

    /**
     * TODO 1.8: Envoyer un ICE candidate
     */
    suspend fun sendIceCandidate(
        targetUserId: String,
        candidate: String,
        sdpMid: String?,
        sdpMLineIndex: Int?
    ) {
        // TODO: Construire et envoyer le message JSON
    }

    /**
     * TODO 1.9: Se déconnecter proprement
     */
    suspend fun disconnect() {
        // TODO: Envoyer LEAVE, fermer la session, fermer le client
    }
}
