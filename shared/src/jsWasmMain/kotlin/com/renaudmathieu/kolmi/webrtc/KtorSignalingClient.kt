package com.renaudmathieu.kolmi.webrtc

import io.ktor.client.*

/**
 * JS/WASM-specific factory for SignalingClient.
 * Takes an existing HttpClient (browser provides WebSocket natively).
 */
fun createJsSignalingClient(
    httpClient: HttpClient,
    serverHost: String,
    serverPort: Int,
    roomId: String,
    userId: String
): SignalingClient {
    return SignalingClient(
        httpClient = httpClient,
        serverHost = serverHost,
        serverPort = serverPort,
        roomId = roomId,
        userId = userId,
        logger = { message -> println(message) },
        closeHttpClientOnDisconnect = false  // HttpClient is passed in, don't close it
    )
}

// Backward compatibility alias
@Deprecated("Use createJsSignalingClient instead", ReplaceWith("createJsSignalingClient(httpClient, serverHost, serverPort, roomId, userId)"))
typealias KtorSignalingClient = SignalingClient
