package com.renaudmathieu.kolmi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.renaudmathieu.kolmi.permissions.PermissionManager
import com.renaudmathieu.kolmi.permissions.rememberPermissionManager
import com.renaudmathieu.kolmi.ui.theme.Neo
import com.renaudmathieu.kolmi.webrtc.*
import kotlinx.coroutines.launch

/**
 * Main video call screen - orchestrates permission request, join, and call screens.
 * Uses platform-specific expect/actual implementations for permissions, video rendering,
 * and WebRTC management.
 */
@Composable
fun VideoCallScreen() {
    val permissionManager = rememberPermissionManager()
    val cameraGranted by permissionManager.cameraGranted.collectAsState()
    val microphoneGranted by permissionManager.microphoneGranted.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Neo.BgColor)
    ) {
        when {
            !permissionManager.allGranted -> {
                PermissionScreen(
                    cameraGranted = cameraGranted,
                    microphoneGranted = microphoneGranted,
                    onRequestPermissions = {
                        kotlinx.coroutines.MainScope().launch {
                            permissionManager.requestPermissions()
                        }
                    }
                )
            }
            else -> {
                CallContent()
            }
        }
    }
}

@Composable
private fun CallContent() {
    val scope = rememberCoroutineScope()
    var roomId by remember { mutableStateOf("") }
    var isInCall by remember { mutableStateOf(false) }
    var webRTCManager by remember { mutableStateOf<WebRTCManager?>(null) }

    val callState by webRTCManager?.state?.collectAsState() ?: remember { mutableStateOf(CallState.Idle) }
    val localVideoTrack by webRTCManager?.localVideoTrack?.collectAsState() ?: remember { mutableStateOf(null) }
    val remoteVideoTracks by webRTCManager?.remoteVideoTracks?.collectAsState() ?: remember { mutableStateOf(emptyMap()) }

    if (!isInCall) {
        JoinScreen(
            roomId = roomId,
            onRoomIdChange = { roomId = it },
            onJoin = {
                if (roomId.isNotBlank()) {
                    val userId = generateUserId()
                    webRTCManager = createWebRTCManager(
                        roomId = roomId,
                        userId = userId,
                        scope = scope
                    )
                    scope.launch {
                        webRTCManager?.startCall()
                    }
                    isInCall = true
                }
            }
        )
    } else {
        CallScreen(
            callState = callState,
            localVideoTrack = localVideoTrack,
            remoteVideoTracks = remoteVideoTracks,
            onToggleAudio = { enabled -> webRTCManager?.toggleAudio(enabled) },
            onToggleVideo = { enabled -> webRTCManager?.toggleVideo(enabled) },
            onHangup = {
                scope.launch {
                    webRTCManager?.disconnect()
                    webRTCManager = null
                    isInCall = false
                }
            }
        )
    }
}

/**
 * Platform-specific user ID generation
 */
expect fun generateUserId(): String
