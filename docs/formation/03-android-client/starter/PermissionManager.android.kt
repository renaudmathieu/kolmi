package com.renaudmathieu.kolmi.permissions

import android.Manifest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * TODO: Implémenter le gestionnaire de permissions pour Android
 *
 * Utilise Accompanist Permissions pour gérer les permissions runtime
 * - CAMERA pour la caméra
 * - RECORD_AUDIO pour le microphone
 */
@OptIn(ExperimentalPermissionsApi::class)
actual class PermissionManager(
    private val cameraPermission: PermissionState,
    private val micPermission: PermissionState
) {
    // TODO 1: Créer les StateFlow pour les permissions
    private val _cameraGranted = MutableStateFlow(false)
    actual val cameraGranted: StateFlow<Boolean> = _cameraGranted.asStateFlow()

    private val _microphoneGranted = MutableStateFlow(false)
    actual val microphoneGranted: StateFlow<Boolean> = _microphoneGranted.asStateFlow()

    /**
     * TODO 2: Implémenter la propriété allGranted
     *
     * Retourne true si les deux permissions sont accordées
     */
    actual val allGranted: Boolean
        get() {
            // TODO: Vérifier les deux permissions
            // Hint: cameraPermission.status.isGranted && micPermission.status.isGranted
            return false
        }

    /**
     * TODO 3: Implémenter la demande de permissions
     *
     * Cette méthode déclenche la popup système pour demander les permissions
     */
    actual suspend fun requestPermissions() {
        // TODO: Demander les permissions
        // Hint:
        // cameraPermission.launchPermissionRequest()
        // micPermission.launchPermissionRequest()
    }

    /**
     * TODO 4: Mettre à jour les StateFlow quand les permissions changent
     *
     * Cette méthode doit être appelée pour synchroniser l'état
     */
    fun updateState() {
        // TODO: Mettre à jour les StateFlow
        // _cameraGranted.value = cameraPermission.status.isGranted
        // _microphoneGranted.value = micPermission.status.isGranted
    }
}

/**
 * TODO 5: Implémenter la factory Composable
 *
 * Cette fonction crée un PermissionManager qui survit aux recompositions
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
actual fun rememberPermissionManager(): PermissionManager {
    // TODO 5.1: Créer les PermissionState avec rememberPermissionState
    // val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    // val micPermission = rememberPermissionState(Manifest.permission.RECORD_AUDIO)

    // TODO 5.2: Créer et retourner le PermissionManager avec remember
    // return remember(cameraPermission, micPermission) {
    //     PermissionManager(cameraPermission, micPermission).apply {
    //         updateState()
    //     }
    // }

    throw NotImplementedError("TODO: Implement rememberPermissionManager")
}
