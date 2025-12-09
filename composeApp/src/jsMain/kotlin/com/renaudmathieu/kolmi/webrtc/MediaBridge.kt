package com.renaudmathieu.kolmi.webrtc

import io.ktor.client.*
import io.ktor.client.engine.js.*
import io.ktor.client.plugins.websocket.*
import io.ktor.client.webrtc.*
import kotlinx.browser.document
import org.w3c.dom.HTMLVideoElement

/**
 * Create the Ktor HTTP client configured for WebSocket
 */
fun createHttpClient(): HttpClient {
    return HttpClient(Js) {
        install(WebSockets)
    }
}

/**
 * Extract the native MediaStreamTrack from a Ktor WebRtcMedia.Track.
 *
 * WORKAROUND: Kotlin mangles internal properties with `_1` suffix when compiling to JS.
 * The JsMediaTrack class has an internal `nativeTrack` property that becomes `nativeTrack_1`.
 * This is fragile and may break if Ktor changes its internal implementation.
 *
 * TODO: Replace with official API when Ktor provides a public way to access native tracks.
 * See: https://github.com/ktorio/ktor/issues/XXXX (file an issue if needed)
 */
private fun WebRtcMedia.Track.extractNativeTrack(): dynamic? {
    return this.asDynamic().nativeTrack_1
}

/**
 * Attach a WebRTC track to an HTML video element.
 * Works for both local and remote tracks.
 */
fun attachTrackToVideoElement(videoId: String, track: WebRtcMedia.Track) {
    val video = document.getElementById(videoId) as? HTMLVideoElement
    if (video == null) {
        console.error("Video element not found: $videoId")
        return
    }

    val nativeTrack = track.extractNativeTrack()
    if (nativeTrack == null) {
        console.error("Native track is null for video element: $videoId")
        return
    }

    val mediaStream = js("new MediaStream([nativeTrack])")
    video.asDynamic().srcObject = mediaStream
    video.onloadedmetadata = { video.play() }
    console.log("Attached track to video element: $videoId")
}

/**
 * Clear a video element's source
 */
fun clearVideoElement(videoId: String) {
    val video = document.getElementById(videoId) as? HTMLVideoElement
    video?.asDynamic()?.srcObject = null
}

// Console logging helper
external val console: Console

external interface Console {
    fun log(message: Any?)
    fun error(message: Any?)
    fun warn(message: Any?)
}
