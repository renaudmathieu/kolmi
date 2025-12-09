package com.renaudmathieu.kolmi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.renaudmathieu.kolmi.ui.components.NeoBadge
import com.renaudmathieu.kolmi.ui.components.NeoButton
import com.renaudmathieu.kolmi.ui.components.NeoToggleButton
import com.renaudmathieu.kolmi.ui.theme.Neo
import com.renaudmathieu.kolmi.ui.theme.neoBrutalBox
import com.renaudmathieu.kolmi.ui.video.VideoRenderer
import com.renaudmathieu.kolmi.webrtc.CallState

@Composable
fun CallScreen(
    callState: CallState,
    localVideoTrack: Any?,
    remoteVideoTracks: Map<String, Any>,
    onToggleAudio: (Boolean) -> Unit,
    onToggleVideo: (Boolean) -> Unit,
    onHangup: () -> Unit
) {
    var audioEnabled by remember { mutableStateOf(true) }
    var videoEnabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Neo.Spacing.md)
    ) {
        // Header with state badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VIDEO CALL",
                style = Neo.Heading
            )

            NeoBadge(
                text = when (callState) {
                    is CallState.Connecting -> "CONNECTING..."
                    is CallState.Connected -> "CONNECTED"
                    is CallState.Error -> "ERROR"
                    else -> "..."
                },
                bgColor = when (callState) {
                    is CallState.Connected -> Neo.Secondary
                    is CallState.Error -> Neo.Error
                    else -> Neo.Accent
                },
                textColor = when (callState) {
                    is CallState.Error -> Neo.White
                    else -> Neo.Black
                }
            )
        }

        Spacer(modifier = Modifier.height(Neo.Spacing.md))

        // Video area
        Column(modifier = Modifier.weight(1f)) {
            // Local video
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .neoBrutalBox()
            ) {
                if (localVideoTrack != null) {
                    VideoRenderer(
                        videoTrack = localVideoTrack,
                        modifier = Modifier.fillMaxSize(),
                        mirror = true
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Neo.Primary)
                    }
                }

                // Local label
                NeoBadge(
                    text = "MOI",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Neo.Spacing.xs),
                    bgColor = Neo.Accent
                )
            }

            Spacer(modifier = Modifier.height(Neo.Spacing.xs))

            // Remote videos
            if (remoteVideoTracks.isNotEmpty()) {
                remoteVideoTracks.entries.forEach { (userId, track) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .neoBrutalBox()
                    ) {
                        VideoRenderer(
                            videoTrack = track,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Participant label
                        NeoBadge(
                            text = "PARTICIPANT",
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(Neo.Spacing.xs),
                            bgColor = Neo.Secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(Neo.Spacing.xs))
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .neoBrutalBox(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Waiting for participants...",
                        style = Neo.Body,
                        color = Color.Gray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Neo.Spacing.md))

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            NeoToggleButton(
                textOn = "MUTE",
                textOff = "UNMUTE",
                isOn = audioEnabled,
                onToggle = { newState ->
                    audioEnabled = newState
                    onToggleAudio(newState)
                }
            )

            NeoToggleButton(
                textOn = "CAM OFF",
                textOff = "CAM ON",
                isOn = videoEnabled,
                onToggle = { newState ->
                    videoEnabled = newState
                    onToggleVideo(newState)
                }
            )

            NeoButton(
                text = "HANGUP",
                onClick = onHangup,
                bgColor = Neo.Error
            )
        }
    }
}
