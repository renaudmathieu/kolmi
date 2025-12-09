package com.renaudmathieu.kolmi.signaling

import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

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
                    handleMessage(roomId, text, roomManager, this) { userId ->
                        currentUserId = userId
                    }
                }
            }
        } catch (e: Exception) {
            println("WebSocket error: ${e.message}")
        } finally {
            currentUserId?.let { userId ->
                roomManager.leaveRoom(roomId, userId)
                val leaveMessage = signalingJson.encodeToString(
                    SignalingMessage.UserLeft.serializer(),
                    SignalingMessage.UserLeft(userId = userId)
                )
                roomManager.broadcastToRoom(roomId, leaveMessage, userId)
            }
        }
    }
}

private suspend fun handleMessage(
    roomId: String,
    text: String,
    roomManager: RoomManager,
    session: WebSocketSession,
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
                val userJoinedResponse = signalingJson.encodeToString(
                    SignalingMessage.UserJoined.serializer(),
                    SignalingMessage.UserJoined(userId = message.userId, existingUsers = existingUsers)
                )
                session.send(Frame.Text(userJoinedResponse))

                // Notify existing users about the new user
                val newUserNotification = signalingJson.encodeToString(
                    SignalingMessage.UserJoined.serializer(),
                    SignalingMessage.UserJoined(userId = message.userId, existingUsers = emptyList())
                )
                roomManager.broadcastToRoom(roomId, newUserNotification, message.userId)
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
                val leaveMessage = signalingJson.encodeToString(
                    SignalingMessage.UserLeft.serializer(),
                    SignalingMessage.UserLeft(userId = message.userId)
                )
                roomManager.broadcastToRoom(roomId, leaveMessage, message.userId)
            }

            else -> {
                val errorMessage = signalingJson.encodeToString(
                    SignalingMessage.Error.serializer(),
                    SignalingMessage.Error(message = "Unknown message type: $type")
                )
                session.send(Frame.Text(errorMessage))
            }
        }
    } catch (e: Exception) {
        val errorMessage = signalingJson.encodeToString(
            SignalingMessage.Error.serializer(),
            SignalingMessage.Error(message = "Failed to parse message: ${e.message}")
        )
        session.send(Frame.Text(errorMessage))
    }
}
