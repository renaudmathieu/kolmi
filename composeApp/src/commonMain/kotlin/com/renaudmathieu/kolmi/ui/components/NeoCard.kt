package com.renaudmathieu.kolmi.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.renaudmathieu.kolmi.ui.theme.Neo
import com.renaudmathieu.kolmi.ui.theme.neoBrutalBox

/**
 * Neobrutalism styled card container for grouping related content
 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    bgColor: Color = Neo.White,
    contentPadding: PaddingValues = PaddingValues(Neo.Spacing.md),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .neoBrutalBox(bgColor)
            .padding(contentPadding),
        content = content
    )
}
