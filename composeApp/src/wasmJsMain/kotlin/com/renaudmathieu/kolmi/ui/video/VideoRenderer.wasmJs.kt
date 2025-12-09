@file:Suppress("OPT_IN_USAGE")

package com.renaudmathieu.kolmi.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.browser.document
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLVideoElement

/**
 * WASM JS implementation of VideoRenderer using DOM HTMLVideoElement.
 *
 * LIMITATION: Kotlin/WASM cannot access internal properties of Kotlin objects from JS.
 * The Ktor WebRtcMedia.Track wraps a native MediaStreamTrack, but there's no public API
 * to extract it, and WASM objects are opaque to JavaScript.
 *
 * WORKAROUND: For local video preview, we use getUserMedia directly.
 * For remote tracks, we'd need Ktor to expose the native track or use a different approach.
 */
@Composable
actual fun VideoRenderer(
    videoTrack: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    val videoId = remember { "video-${kotlin.random.Random.nextInt(10000, 99999)}" }
    val isLocalVideo = mirror // Local video is typically mirrored

    // Create video element on first composition
    LaunchedEffect(Unit) {
        // Find or create video container
        var container = document.getElementById("video-container") as? HTMLDivElement
        if (container == null) {
            container = document.createElement("div") as HTMLDivElement
            container.id = "video-container"
            container.style.cssText = """
                position: fixed;
                top: 0;
                left: 0;
                width: 100%;
                height: 100%;
                z-index: 10;
                pointer-events: none;
            """.trimIndent()
            document.body?.appendChild(container)
        }

        // Create video element
        val video = document.createElement("video") as HTMLVideoElement
        video.id = videoId
        video.autoplay = true
        video.playsInline = true
        video.muted = true // Muted to allow autoplay
        video.style.cssText = buildString {
            append("position: absolute;")
            append("width: 100%;")
            append("height: 100%;")
            append("object-fit: cover;")
            append("pointer-events: auto;")
            if (mirror) {
                append("transform: scaleX(-1);")
            }
        }
        container.appendChild(video)

        // For local video, use getUserMedia directly since we can't extract track from Ktor
        if (isLocalVideo && videoTrack != null) {
            startLocalVideoPreview(videoId)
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

/**
 * Start local video preview using getUserMedia directly.
 * This bypasses the Ktor WebRTC track since we can't extract the native track in WASM.
 */
@Suppress("UNUSED_PARAMETER")
private fun startLocalVideoPreview(videoId: String): Unit = js("""
    (function() {
        var video = document.getElementById(videoId);
        if (!video) {
            console.error('Video element not found:', videoId);
            return;
        }

        // Request camera access
        navigator.mediaDevices.getUserMedia({ video: true, audio: false })
            .then(function(stream) {
                video.srcObject = stream;
                video.onloadedmetadata = function() {
                    video.play().catch(function(e) {
                        console.warn('Video play failed:', e);
                    });
                };
                console.log('Local video preview started for:', videoId);
            })
            .catch(function(err) {
                console.error('Failed to get user media:', err);
            });
    })()
""")
