package com.renaudmathieu.kolmi.signaling

import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * TODO 3: Implémenter les routes de signalisation
 *
 * Cette fonction configure la route WebSocket /signaling/{roomId}
 */
fun Route.signalingRoutes(roomManager: RoomManager) {
    webSocket("/signaling/{roomId}") {
        // TODO 3.1: Extraire le roomId des paramètres
        // Si absent, fermer la connexion avec un code d'erreur
        val roomId = call.parameters["roomId"] ?: run {
            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Room ID required"))
            return@webSocket
        }

        // Variable pour stocker l'userId une fois le JOIN reçu
        var currentUserId: String? = null

        try {
            // TODO 3.2: Boucle de traitement des messages
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    val text = frame.readText()
                    // TODO: Appeler handleMessage()
                }
            }
        } catch (e: Exception) {
            println("WebSocket error: ${e.message}")
        } finally {
            // TODO 3.3: Nettoyer lors de la déconnexion
            // - Appeler roomManager.leaveRoom()
            // - Broadcaster un message USER_LEFT aux autres participants
        }
    }
}

/**
 * TODO 4: Implémenter le handler de messages
 *
 * Cette fonction parse le message JSON et route vers le bon handler
 *
 * @param roomId Identifiant de la room
 * @param text Message JSON brut
 * @param roomManager Instance du RoomManager
 * @param session Session WebSocket courante
 * @param onUserJoined Callback appelé lors d'un JOIN pour sauvegarder l'userId
 */
private suspend fun handleMessage(
    roomId: String,
    text: String,
    roomManager: RoomManager,
    session: WebSocketSession,
    onUserJoined: (String) -> Unit
) {
    try {
        // TODO 4.1: Parser le JSON et extraire le type
        val jsonObject = signalingJson.decodeFromString<JsonObject>(text)
        val type = jsonObject["type"]?.jsonPrimitive?.content

        when (type) {
            "join" -> {
                // TODO 4.2: Handler JOIN
                // 1. Parser le message comme SignalingMessage.Join
                // 2. Appeler roomManager.joinRoom()
                // 3. Appeler onUserJoined(userId)
                // 4. Envoyer USER_JOINED au client avec la liste des existingUsers
                // 5. Broadcaster USER_JOINED aux autres participants
            }

            "offer" -> {
                // TODO 4.3: Handler OFFER
                // 1. Parser le message comme SignalingMessage.Offer
                // 2. Router vers le targetUserId
            }

            "answer" -> {
                // TODO 4.4: Handler ANSWER
                // Similaire à OFFER
            }

            "ice-candidate" -> {
                // TODO 4.5: Handler ICE_CANDIDATE
                // Similaire à OFFER
            }

            "leave" -> {
                // TODO 4.6: Handler LEAVE
                // 1. Parser le message
                // 2. Appeler roomManager.leaveRoom()
                // 3. Broadcaster USER_LEFT
            }

            else -> {
                // TODO 4.7: Envoyer un message d'erreur pour les types inconnus
            }
        }
    } catch (e: Exception) {
        // TODO 4.8: Envoyer un message d'erreur en cas d'exception
        val errorMessage = signalingJson.encodeToString(
            SignalingMessage.Error.serializer(),
            SignalingMessage.Error(message = "Failed to parse message: ${e.message}")
        )
        session.send(Frame.Text(errorMessage))
    }
}
