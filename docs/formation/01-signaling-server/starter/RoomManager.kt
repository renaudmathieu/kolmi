package com.renaudmathieu.kolmi.signaling

import io.ktor.websocket.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Représente un participant dans une room
 */
data class Participant(
    val userId: String,
    val session: WebSocketSession
)

/**
 * TODO 2: Implémenter le RoomManager
 *
 * Le RoomManager gère :
 * - Les rooms (identifiées par un roomId)
 * - Les participants dans chaque room
 * - L'envoi de messages aux participants
 *
 * Structure de données recommandée :
 * rooms: Map<RoomId, Map<UserId, Participant>>
 */
class RoomManager {
    // Structure thread-safe pour stocker les rooms
    private val rooms = ConcurrentHashMap<String, MutableMap<String, Participant>>()

    /**
     * TODO 2.1: Ajouter un participant à une room
     *
     * @param roomId Identifiant de la room
     * @param userId Identifiant du participant
     * @param session Session WebSocket du participant
     * @return Liste des userIds déjà présents dans la room (AVANT l'ajout)
     *
     * Étapes :
     * 1. Récupérer ou créer la room
     * 2. Sauvegarder la liste des utilisateurs existants
     * 3. Ajouter le nouveau participant
     * 4. Retourner la liste des utilisateurs existants
     */
    fun joinRoom(roomId: String, userId: String, session: WebSocketSession): List<String> {
        // TODO: Implémenter
        return emptyList()
    }

    /**
     * TODO 2.2: Retirer un participant d'une room
     *
     * @param roomId Identifiant de la room
     * @param userId Identifiant du participant à retirer
     *
     * Étapes :
     * 1. Retirer le participant de la room
     * 2. Si la room est vide, la supprimer
     */
    fun leaveRoom(roomId: String, userId: String) {
        // TODO: Implémenter
    }

    /**
     * TODO 2.3: Récupérer un participant
     */
    fun getParticipant(roomId: String, userId: String): Participant? {
        // TODO: Implémenter
        return null
    }

    /**
     * TODO 2.4: Récupérer tous les autres participants d'une room
     */
    fun getOtherParticipants(roomId: String, excludeUserId: String): List<Participant> {
        // TODO: Implémenter
        return emptyList()
    }

    /**
     * TODO 2.5: Envoyer un message à tous les participants d'une room
     *
     * @param roomId Identifiant de la room
     * @param message Message à envoyer (JSON string)
     * @param excludeUserId Optionnel - UserId à exclure de l'envoi
     */
    suspend fun broadcastToRoom(roomId: String, message: String, excludeUserId: String? = null) {
        // TODO: Implémenter
        // Hint: Utiliser participant.session.send(Frame.Text(message))
    }

    /**
     * TODO 2.6: Envoyer un message à un participant spécifique
     *
     * @param roomId Identifiant de la room
     * @param userId Identifiant du destinataire
     * @param message Message à envoyer (JSON string)
     */
    suspend fun sendToUser(roomId: String, userId: String, message: String) {
        // TODO: Implémenter
    }
}
