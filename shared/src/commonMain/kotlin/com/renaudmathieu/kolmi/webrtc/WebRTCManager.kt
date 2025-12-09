package com.renaudmathieu.kolmi.webrtc

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Platform-specific WebRTC manager for handling peer connections.
 *
 * The video track types are platform-specific:
 * - Android/iOS: VideoStreamTrack from webrtc-kmp
 * - JS/WASM: WebRtcMedia.Track from Ktor WebRTC
 * - Desktop: Not supported
 *
 * Implementations:
 * - Android: Uses webrtc-kmp with OkHttp signaling
 * - iOS: Uses webrtc-kmp with Darwin signaling
 * - JS/WASM: Uses Ktor WebRTC client
 * - Desktop: Placeholder (not supported)
 */
expect class WebRTCManager {
    val state: StateFlow<CallState>
    val localVideoTrack: StateFlow<Any?>
    val remoteVideoTracks: StateFlow<Map<String, Any>>
    val events: SharedFlow<CallEvent>

    suspend fun startCall()
    fun toggleAudio(enable: Boolean)
    fun toggleVideo(enable: Boolean)
    suspend fun disconnect()
}

/**
 * Factory function to create a platform-specific WebRTCManager
 */
expect fun createWebRTCManager(
    roomId: String,
    userId: String,
    scope: CoroutineScope
): WebRTCManager
