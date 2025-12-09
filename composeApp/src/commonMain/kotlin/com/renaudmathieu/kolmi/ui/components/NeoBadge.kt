package com.renaudmathieu.kolmi.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.renaudmathieu.kolmi.ui.theme.Neo
import com.renaudmathieu.kolmi.ui.theme.neoBrutalBox

/**
 * Neobrutalism styled badge/label for status indicators and tags
 */
@Composable
fun NeoBadge(
    text: String,
    modifier: Modifier = Modifier,
    bgColor: Color = Neo.Accent,
    textColor: Color = Neo.Black
) {
    Text(
        text = text,
        modifier = modifier
            .neoBrutalBox(bgColor)
            .padding(horizontal = Neo.Spacing.xs, vertical = Neo.Spacing.xxs),
        style = Neo.LabelSmall,
        color = textColor
    )
}
