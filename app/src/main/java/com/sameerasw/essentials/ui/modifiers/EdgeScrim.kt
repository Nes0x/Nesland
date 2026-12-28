/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 */

package com.sameerasw.essentials.ui.modifiers

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Keep text legible behind system bars and the floating dock without an offscreen layer. */
@Composable
internal fun Modifier.edgeScrim(height: Float, top: Boolean = false): Modifier {
    if (!height.isFinite() || height <= 0f) return this
    val shade = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f)
    return drawWithCache {
        val depth = height.coerceAtMost(size.height)
        val start = if (top) 0f else size.height - depth
        val brush = Brush.verticalGradient(
            colors = if (top) listOf(shade, Color.Transparent) else listOf(Color.Transparent, shade),
            startY = start,
            endY = start + depth,
        )
        onDrawWithContent {
            drawContent()
            if (depth > 0f) drawRect(brush, Offset(0f, start), Size(size.width, depth))
        }
    }
}
