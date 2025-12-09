package com.renaudmathieu.kolmi.permissions

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.StateFlow

/**
 * Platform-specific permission manager for camera and microphone access.
 *
 * Implementations:
 * - Android: Uses Accompanist permissions library
 * - iOS: Uses AVFoundation authorization API
 * - JS/WASM: No-op (browser handles permissions automatically)
 * - Desktop: No-op (typically no permissions needed)
 */
expect class PermissionManager {
    val cameraGranted: StateFlow<Boolean>
    val microphoneGranted: StateFlow<Boolean>
    val allGranted: Boolean

    suspend fun requestPermissions()
}

/**
 * Remember and create a platform-specific PermissionManager
 */
@Composable
expect fun rememberPermissionManager(): PermissionManager
