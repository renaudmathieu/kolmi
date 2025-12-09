package com.renaudmathieu.kolmi.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign

/**
 * JVM Desktop implementation of VideoRenderer - placeholder.
 * WebRTC is not natively supported on Desktop JVM.
 * A full implementation would require a JVM WebRTC library.
 */
@Composable
actual fun VideoRenderer(
    videoTrack: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.DarkGray),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "WebRTC not supported\non Desktop",
            color = Color.White,
            textAlign = TextAlign.Center
        )
    }
}
