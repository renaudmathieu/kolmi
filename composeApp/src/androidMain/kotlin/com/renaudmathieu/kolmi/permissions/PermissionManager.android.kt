package com.renaudmathieu.kolmi.permissions

import android.Manifest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalPermissionsApi::class)
actual class PermissionManager(
    private val permissionsState: com.google.accompanist.permissions.MultiplePermissionsState
) {
    private val _cameraGranted = MutableStateFlow(isCameraGranted())
    actual val cameraGranted: StateFlow<Boolean> = _cameraGranted

    private val _microphoneGranted = MutableStateFlow(isMicrophoneGranted())
    actual val microphoneGranted: StateFlow<Boolean> = _microphoneGranted

    actual val allGranted: Boolean
        get() = permissionsState.allPermissionsGranted

    actual suspend fun requestPermissions() {
        permissionsState.launchMultiplePermissionRequest()
    }

    fun updatePermissionStates() {
        _cameraGranted.value = isCameraGranted()
        _microphoneGranted.value = isMicrophoneGranted()
    }

    private fun isCameraGranted(): Boolean =
        permissionsState.permissions.find {
            it.permission == Manifest.permission.CAMERA
        }?.status?.isGranted == true

    private fun isMicrophoneGranted(): Boolean =
        permissionsState.permissions.find {
            it.permission == Manifest.permission.RECORD_AUDIO
        }?.status?.isGranted == true
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
actual fun rememberPermissionManager(): PermissionManager {
    val permissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
    )
    val manager = remember(permissionsState) { PermissionManager(permissionsState) }

    // Update StateFlows when permission state changes
    manager.updatePermissionStates()

    return manager
}
