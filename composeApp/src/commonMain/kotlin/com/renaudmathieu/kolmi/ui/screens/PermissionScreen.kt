package com.renaudmathieu.kolmi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.renaudmathieu.kolmi.ui.components.NeoBadge
import com.renaudmathieu.kolmi.ui.components.NeoButton
import com.renaudmathieu.kolmi.ui.theme.Neo
import com.renaudmathieu.kolmi.ui.theme.neoBrutalBox

@Composable
fun PermissionScreen(
    cameraGranted: Boolean,
    microphoneGranted: Boolean,
    onRequestPermissions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Neo.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "PERMISSIONS REQUIRED",
            modifier = Modifier
                .neoBrutalBox(Neo.Accent)
                .padding(Neo.Spacing.md),
            style = Neo.Heading,
            color = Neo.Black
        )

        Spacer(modifier = Modifier.height(Neo.Spacing.lg))

        Text(
            text = "Camera and microphone access is needed for video calls",
            style = Neo.LabelLarge.copy(textAlign = TextAlign.Center),
            modifier = Modifier.padding(horizontal = Neo.Spacing.md)
        )

        Spacer(modifier = Modifier.height(Neo.Spacing.lg))

        // Permission status indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            PermissionIndicator(
                label = "Camera",
                granted = cameraGranted
            )
            PermissionIndicator(
                label = "Microphone",
                granted = microphoneGranted
            )
        }

        Spacer(modifier = Modifier.height(Neo.Spacing.lg))

        NeoButton(
            text = "GRANT PERMISSIONS",
            onClick = onRequestPermissions,
            bgColor = Neo.Primary
        )
    }
}

@Composable
private fun PermissionIndicator(
    label: String,
    granted: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NeoBadge(
            text = if (granted) "OK" else "X",
            bgColor = if (granted) Neo.Secondary else Neo.Error,
            textColor = if (granted) Neo.Black else Neo.White
        )
        Spacer(modifier = Modifier.height(Neo.Spacing.xs))
        Text(
            text = label,
            style = Neo.LabelMedium
        )
    }
}
