package com.renaudmathieu.kolmi

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.renaudmathieu.kolmi.ui.screens.VideoCallScreen
import kotlinx.browser.document
import org.w3c.dom.HTMLDivElement

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val body = document.body ?: return

    // Create a container for Compose with lower z-index
    val composeContainer = document.createElement("div") as HTMLDivElement
    composeContainer.id = "compose-root"
    composeContainer.style.cssText = """
        position: fixed;
        top: 0;
        left: 0;
        right: 0;
        bottom: 0;
        z-index: 1;
    """.trimIndent()
    body.appendChild(composeContainer)

    // ComposeViewport will render inside this container
    // Video elements will be appended to body with higher z-index
    ComposeViewport(composeContainer) {
        VideoCallScreen()
    }
}
