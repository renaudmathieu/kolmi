package com.renaudmathieu.kolmi.webrtc

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * JVM Desktop implementation of WebRTCManager - placeholder.
 * WebRTC is not natively supported on Desktop JVM.
 */
actual class WebRTCManager {
    private val _state = MutableStateFlow<CallState>(CallState.Error("WebRTC not supported on Desktop"))
    actual val state: StateFlow<CallState> = _state

    private val _localVideoTrack = MutableStateFlow<Any?>(null)
    actual val localVideoTrack: StateFlow<Any?> = _localVideoTrack

    private val _remoteVideoTracks = MutableStateFlow<Map<String, Any>>(emptyMap())
    actual val remoteVideoTracks: StateFlow<Map<String, Any>> = _remoteVideoTracks

    private val _events = MutableSharedFlow<CallEvent>()
    actual val events: SharedFlow<CallEvent> = _events

    actual suspend fun startCall() {
        _state.value = CallState.Error("WebRTC not supported on Desktop")
    }

    actual fun toggleAudio(enable: Boolean) {
        // No-op: WebRTC not supported
    }

    actual fun toggleVideo(enable: Boolean) {
        // No-op: WebRTC not supported
    }

    actual suspend fun disconnect() {
        _state.value = CallState.Idle
    }
}

actual fun createWebRTCManager(
    roomId: String,
    userId: String,
    scope: CoroutineScope
): WebRTCManager = WebRTCManager()
