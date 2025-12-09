package com.renaudmathieu.kolmi.signaling

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val signalingJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Serializable
sealed class SignalingMessage {
    abstract val type: String

    @Serializable
    @SerialName("join")
    data class Join(
        override val type: String = "join",
        val userId: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("offer")
    data class Offer(
        override val type: String = "offer",
        val userId: String,
        val targetUserId: String,
        val sdp: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("answer")
    data class Answer(
        override val type: String = "answer",
        val userId: String,
        val targetUserId: String,
        val sdp: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("ice-candidate")
    data class IceCandidate(
        override val type: String = "ice-candidate",
        val userId: String,
        val targetUserId: String,
        val candidate: String,
        val sdpMid: String?,
        val sdpMLineIndex: Int?
    ) : SignalingMessage()

    @Serializable
    @SerialName("leave")
    data class Leave(
        override val type: String = "leave",
        val userId: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("user-joined")
    data class UserJoined(
        override val type: String = "user-joined",
        val userId: String,
        val existingUsers: List<String>
    ) : SignalingMessage()

    @Serializable
    @SerialName("user-left")
    data class UserLeft(
        override val type: String = "user-left",
        val userId: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("error")
    data class Error(
        override val type: String = "error",
        val message: String
    ) : SignalingMessage()
}
