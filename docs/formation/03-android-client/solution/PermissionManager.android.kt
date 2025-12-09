package com.renaudmathieu.kolmi.permissions

import android.Manifest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android implementation of PermissionManager using Accompanist Permissions
 */
@OptIn(ExperimentalPermissionsApi::class)
actual class PermissionManager(
    private val cameraPermission: PermissionState,
    private val micPermission: PermissionState
) {
    private val _cameraGranted = MutableStateFlow(cameraPermission.status.isGranted)
    actual val cameraGranted: StateFlow<Boolean> = _cameraGranted.asStateFlow()

    private val _microphoneGranted = MutableStateFlow(micPermission.status.isGranted)
    actual val microphoneGranted: StateFlow<Boolean> = _microphoneGranted.asStateFlow()

    actual val allGranted: Boolean
        get() = cameraPermission.status.isGranted && micPermission.status.isGranted

    actual suspend fun requestPermissions() {
        if (!cameraPermission.status.isGranted) {
            cameraPermission.launchPermissionRequest()
        }
        if (!micPermission.status.isGranted) {
            micPermission.launchPermissionRequest()
        }
    }

    fun updateState() {
        _cameraGranted.value = cameraPermission.status.isGranted
        _microphoneGranted.value = micPermission.status.isGranted
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
actual fun rememberPermissionManager(): PermissionManager {
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val micPermission = rememberPermissionState(Manifest.permission.RECORD_AUDIO)

    val manager = remember(cameraPermission, micPermission) {
        PermissionManager(cameraPermission, micPermission)
    }

    // Update state when permissions change
    LaunchedEffect(cameraPermission.status, micPermission.status) {
        manager.updateState()
    }

    return manager
}
