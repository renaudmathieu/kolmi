package com.renaudmathieu.kolmi.webrtc

/**
 * iOS implementation of WebRTCConfig.
 * - Simulator: "localhost" works (same machine as host)
 * - Device: Use host machine's LAN IP (e.g., 192.168.x.x)
 */
actual object WebRTCConfig {
    actual val serverHost: String = "localhost"
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302"
    )
}
