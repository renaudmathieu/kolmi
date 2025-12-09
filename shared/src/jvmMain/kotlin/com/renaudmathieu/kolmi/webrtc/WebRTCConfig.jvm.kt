package com.renaudmathieu.kolmi.webrtc

/**
 * JVM Desktop implementation of WebRTCConfig.
 * Note: WebRTC is not supported on Desktop, but config is still needed for compilation.
 */
actual object WebRTCConfig {
    actual val serverHost: String = "localhost"
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302"
    )
}
