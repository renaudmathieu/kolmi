package com.renaudmathieu.kolmi.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.browser.document
import org.w3c.dom.HTMLVideoElement
import org.w3c.dom.mediacapture.MediaStream

/**
 * TODO 3: Implémenter le rendu vidéo pour JavaScript
 *
 * Le rendu vidéo en Kotlin/JS nécessite de créer un HTMLVideoElement
 * directement dans le DOM, car Compose for Web ne supporte pas
 * nativement les flux vidéo WebRTC.
 *
 * @param track Le track vidéo (WebRtcMedia.Track de Ktor)
 * @param modifier Modifier Compose (utilisé pour le placeholder)
 * @param mirror Si true, applique un effet miroir (pour la vidéo locale)
 */
@Composable
actual fun VideoRenderer(
    track: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    // Génère un ID unique pour cet élément vidéo
    val elementId = remember { "video-${kotlin.random.Random.nextInt(100000)}" }

    // TODO 3.1: Utiliser DisposableEffect pour gérer le cycle de vie
    DisposableEffect(track, mirror) {
        if (track == null) {
            onDispose { }
            return@DisposableEffect
        }

        // TODO 3.2: Créer le conteneur pour les vidéos s'il n'existe pas
        // Le conteneur est positionné de manière fixe en haut de la page
        var container = document.getElementById("video-container")
        if (container == null) {
            // TODO: Créer le conteneur
            // container = document.createElement("div")
            // container.id = "video-container"
            // container.style.cssText = "position: fixed; top: 0; left: 0; ..."
            // document.body?.appendChild(container)
        }

        // TODO 3.3: Créer l'élément video
        val videoElement = document.createElement("video") as HTMLVideoElement

        // TODO 3.4: Configurer l'élément video
        // videoElement.id = elementId
        // videoElement.autoplay = true
        // videoElement.playsInline = true (important pour iOS)
        // videoElement.muted = true (pour éviter l'écho sur la vidéo locale)

        // TODO 3.5: Appliquer le style de base
        // videoElement.style.cssText = "width: 200px; height: 150px; ..."

        // TODO 3.6: Appliquer l'effet miroir si nécessaire
        // if (mirror) {
        //     videoElement.style.transform = "scaleX(-1)"
        // }

        // TODO 3.7: Accéder au track natif
        // Note: Ktor WebRTC encapsule le MediaStreamTrack natif
        // Il faut accéder à la propriété interne
        try {
            // Workaround pour accéder au track natif de Ktor
            // @Suppress("UnsafeCastFromDynamic")
            // val nativeTrack: dynamic = track.asDynamic().nativeTrack_1

            // TODO 3.8: Créer un MediaStream et ajouter le track
            // val mediaStream = MediaStream()
            // mediaStream.addTrack(nativeTrack)

            // TODO 3.9: Assigner le stream à l'élément video
            // videoElement.srcObject = mediaStream

            // TODO 3.10: Ajouter l'élément au conteneur
            // container?.appendChild(videoElement)

            println("VideoRenderer: Video element created for $elementId")

        } catch (e: Exception) {
            println("VideoRenderer: Error setting up video - ${e.message}")
        }

        // TODO 3.11: Cleanup lors de la destruction
        onDispose {
            println("VideoRenderer: Disposing video $elementId")
            // TODO: Retirer l'élément du DOM
            // document.getElementById(elementId)?.remove()
        }
    }

    // Placeholder Compose (le vrai rendu est dans le DOM)
    Box(
        modifier = modifier.background(Color.Black)
    )
}

/**
 * Alternative: Version simplifiée sans conteneur externe
 *
 * Cette version crée les éléments vidéo directement dans le body
 */
@Composable
fun VideoRendererSimple(
    track: Any?,
    modifier: Modifier = Modifier,
    mirror: Boolean = false
) {
    val elementId = remember { "video-simple-${kotlin.random.Random.nextInt(100000)}" }

    DisposableEffect(track) {
        if (track == null) {
            onDispose { }
            return@DisposableEffect
        }

        val video = document.createElement("video") as HTMLVideoElement
        video.id = elementId
        video.autoplay = true
        video.playsInline = true

        // Style minimal
        video.style.apply {
            width = "100%"
            height = "auto"
            if (mirror) transform = "scaleX(-1)"
        }

        // TODO: Attacher le track et ajouter au DOM

        onDispose {
            document.getElementById(elementId)?.remove()
        }
    }

    Box(modifier = modifier.background(Color.DarkGray))
}
