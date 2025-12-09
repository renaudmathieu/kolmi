package com.renaudmathieu.kolmi.ui.video

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.aspect.webrtc.kmp.VideoTrack
import com.aspect.webrtc.kmp.WebRtc
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer

/**
 * TODO: Implémenter le rendu vidéo pour Android
 *
 * Utilise SurfaceViewRenderer de WebRTC avec AndroidView de Compose
 *
 * @param track Le VideoTrack à afficher (ou null)
 * @param modifier Modifier Compose
 * @param mirror Appliquer un effet miroir (pour la caméra frontale)
 */
@Composable
actual fun VideoRenderer(
    track: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    val videoTrack = track as? VideoTrack

    // TODO 1: Utiliser AndroidView pour intégrer SurfaceViewRenderer

    AndroidView(
        factory = { context ->
            // TODO 2: Créer le SurfaceViewRenderer
            SurfaceViewRenderer(context).apply {
                // TODO 3: Initialiser avec le contexte EGL
                // Hint: init(WebRtc.rootEglBase.eglBaseContext, null)

                // TODO 4: Configurer le scaling
                // Hint: setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)

                // TODO 5: Configurer le mirroring
                // Hint: setMirror(mirror)

                // TODO 6: Activer l'accélération matérielle
                // Hint: setEnableHardwareScaler(true)

                Log.d("VideoRenderer", "SurfaceViewRenderer created, mirror=$mirror")
            }
        },
        update = { view ->
            // TODO 7: Attacher le track vidéo au renderer
            // Cette méthode est appelée quand le track change
            // Hint: videoTrack?.addSink(view)

            Log.d("VideoRenderer", "Updating renderer with track: ${videoTrack != null}")
        },
        onRelease = { view ->
            // TODO 8: Nettoyer lors de la destruction
            // Hint:
            // - videoTrack?.removeSink(view)
            // - view.release()

            Log.d("VideoRenderer", "Releasing SurfaceViewRenderer")
        },
        modifier = modifier
    )

    // TODO 9: Optionnel - Utiliser DisposableEffect pour une gestion plus fine
    // du cycle de vie si nécessaire
}

/**
 * Version alternative avec gestion explicite du cycle de vie
 */
@Composable
fun VideoRendererWithLifecycle(
    track: Any?,
    modifier: Modifier = Modifier,
    mirror: Boolean = false
) {
    val videoTrack = track as? VideoTrack

    // DisposableEffect pour réagir aux changements de track
    DisposableEffect(videoTrack) {
        Log.d("VideoRenderer", "Track changed: ${videoTrack != null}")

        onDispose {
            Log.d("VideoRenderer", "Track disposed")
        }
    }

    AndroidView(
        factory = { context ->
            SurfaceViewRenderer(context).apply {
                try {
                    init(WebRtc.rootEglBase.eglBaseContext, null)
                    setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_BALANCED)
                    setMirror(mirror)
                    setEnableHardwareScaler(true)
                } catch (e: Exception) {
                    Log.e("VideoRenderer", "Failed to initialize renderer", e)
                }
            }
        },
        update = { view ->
            try {
                videoTrack?.addSink(view)
            } catch (e: Exception) {
                Log.e("VideoRenderer", "Failed to add sink", e)
            }
        },
        onRelease = { view ->
            try {
                videoTrack?.removeSink(view)
                view.release()
            } catch (e: Exception) {
                Log.e("VideoRenderer", "Error during release", e)
            }
        },
        modifier = modifier
    )
}
