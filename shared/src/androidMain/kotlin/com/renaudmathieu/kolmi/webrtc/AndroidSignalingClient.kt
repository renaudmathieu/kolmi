package com.renaudmathieu.kolmi.webrtc

import android.util.Log
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.websocket.*

/**
 * Android-specific factory for SignalingClient.
 * Uses OkHttp engine and Android Log for logging.
 */
fun createAndroidSignalingClient(
    serverHost: String,
    serverPort: Int,
    roomId: String,
    userId: String
): SignalingClient {
    val httpClient = HttpClient(OkHttp) {
        install(WebSockets)
    }

    return SignalingClient(
        httpClient = httpClient,
        serverHost = serverHost,
        serverPort = serverPort,
        roomId = roomId,
        userId = userId,
        logger = { message -> Log.d("SignalingClient", message) },
        closeHttpClientOnDisconnect = true
    )
}
