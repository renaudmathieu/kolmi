package com.renaudmathieu.kolmi.signaling

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Configuration du parser JSON
val signalingJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * TODO 1: Définir la sealed class SignalingMessage
 *
 * Cette classe représente tous les types de messages échangés
 * entre le client et le serveur de signalisation.
 *
 * Chaque sous-classe doit :
 * - Être annotée avec @Serializable
 * - Être annotée avec @SerialName("type-name")
 * - Avoir une propriété `type` avec une valeur par défaut
 *
 * Messages à implémenter :
 * 1. Join - Client rejoint une room (userId)
 * 2. Offer - Client envoie une offre SDP (userId, targetUserId, sdp)
 * 3. Answer - Client envoie une réponse SDP (userId, targetUserId, sdp)
 * 4. IceCandidate - Client envoie un candidat ICE (userId, targetUserId, candidate, sdpMid?, sdpMLineIndex?)
 * 5. Leave - Client quitte la room (userId)
 * 6. UserJoined - Serveur notifie l'arrivée (userId, existingUsers)
 * 7. UserLeft - Serveur notifie le départ (userId)
 * 8. Error - Serveur envoie une erreur (message)
 */

@Serializable
sealed class SignalingMessage {
    abstract val type: String

    // TODO: Implémenter Join
    // @Serializable
    // @SerialName("join")
    // data class Join(...) : SignalingMessage()

    // TODO: Implémenter Offer

    // TODO: Implémenter Answer

    // TODO: Implémenter IceCandidate

    // TODO: Implémenter Leave

    // TODO: Implémenter UserJoined

    // TODO: Implémenter UserLeft

    // TODO: Implémenter Error
}
