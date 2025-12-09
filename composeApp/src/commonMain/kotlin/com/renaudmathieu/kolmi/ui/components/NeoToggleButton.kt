package com.renaudmathieu.kolmi.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renaudmathieu.kolmi.ui.theme.Neo

/**
 * Neobrutalism styled toggle button with distinct on/off states and press animation
 */
@Composable
fun NeoToggleButton(
    textOn: String,
    textOff: String,
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    bgColorOn: Color = Neo.Secondary,
    bgColorOff: Color = Neo.Error,
    textColorOn: Color = Neo.Black,
    textColorOff: Color = Neo.White,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Animated values
    val shadowOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) Neo.Dimensions.pressedShadowOffset else Neo.Dimensions.shadowOffset,
        animationSpec = tween(durationMillis = 50)
    )
    val buttonOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) (Neo.Dimensions.shadowOffset - Neo.Dimensions.pressedShadowOffset) else 0.dp,
        animationSpec = tween(durationMillis = 50)
    )
    val bgColor by animateColorAsState(
        targetValue = if (isOn) bgColorOn else bgColorOff,
        animationSpec = tween(durationMillis = 150)
    )
    val textColor by animateColorAsState(
        targetValue = if (isOn) textColorOn else textColorOff,
        animationSpec = tween(durationMillis = 150)
    )

    Box(
        modifier = modifier
            .offset(x = buttonOffset, y = buttonOffset)
            .shadow(shadowOffset, RectangleShape, clip = false)
            .background(if (enabled) bgColor else bgColor.copy(alpha = 0.6f))
            .border(
                Neo.Dimensions.borderWidth,
                if (enabled) Neo.Black else Neo.Black.copy(alpha = 0.4f)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = { onToggle(!isOn) }
            )
            .padding(horizontal = Neo.Spacing.md, vertical = Neo.Spacing.xs),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isOn) textOn else textOff,
            style = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            ),
            color = if (enabled) textColor else textColor.copy(alpha = 0.5f)
        )
    }
}
