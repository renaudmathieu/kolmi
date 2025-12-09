package com.renaudmathieu.kolmi.signaling

import io.ktor.websocket.*
import java.util.concurrent.ConcurrentHashMap

data class Participant(
    val userId: String,
    val session: WebSocketSession
)

class RoomManager {
    private val rooms = ConcurrentHashMap<String, MutableMap<String, Participant>>()

    /**
     * Ajoute un participant à une room et retourne la liste des utilisateurs existants
     */
    fun joinRoom(roomId: String, userId: String, session: WebSocketSession): List<String> {
        val room = rooms.getOrPut(roomId) { ConcurrentHashMap() }
        val existingUsers = room.keys.toList()
        room[userId] = Participant(userId, session)
        return existingUsers
    }

    /**
     * Retire un participant d'une room
     * Supprime la room si elle devient vide
     */
    fun leaveRoom(roomId: String, userId: String) {
        rooms[roomId]?.remove(userId)
        if (rooms[roomId]?.isEmpty() == true) {
            rooms.remove(roomId)
        }
    }

    /**
     * Récupère un participant spécifique
     */
    fun getParticipant(roomId: String, userId: String): Participant? {
        return rooms[roomId]?.get(userId)
    }

    /**
     * Récupère tous les participants sauf un
     */
    fun getOtherParticipants(roomId: String, excludeUserId: String): List<Participant> {
        return rooms[roomId]?.values?.filter { it.userId != excludeUserId } ?: emptyList()
    }

    /**
     * Récupère tous les participants d'une room
     */
    fun getRoomParticipants(roomId: String): List<Participant> {
        return rooms[roomId]?.values?.toList() ?: emptyList()
    }

    /**
     * Envoie un message à tous les participants d'une room
     * @param excludeUserId Optionnel - exclut un utilisateur de l'envoi
     */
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

    /**
     * Envoie un message à un utilisateur spécifique
     */
    suspend fun sendToUser(roomId: String, userId: String, message: String) {
        getParticipant(roomId, userId)?.session?.send(Frame.Text(message))
    }
}
