package com.renaudmathieu.kolmi.webrtc

/**
 * Configuration for WebRTC connections.
 * Centralized configuration to avoid hardcoded values across the codebase.
 * Platform-specific implementations provide the correct server host.
 */
expect object WebRTCConfig {
    /**
     * Signaling server host
     * - JS/WASM: "localhost"
     * - Android Emulator: "10.0.2.2" (maps to host machine)
     */
    val serverHost: String

    /**
     * Signaling server port
     */
    val serverPort: Int

    /**
     * ICE servers for NAT traversal
     */
    val iceServers: List<String>
}
