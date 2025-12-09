package com.renaudmathieu.kolmi.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.ktor.client.webrtc.WebRtcMedia
import kotlinx.browser.document
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLVideoElement
import org.w3c.dom.mediacapture.MediaStream
import org.w3c.dom.mediacapture.MediaStreamTrack

/**
 * VideoRenderer pour Kotlin/JS
 *
 * Crée un HTMLVideoElement dans le DOM pour afficher le flux vidéo WebRTC.
 * Utilise un conteneur fixe en haut de la page pour overlay les vidéos.
 */
@Composable
actual fun VideoRenderer(
    track: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    val elementId = remember { "video-${kotlin.random.Random.nextInt(100000)}" }

    DisposableEffect(track, mirror) {
        if (track == null) {
            onDispose { }
            return@DisposableEffect
        }

        // Create or get video container
        var container = document.getElementById("video-container") as? HTMLDivElement
        if (container == null) {
            container = (document.createElement("div") as HTMLDivElement).apply {
                id = "video-container"
                style.cssText = """
                    position: fixed;
                    top: 0;
                    left: 0;
                    width: 100%;
                    height: 100%;
                    pointer-events: none;
                    z-index: 1000;
                    display: flex;
                    flex-wrap: wrap;
                    justify-content: center;
                    align-items: flex-start;
                    padding: 10px;
                    gap: 10px;
                """.trimIndent()
            }
            document.body?.appendChild(container)
        }

        // Create video element
        val videoElement = (document.createElement("video") as HTMLVideoElement).apply {
            id = elementId
            autoplay = true
            playsInline = true
            muted = mirror // Mute local video to prevent echo

            style.cssText = """
                width: 320px;
                height: 240px;
                object-fit: cover;
                background: #000;
                border-radius: 8px;
                border: 3px solid ${if (mirror) "#4ECDC4" else "#FF6B35"};
                ${if (mirror) "transform: scaleX(-1);" else ""}
            """.trimIndent()
        }

        try {
            // Access native MediaStreamTrack from Ktor WebRTC track
            val nativeTrack: MediaStreamTrack = when (track) {
                is WebRtcMedia.Track -> {
                    // Workaround: access internal native track property
                    @Suppress("UnsafeCastFromDynamic")
                    track.asDynamic().nativeTrack_1 as MediaStreamTrack
                }
                else -> {
                    println("VideoRenderer: Unknown track type: ${track::class}")
                    onDispose { }
                    return@DisposableEffect
                }
            }

            // Create MediaStream and attach track
            val mediaStream = MediaStream()
            mediaStream.addTrack(nativeTrack)

            // Set stream as video source
            videoElement.srcObject = mediaStream

            // Add to container
            container?.appendChild(videoElement)

            println("VideoRenderer: Created video element $elementId, mirror=$mirror")

        } catch (e: Exception) {
            println("VideoRenderer: Error setting up video - ${e.message}")
            e.printStackTrace()
        }

        onDispose {
            println("VideoRenderer: Disposing video $elementId")
            document.getElementById(elementId)?.remove()

            // Clean up container if empty
            val cont = document.getElementById("video-container")
            if (cont?.childElementCount == 0) {
                cont.remove()
            }
        }
    }

    // Compose placeholder (actual video is in DOM overlay)
    Box(
        modifier = modifier.background(Color.Transparent)
    )
}
