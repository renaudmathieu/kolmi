package com.renaudmathieu.kolmi.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeAudio
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType

/**
 * iOS implementation of PermissionManager using AVFoundation.
 */
actual class PermissionManager {
    private val _cameraGranted = MutableStateFlow(false)
    actual val cameraGranted: StateFlow<Boolean> = _cameraGranted

    private val _microphoneGranted = MutableStateFlow(false)
    actual val microphoneGranted: StateFlow<Boolean> = _microphoneGranted

    actual val allGranted: Boolean
        get() = _cameraGranted.value && _microphoneGranted.value

    fun checkCurrentStatus() {
        _cameraGranted.value = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusAuthorized
        _microphoneGranted.value = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeAudio) == AVAuthorizationStatusAuthorized
    }

    actual suspend fun requestPermissions() {
        // Request camera permission
        if (!_cameraGranted.value) {
            AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                _cameraGranted.value = granted
            }
        }
        // Request microphone permission
        if (!_microphoneGranted.value) {
            AVCaptureDevice.requestAccessForMediaType(AVMediaTypeAudio) { granted ->
                _microphoneGranted.value = granted
            }
        }
    }
}

@Composable
actual fun rememberPermissionManager(): PermissionManager {
    val manager = remember { PermissionManager() }

    LaunchedEffect(Unit) {
        manager.checkCurrentStatus()
    }

    return manager
}
