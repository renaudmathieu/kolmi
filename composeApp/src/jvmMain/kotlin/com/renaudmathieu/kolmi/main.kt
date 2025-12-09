package com.renaudmathieu.kolmi

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.renaudmathieu.kolmi.ui.screens.VideoCallScreen

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Kolmi",
    ) {
        VideoCallScreen()
    }
}