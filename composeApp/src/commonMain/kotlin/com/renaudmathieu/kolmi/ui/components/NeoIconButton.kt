package com.renaudmathieu.kolmi.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renaudmathieu.kolmi.ui.theme.Neo

/**
 * Neobrutalism styled compact square button with press animation
 */
@Composable
fun NeoIconButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bgColor: Color = Neo.Primary,
    textColor: Color = Neo.White,
    enabled: Boolean = true,
    size: Dp = 48.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val shadowOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) Neo.Dimensions.pressedShadowOffset else Neo.Dimensions.shadowOffset,
        animationSpec = tween(durationMillis = 50)
    )
    val buttonOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) (Neo.Dimensions.shadowOffset - Neo.Dimensions.pressedShadowOffset) else 0.dp,
        animationSpec = tween(durationMillis = 50)
    )

    Box(
        modifier = modifier
            .size(size)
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
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            ),
            color = if (enabled) textColor else textColor.copy(alpha = 0.5f)
        )
    }
}
