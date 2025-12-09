package com.renaudmathieu.kolmi.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * JVM Desktop implementation of PermissionManager.
 * Desktop typically doesn't require explicit permissions,
 * so permissions are considered always granted.
 */
actual class PermissionManager {
    private val _cameraGranted = MutableStateFlow(true)
    actual val cameraGranted: StateFlow<Boolean> = _cameraGranted

    private val _microphoneGranted = MutableStateFlow(true)
    actual val microphoneGranted: StateFlow<Boolean> = _microphoneGranted

    actual val allGranted: Boolean = true

    actual suspend fun requestPermissions() {
        // Desktop doesn't typically require permission requests
    }
}

@Composable
actual fun rememberPermissionManager(): PermissionManager {
    return remember { PermissionManager() }
}
