package com.renaudmathieu.kolmi.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * JS/WASM implementation of PermissionManager.
 * Browser handles permissions automatically via getUserMedia prompt,
 * so we consider permissions always granted.
 */
actual class PermissionManager {
    private val _cameraGranted = MutableStateFlow(true)
    actual val cameraGranted: StateFlow<Boolean> = _cameraGranted

    private val _microphoneGranted = MutableStateFlow(true)
    actual val microphoneGranted: StateFlow<Boolean> = _microphoneGranted

    actual val allGranted: Boolean = true

    actual suspend fun requestPermissions() {
        // Browser handles this via getUserMedia prompt, nothing to do here
    }
}

@Composable
actual fun rememberPermissionManager(): PermissionManager {
    return remember { PermissionManager() }
}
