package com.renaudmathieu.kolmi.ui.video

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.shepeliev.webrtckmp.VideoTrack
import com.shepeliev.webrtckmp.WebRtc
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer

private const val TAG = "VideoRenderer"

/**
 * Android implementation of VideoRenderer using SurfaceViewRenderer.
 * Expects videoTrack to be a VideoTrack from webrtc-kmp.
 */
@Composable
actual fun VideoRenderer(
    videoTrack: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    val track = videoTrack as? VideoTrack

    if (track == null) {
        Log.d(TAG, "VideoTrack is null or wrong type, not rendering")
        return
    }

    val currentTrack = remember(track) { track }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            Log.d(TAG, "Creating SurfaceViewRenderer")
            SurfaceViewRenderer(context).apply {
                try {
                    init(WebRtc.rootEglBase.eglBaseContext, null)
                    setScalingType(
                        RendererCommon.ScalingType.SCALE_ASPECT_BALANCED,
                        RendererCommon.ScalingType.SCALE_ASPECT_FIT
                    )
                    setEnableHardwareScaler(true)
                    setMirror(mirror)
                    Log.d(TAG, "SurfaceViewRenderer initialized, adding sink")
                    currentTrack.addSink(this)
                    Log.d(TAG, "Sink added successfully")
                } catch (e: Exception) {
                    Log.e(TAG, "Error initializing renderer: ${e.message}", e)
                }
            }
        },
        update = { renderer ->
            Log.d(TAG, "Update called")
            try {
                renderer.setMirror(mirror)
            } catch (e: Exception) {
                Log.e(TAG, "Error in update: ${e.message}", e)
            }
        }
    )

    DisposableEffect(currentTrack) {
        onDispose {
            Log.d(TAG, "Disposing VideoRenderer")
        }
    }
}
