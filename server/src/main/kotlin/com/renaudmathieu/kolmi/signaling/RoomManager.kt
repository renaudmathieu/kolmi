package com.renaudmathieu.kolmi.signaling

import com.renaudmathieu.kolmi.routes.RoomInfo
import com.renaudmathieu.kolmi.routes.Stats
import io.ktor.websocket.*
import java.util.concurrent.ConcurrentHashMap

data class Participant(
    val userId: String,
    val session: WebSocketSession
)

class RoomManager {
    private val rooms = ConcurrentHashMap<String, MutableMap<String, Participant>>()

    fun getStats(): Stats {
        val roomList = rooms.map { (roomId, participants) ->
            RoomInfo(roomId = roomId, participants = participants.size)
        }
        return Stats(
            activeRooms = rooms.size,
            totalParticipants = rooms.values.sumOf { it.size },
            rooms = roomList
        )
    }

    fun joinRoom(roomId: String, userId: String, session: WebSocketSession): List<String> {
        val room = rooms.getOrPut(roomId) { ConcurrentHashMap() }
        val existingUsers = room.keys.toList()
        room[userId] = Participant(userId, session)
        return existingUsers
    }

    fun leaveRoom(roomId: String, userId: String) {
        rooms[roomId]?.remove(userId)
        if (rooms[roomId]?.isEmpty() == true) {
            rooms.remove(roomId)
        }
    }

    fun getParticipant(roomId: String, userId: String): Participant? {
        return rooms[roomId]?.get(userId)
    }

    fun getOtherParticipants(roomId: String, excludeUserId: String): List<Participant> {
        return rooms[roomId]?.values?.filter { it.userId != excludeUserId } ?: emptyList()
    }

    fun getRoomParticipants(roomId: String): List<Participant> {
        return rooms[roomId]?.values?.toList() ?: emptyList()
    }

    suspend fun broadcastToRoom(roomId: String, message: String, excludeUserId: String? = null) {
        val participants = if (excludeUserId != null) {
            getOtherParticipants(roomId, excludeUserId)
        } else {
            getRoomParticipants(roomId)
        }

        participants.forEach { participant ->
            try {
                participant.session.send(Frame.Text(message))
            } catch (e: Exception) {
                // Session might be closed, ignore
            }
        }
    }

    suspend fun sendToUser(roomId: String, userId: String, message: String) {
        getParticipant(roomId, userId)?.session?.send(Frame.Text(message))
    }
}
