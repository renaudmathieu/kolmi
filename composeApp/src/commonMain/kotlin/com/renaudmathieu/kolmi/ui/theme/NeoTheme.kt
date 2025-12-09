package com.renaudmathieu.kolmi.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

/**
 * Neobrutalism design system colors, spacing, and modifiers
 */
object Neo {
    // Colors
    val BgColor = Color(0xFFE8E4D9)
    val Primary = Color(0xFFFF6B35)   // Orange
    val Secondary = Color(0xFF4ECDC4) // Turquoise
    val Accent = Color(0xFFFFE66D)    // Yellow
    val Black = Color(0xFF1A1A1A)
    val White = Color(0xFFFFFFFF)
    val Error = Color(0xFFFF4757)     // Red

    // Spacing tokens (8dp grid system)
    object Spacing {
        val xxs: Dp = 4.dp
        val xs: Dp = 8.dp
        val sm: Dp = 12.dp
        val md: Dp = 16.dp
        val lg: Dp = 24.dp
        val xl: Dp = 32.dp
        val xxl: Dp = 48.dp
    }

    // Component dimensions
    object Dimensions {
        val borderWidth: Dp = 3.dp
        val shadowOffset: Dp = 4.dp
        val pressedShadowOffset: Dp = 1.dp
    }

    // Typography
    val LabelSmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    val LabelMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    val LabelLarge = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    val Heading = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    val HeadingLarge = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Black,
        fontFamily = FontFamily.Monospace
    )

    val Body = TextStyle(
        fontSize = 14.sp,
        fontFamily = FontFamily.Monospace
    )
}

/**
 * Neobrutalism box modifier with background, border and shadow
 */
fun Modifier.neoBrutalBox(bgColor: Color = Neo.White) = this
    .shadow(Neo.Dimensions.shadowOffset, RectangleShape, clip = false)
    .background(bgColor)
    .border(Neo.Dimensions.borderWidth, Neo.Black)

/**
 * Neobrutalism box modifier for pressed/active state with reduced shadow
 */
fun Modifier.neoBrutalBoxPressed(bgColor: Color = Neo.White) = this
    .shadow(Neo.Dimensions.pressedShadowOffset, RectangleShape, clip = false)
    .background(bgColor)
    .border(Neo.Dimensions.borderWidth, Neo.Black)

/**
 * Neobrutalism box modifier for disabled state with reduced opacity
 */
fun Modifier.neoBrutalBoxDisabled(bgColor: Color = Neo.White) = this
    .shadow(Neo.Dimensions.shadowOffset, RectangleShape, clip = false)
    .background(bgColor.copy(alpha = 0.6f))
    .border(Neo.Dimensions.borderWidth, Neo.Black.copy(alpha = 0.4f))
