package com.renaudmathieu.kolmi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.renaudmathieu.kolmi.ui.screens.VideoCallScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            VideoCallScreen()
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    VideoCallScreen()
}