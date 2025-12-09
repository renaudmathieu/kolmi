package com.renaudmathieu.kolmi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.renaudmathieu.kolmi.ui.components.NeoButton
import com.renaudmathieu.kolmi.ui.components.NeoTextField
import com.renaudmathieu.kolmi.ui.theme.Neo
import com.renaudmathieu.kolmi.ui.theme.neoBrutalBox

@Composable
fun JoinScreen(
    roomId: String,
    onRoomIdChange: (String) -> Unit,
    onJoin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Neo.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Title
        Text(
            text = "VIDEO CALL",
            modifier = Modifier
                .neoBrutalBox(Neo.Accent)
                .padding(horizontal = Neo.Spacing.lg, vertical = Neo.Spacing.sm),
            style = Neo.HeadingLarge,
            color = Neo.Black
        )

        Spacer(modifier = Modifier.height(Neo.Spacing.xxl))

        // Room ID input
        NeoTextField(
            value = roomId,
            onValueChange = { onRoomIdChange(it.uppercase()) },
            placeholder = "ROOM ID"
        )

        Spacer(modifier = Modifier.height(Neo.Spacing.lg))

        // Join button
        NeoButton(
            text = "REJOINDRE",
            onClick = onJoin,
            bgColor = Neo.Primary,
            enabled = roomId.isNotBlank()
        )
    }
}
