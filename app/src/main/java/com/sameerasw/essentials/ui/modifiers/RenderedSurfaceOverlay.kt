package com.sameerasw.essentials.ui.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/** Isolate a marked control so SrcAtop overlays follow its actual rendered alpha, not its bounding box. */
internal fun Modifier.renderedSurfaceOverlay(build: CacheDrawScope.() -> DrawResult): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache(build)
