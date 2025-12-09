package com.renaudmathieu.kolmi.webrtc

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

sealed class CallState {
    data object Idle : CallState()
    data object RequestingCamera : CallState()
    data object CameraReady : CallState()
    data object Connecting : CallState()
    data object Connected : CallState()
    data class Error(val message: String) : CallState()
}

sealed class CallEvent {
    data class RemoteTrackReceived(val userId: String) : CallEvent()
    data class PeerDisconnected(val userId: String) : CallEvent()
}

// Signaling message types (shared between client and server)
@Serializable
sealed class SignalingMessage {
    @Serializable
    @SerialName("join")
    data class Join(
        val type: String = "join",
        val userId: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("offer")
    data class Offer(
        val type: String = "offer",
        val userId: String,
        val targetUserId: String,
        val sdp: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("answer")
    data class Answer(
        val type: String = "answer",
        val userId: String,
        val targetUserId: String,
        val sdp: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("ice-candidate")
    data class IceCandidate(
        val type: String = "ice-candidate",
        val userId: String,
        val targetUserId: String,
        val candidate: String,
        val sdpMid: String?,
        val sdpMLineIndex: Int?
    ) : SignalingMessage()

    @Serializable
    @SerialName("leave")
    data class Leave(
        val type: String = "leave",
        val userId: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("user-joined")
    data class UserJoined(
        val type: String = "user-joined",
        val userId: String,
        val existingUsers: List<String> = emptyList()
    ) : SignalingMessage()

    @Serializable
    @SerialName("user-left")
    data class UserLeft(
        val type: String = "user-left",
        val userId: String
    ) : SignalingMessage()

    @Serializable
    @SerialName("error")
    data class Error(
        val type: String = "error",
        val message: String
    ) : SignalingMessage()
}

// Signaling events emitted by the client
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
