package com.renaudmathieu.kolmi.ui.video

import WebRTC.RTCMTLVideoView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.shepeliev.webrtckmp.VideoTrack
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSLog
import platform.UIKit.UIViewContentMode

/**
 * iOS implementation of VideoRenderer using RTCMTLVideoView.
 * Expects videoTrack to be a VideoTrack from webrtc-kmp.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun VideoRenderer(
    videoTrack: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    val track = videoTrack as? VideoTrack
    val currentTrack = remember(track) { track }

    if (currentTrack != null) {
        UIKitView(
            factory = {
                NSLog("VideoRenderer: Creating RTCMTLVideoView")
                RTCMTLVideoView().apply {
                    videoContentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
                    currentTrack.addRenderer(this)
                    NSLog("VideoRenderer: Track added to renderer")
                }
            },
            modifier = modifier,
            onRelease = { view ->
                NSLog("VideoRenderer: Releasing view")
                currentTrack.removeRenderer(view)
            }
        )
    }

    DisposableEffect(currentTrack) {
        onDispose {
            NSLog("VideoRenderer: Disposing")
        }
    }
}
