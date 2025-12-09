package com.renaudmathieu.kolmi.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.renaudmathieu.kolmi.webrtc.attachTrackToVideoElement
import com.renaudmathieu.kolmi.webrtc.clearVideoElement
import io.ktor.client.webrtc.WebRtcMedia
import kotlinx.browser.document
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLVideoElement

/**
 * JS implementation of VideoRenderer using DOM HTMLVideoElement.
 * Creates a video element in the DOM and attaches the track to it.
 */
@Composable
actual fun VideoRenderer(
    videoTrack: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    val track = videoTrack as? WebRtcMedia.Track
    val videoId = remember { "video-${kotlin.random.Random.nextInt(10000, 99999)}" }

    // Create video element on first composition
    LaunchedEffect(Unit) {
        // Find or create video container
        var container = document.getElementById("video-container") as? HTMLDivElement
        if (container == null) {
            container = document.createElement("div") as HTMLDivElement
            container.id = "video-container"
            container.style.apply {
                position = "fixed"
                top = "0"
                left = "0"
                width = "100%"
                height = "100%"
                zIndex = "10"
                setProperty("pointer-events", "none")
            }
            document.body?.appendChild(container)
        }

        // Create video element
        val video = document.createElement("video") as HTMLVideoElement
        video.id = videoId
        video.autoplay = true
        video.playsInline = true
        video.muted = true // Muted to allow autoplay
        video.style.apply {
            position = "absolute"
            width = "100%"
            height = "100%"
            setProperty("object-fit", "cover")
            if (mirror) {
                transform = "scaleX(-1)"
            }
            setProperty("pointer-events", "auto")
        }
        container.appendChild(video)
    }

    // Attach track when it changes
    LaunchedEffect(track) {
        if (track != null) {
            attachTrackToVideoElement(videoId, track)
        } else {
            clearVideoElement(videoId)
        }
    }

    // Cleanup on dispose
    DisposableEffect(videoId) {
        onDispose {
            document.getElementById(videoId)?.remove()
        }
    }

    // Compose placeholder (the actual video is rendered in DOM)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.1f))
    )
}
