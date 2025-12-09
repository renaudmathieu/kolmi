package com.renaudmathieu.kolmi.signaling

import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.slf4j.Logger

// Helper function to reduce serialization boilerplate
private inline fun <reified T> encode(value: T): String =
    signalingJson.encodeToString(kotlinx.serialization.serializer<T>(), value)

fun Route.signalingRoutes(roomManager: RoomManager) {
    webSocket("/signaling/{roomId}") {
        val roomId = call.parameters["roomId"] ?: run {
            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Room ID required"))
            return@webSocket
        }

        var currentUserId: String? = null

        try {
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    val text = frame.readText()
                    handleMessage(roomId, text, roomManager, this, call.application.log) { userId ->
                        currentUserId = userId
                    }
                }
            }
        } catch (e: Exception) {
            call.application.log.error("WebSocket error in room $roomId", e)
        } finally {
            currentUserId?.let { userId ->
                roomManager.leaveRoom(roomId, userId)
                roomManager.broadcastToRoom(roomId, encode(SignalingMessage.UserLeft(userId = userId)), userId)
            }
        }
    }
}

private suspend fun handleMessage(
    roomId: String,
    text: String,
    roomManager: RoomManager,
    session: WebSocketSession,
    log: Logger,
    onUserJoined: (String) -> Unit
) {
    try {
        val jsonObject = signalingJson.decodeFromString<JsonObject>(text)
        val type = jsonObject["type"]?.jsonPrimitive?.content

        when (type) {
            "join" -> {
                val message = signalingJson.decodeFromString<SignalingMessage.Join>(text)
                val existingUsers = roomManager.joinRoom(roomId, message.userId, session)
                onUserJoined(message.userId)

                // Send user-joined to the new user with list of existing users
                session.send(Frame.Text(
                    encode(SignalingMessage.UserJoined(userId = message.userId, existingUsers = existingUsers))
                ))

                // Notify existing users about the new user
                roomManager.broadcastToRoom(
                    roomId,
                    encode(SignalingMessage.UserJoined(userId = message.userId, existingUsers = emptyList())),
                    message.userId
                )
            }

            "offer" -> {
                val message = signalingJson.decodeFromString<SignalingMessage.Offer>(text)
                roomManager.sendToUser(roomId, message.targetUserId, text)
            }

            "answer" -> {
                val message = signalingJson.decodeFromString<SignalingMessage.Answer>(text)
                roomManager.sendToUser(roomId, message.targetUserId, text)
            }

            "ice-candidate" -> {
                val message = signalingJson.decodeFromString<SignalingMessage.IceCandidate>(text)
                roomManager.sendToUser(roomId, message.targetUserId, text)
            }

            "leave" -> {
                val message = signalingJson.decodeFromString<SignalingMessage.Leave>(text)
                roomManager.leaveRoom(roomId, message.userId)
                roomManager.broadcastToRoom(
                    roomId,
                    encode(SignalingMessage.UserLeft(userId = message.userId)),
                    message.userId
                )
            }

            else -> {
                log.warn("Unknown message type: $type in room $roomId")
                session.send(Frame.Text(encode(SignalingMessage.Error(message = "Unknown message type: $type"))))
            }
        }
    } catch (e: Exception) {
        log.error("Failed to parse message in room $roomId", e)
        session.send(Frame.Text(encode(SignalingMessage.Error(message = "Failed to parse message: ${e.message}"))))
    }
}
