package com.renaudmathieu.kolmi.ui.video

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitView
import cocoapods.WebRTC.RTCMTLVideoView
import com.shepeliev.webrtckmp.VideoTrack
import platform.UIKit.UIViewContentModeScaleAspectFit

/**
 * iOS implementation of VideoRenderer using RTCMTLVideoView (Metal).
 */
@Composable
actual fun VideoRenderer(
    videoTrack: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    val track = videoTrack as? VideoTrack

    if (track == null) {
        return
    }

    UIKitView(
        factory = {
            RTCMTLVideoView().apply {
                contentMode = UIViewContentModeScaleAspectFit
            }
        },
        update = { view ->
            track.addRenderer(view)
        },
        onRelease = { view ->
            track.removeRenderer(view)
        },
        modifier = modifier
    )
}
