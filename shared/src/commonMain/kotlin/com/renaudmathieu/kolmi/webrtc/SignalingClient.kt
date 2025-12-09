package com.renaudmathieu.kolmi.webrtc

import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Unified SignalingClient for all platforms.
 * Platform-specific code only needs to provide the HttpClient with the appropriate engine.
 */
class SignalingClient(
    private val httpClient: HttpClient,
    private val serverHost: String,
    private val serverPort: Int,
    private val roomId: String,
    private val userId: String,
    private val logger: (String) -> Unit = ::println,
    private val closeHttpClientOnDisconnect: Boolean = false
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _events = MutableSharedFlow<SignalingEvent>(replay = 1, extraBufferCapacity = 10)
    val events: SharedFlow<SignalingEvent> = _events.asSharedFlow()

    private var session: WebSocketSession? = null
    private var connectionJob: Job? = null

    suspend fun connect(scope: CoroutineScope) {
        connectionJob = scope.launch {
            try {
                httpClient.webSocket(
                    host = serverHost,
                    port = serverPort,
                    path = "/signaling/$roomId"
                ) {
                    session = this
                    logger("SignalingClient: WebSocket connected to signaling server")

                    sendJoin()
                    _events.emit(SignalingEvent.Connected)

                    for (frame in incoming) {
                        when (frame) {
                            is Frame.Text -> {
                                val text = frame.readText()
                                handleMessage(text)
                            }
                            is Frame.Close -> {
                                logger("SignalingClient: WebSocket closed by server")
                                _events.emit(SignalingEvent.Disconnected)
                            }
                            else -> { /* ignore other frame types */ }
                        }
                    }
                }
            } catch (e: Exception) {
                logger("SignalingClient: WebSocket error: ${e.message}")
                _events.emit(SignalingEvent.Error(e.message ?: "Connection failed"))
            } finally {
                session = null
                _events.emit(SignalingEvent.Disconnected)
            }
        }
    }

    private suspend fun handleMessage(data: String) {
        try {
            val jsonElement = json.parseToJsonElement(data)
            val type = (jsonElement as? JsonObject)?.get("type")?.jsonPrimitive?.content

            when (type) {
                "user-joined" -> {
                    val msg = json.decodeFromString<SignalingMessage.UserJoined>(data)
                    if (msg.userId != userId) {
                        _events.emit(SignalingEvent.UserJoined(msg.userId, shouldInitiate = true))
                    } else {
                        msg.existingUsers.forEach { existingUserId ->
                            _events.emit(SignalingEvent.UserJoined(existingUserId, shouldInitiate = false))
                        }
                    }
                }
                "user-left" -> {
                    val msg = json.decodeFromString<SignalingMessage.UserLeft>(data)
                    _events.emit(SignalingEvent.UserLeft(msg.userId))
                }
                "offer" -> {
                    val msg = json.decodeFromString<SignalingMessage.Offer>(data)
                    _events.emit(SignalingEvent.OfferReceived(msg.userId, msg.sdp))
                }
                "answer" -> {
                    val msg = json.decodeFromString<SignalingMessage.Answer>(data)
                    _events.emit(SignalingEvent.AnswerReceived(msg.userId, msg.sdp))
                }
                "ice-candidate" -> {
                    val msg = json.decodeFromString<SignalingMessage.IceCandidate>(data)
                    _events.emit(
                        SignalingEvent.IceCandidateReceived(
                            msg.userId,
                            msg.candidate,
                            msg.sdpMid,
                            msg.sdpMLineIndex
                        )
                    )
                }
                "error" -> {
                    val msg = json.decodeFromString<SignalingMessage.Error>(data)
                    logger("SignalingClient: Signaling error: ${msg.message}")
                    _events.emit(SignalingEvent.Error(msg.message))
                }
                else -> {
                    logger("SignalingClient: Unknown message type: $type")
                }
            }
        } catch (e: Exception) {
            logger("SignalingClient: Failed to parse message: ${e.message}")
        }
    }

    private suspend fun sendJoin() {
        val msg = SignalingMessage.Join(userId = userId)
        send(json.encodeToString(SignalingMessage.Join.serializer(), msg))
    }

    suspend fun sendOffer(targetUserId: String, sdp: String) {
        val msg = SignalingMessage.Offer(userId = userId, targetUserId = targetUserId, sdp = sdp)
        send(json.encodeToString(SignalingMessage.Offer.serializer(), msg))
    }

    suspend fun sendAnswer(targetUserId: String, sdp: String) {
        val msg = SignalingMessage.Answer(userId = userId, targetUserId = targetUserId, sdp = sdp)
        send(json.encodeToString(SignalingMessage.Answer.serializer(), msg))
    }

    suspend fun sendIceCandidate(
        targetUserId: String,
        candidate: String,
        sdpMid: String?,
        sdpMLineIndex: Int?
    ) {
        val msg = SignalingMessage.IceCandidate(
            userId = userId,
            targetUserId = targetUserId,
            candidate = candidate,
            sdpMid = sdpMid,
            sdpMLineIndex = sdpMLineIndex
        )
        send(json.encodeToString(SignalingMessage.IceCandidate.serializer(), msg))
    }

    private suspend fun sendLeave() {
        val msg = SignalingMessage.Leave(userId = userId)
        send(json.encodeToString(SignalingMessage.Leave.serializer(), msg))
    }

    private suspend fun send(message: String) {
        try {
            session?.send(Frame.Text(message))
        } catch (e: Exception) {
            logger("SignalingClient: Failed to send message: ${e.message}")
        }
    }

    suspend fun disconnect() {
        try {
            sendLeave()
        } catch (e: Exception) {
            // Ignore errors when sending leave
        }
        connectionJob?.cancel()
        session?.close()
        session = null
        if (closeHttpClientOnDisconnect) {
            httpClient.close()
        }
    }
}
