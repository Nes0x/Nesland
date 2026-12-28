/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Island
 * File: IslandShadow.kt
 * Description: Soft drop shadow drawn behind pill shaped island parts such as bubbles and the carousel.
 */

package com.sameerasw.essentials.island.ui

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb

internal const val SHADOW_BLUR_SCALE = 0.866f

internal class ShadowBlurCache {
    private var radius = -1f
    private var filter: BlurMaskFilter? = null

    fun filter(px: Float): BlurMaskFilter? {
        val r = px * SHADOW_BLUR_SCALE
        if (r < 0.5f) return null
        if (kotlin.math.abs(r - radius) >= 0.5f) {
            radius = r
            filter = BlurMaskFilter(r, BlurMaskFilter.Blur.NORMAL)
        }
        return filter
    }
}

internal fun Modifier.pillShadow(
    spec: IslandLayoutSpec,
    color: () -> Color,
    factor: () -> Float,
    intensity: () -> Float = { 1f },
): Modifier =
    drawWithCache {
        val cache = ShadowBlurCache()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val blurPx = spec.shadowBlur.toPx()
        val spreadPx = spec.shadowSpread.toPx()
        val dy = spec.shadowOffsetY.toPx()
        onDrawBehind {
            val bloom = factor()
            val alpha = spec.shadowOpacity * bloom * intensity()
            if (alpha <= 0f) return@onDrawBehind
            paint.color = color().copy(alpha = alpha).toArgb()
            val spread = spreadPx * bloom
            val r = size.height / 2f + spread
            drawIntoCanvas {
                val canvas = it.nativeCanvas
                val top = -spread + dy * bloom
                val bottom = size.height + spread + dy * bloom
                if (!SoftRoundRect.tryDraw(canvas, -spread, top, size.width + spread, bottom, r,
                        blurPx * bloom * SHADOW_BLUR_SCALE, paint.color)) {
                    paint.maskFilter = cache.filter(blurPx * bloom)
                    canvas.drawRoundRect(-spread, top, size.width + spread, bottom, r, r, paint)
                }
            }
        }
    }
