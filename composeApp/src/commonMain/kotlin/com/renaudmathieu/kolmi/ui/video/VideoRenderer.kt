package com.renaudmathieu.kolmi.ui.video

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Platform-specific video renderer for WebRTC video tracks.
 *
 * The videoTrack parameter is platform-specific:
 * - Android/iOS: VideoStreamTrack from webrtc-kmp
 * - JS/WASM: WebRtcMedia.Track from Ktor WebRTC
 * - Desktop: Not supported (track is ignored)
 *
 * Implementations:
 * - Android: SurfaceViewRenderer via AndroidView
 * - iOS: RTCMTLVideoView via UIKitView
 * - JS/WASM: HTMLVideoElement via DOM
 * - Desktop: Placeholder (WebRTC not supported)
 */
@Composable
expect fun VideoRenderer(
    videoTrack: Any?,
    modifier: Modifier = Modifier,
    mirror: Boolean = false
)
