package com.renaudmathieu.kolmi.webrtc

/**
 * JS/WASM implementation of WebRTCConfig.
 * Uses localhost since the browser runs on the same machine as the server.
 */
actual object WebRTCConfig {
    actual val serverHost: String = "localhost"
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302"
    )
}
