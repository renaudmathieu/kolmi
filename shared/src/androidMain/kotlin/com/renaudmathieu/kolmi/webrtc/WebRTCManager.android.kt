package com.renaudmathieu.kolmi.webrtc

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/**
 * Android actual implementation of WebRTCManager.
 * Wraps AndroidWebRTCManager and adapts VideoTrack to Any.
 */
actual class WebRTCManager(
    private val delegate: AndroidWebRTCManager
) {
    actual val state: StateFlow<CallState>
        get() = delegate.state

    actual val localVideoTrack: StateFlow<Any?>
        get() = delegate.localVideoTrack as StateFlow<Any?>

    @Suppress("UNCHECKED_CAST")
    actual val remoteVideoTracks: StateFlow<Map<String, Any>>
        get() = delegate.remoteVideoTracks as StateFlow<Map<String, Any>>

    actual val events: SharedFlow<CallEvent>
        get() = delegate.events

    actual suspend fun startCall() = delegate.startCall()
    actual fun toggleAudio(enable: Boolean) = delegate.toggleAudio(enable)
    actual fun toggleVideo(enable: Boolean) = delegate.toggleVideo(enable)
    actual suspend fun disconnect() = delegate.disconnect()
}

actual fun createWebRTCManager(
    roomId: String,
    userId: String,
    scope: CoroutineScope
): WebRTCManager {
    val signalingClient = createAndroidSignalingClient(
        serverHost = WebRTCConfig.serverHost,
        serverPort = WebRTCConfig.serverPort,
        roomId = roomId,
        userId = userId
    )
    return WebRTCManager(AndroidWebRTCManager(signalingClient, scope))
}
