package com.renaudmathieu.kolmi.webrtc

/**
 * Android implementation of WebRTCConfig.
 * Uses 10.0.2.2 to reach the host machine from the Android emulator.
 */
actual object WebRTCConfig {
    actual val serverHost: String = "10.0.2.2"
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302"
    )
}
