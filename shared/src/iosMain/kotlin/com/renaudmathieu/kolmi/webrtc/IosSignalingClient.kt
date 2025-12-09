package com.renaudmathieu.kolmi.webrtc

import io.ktor.client.*
import io.ktor.client.engine.darwin.*
import io.ktor.client.plugins.websocket.*
import platform.Foundation.NSLog

/**
 * iOS-specific factory for SignalingClient.
 * Uses Darwin engine and NSLog for logging.
 */
fun createIosSignalingClient(
    serverHost: String,
    serverPort: Int,
    roomId: String,
    userId: String
): SignalingClient {
    val httpClient = HttpClient(Darwin) {
        install(WebSockets)
    }

    return SignalingClient(
        httpClient = httpClient,
        serverHost = serverHost,
        serverPort = serverPort,
        roomId = roomId,
        userId = userId,
        logger = { message -> NSLog(message) },
        closeHttpClientOnDisconnect = true
    )
}
