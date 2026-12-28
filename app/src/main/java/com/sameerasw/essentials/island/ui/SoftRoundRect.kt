/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Adapted from Essentials' SoftRoundRect shader; legacy drawing remains the fallback.
 */
package com.sameerasw.essentials.island.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import org.intellij.lang.annotations.Language

/** Avoid allocating new blurred textures as animated shadows change size. */
internal object SoftRoundRect {
    private val lock = Any()
    private var disabled = false
    private var renderer: ShadedRoundRect? = null

    /** Returns false for older Android versions, software canvases or incompatible GPU shaders. */
    fun tryDraw(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, corner: Float, blur: Float, color: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !canvas.isHardwareAccelerated || blur < 0.5f ||
            !blur.isFinite() || right <= left || bottom <= top) return false
        return synchronized(lock) {
            if (disabled) return@synchronized false
            try {
                val active = renderer ?: ShadedRoundRect().also { renderer = it }
                active.draw(canvas, left, top, right, bottom, corner, corner, blur, color)
                true
            } catch (_: RuntimeException) {
                disabled = true
                renderer = null
                false
            } catch (_: LinkageError) {
                disabled = true
                renderer = null
                false
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class ShadedRoundRect {
    private val shader = RuntimeShader(SOFT_ROUND_RECT_AGSL)
    private val paint = Paint()

    fun draw(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        topCorner: Float,
        bottomCorner: Float,
        blur: Float,
        color: Int,
        around: Float = 0f,
        rim: Float = 0f,
        fadeTo: Float = 0f,
    ) {
        val halfWidth = ((right - left) / 2f).coerceAtLeast(0f)
        val halfHeight = ((bottom - top) / 2f).coerceAtLeast(0f)
        val limit = minOf(halfWidth, halfHeight)
        val sigma = blur * SIGMA_PER_RADIUS + 0.5f
        shader.setColorUniform("tint", color)
        shader.setFloatUniform("box", (left + right) / 2f, (top + bottom) / 2f, halfWidth, halfHeight)
        shader.setFloatUniform("corners", topCorner.coerceIn(0f, limit), bottomCorner.coerceIn(0f, limit))
        shader.setFloatUniform("sigma", sigma)
        shader.setFloatUniform("rim", rim)
        shader.setFloatUniform("fadeTo", fadeTo)
        shader.setFloatUniform("around", if (around > 0f) 1f else 0f)
        paint.shader = shader
        val reach = if (around > 0f) around else sigma * 3f
        canvas.drawRect(left - reach, top - reach, right + reach, bottom + reach, paint)
    }

    private companion object {
        const val SIGMA_PER_RADIUS = 0.57735f
    }
}

@Language("AGSL")
private const val SOFT_ROUND_RECT_AGSL = """
    layout(color) uniform half4 tint;
    uniform float4 box;
    uniform float2 corners;
    uniform float sigma;
    uniform float rim;
    uniform float fadeTo;
    uniform float around;

    float2 erf2(float2 x) {
        float2 a = abs(x);
        float2 d = 1.0 + (0.278393 + (0.230389 + 0.078108 * (a * a)) * a) * a;
        d *= d;
        return sign(x) * (1.0 - 1.0 / (d * d));
    }

    float across(float2 p, float2 extent, float2 radii) {
        float corner = p.y < 0.0 ? radii.x : radii.y;
        float past = min(extent.y - corner - abs(p.y), 0.0);
        float curved = extent.x - corner + sqrt(max(0.0, corner * corner - past * past));
        float2 edges = erf2((p.x + float2(-curved, curved)) * (0.70710678 / sigma));
        return 0.5 * (edges.y - edges.x);
    }

    float soft(float2 p, float2 extent, float2 radii) {
        float from = max(-3.0 * sigma, p.y - extent.y);
        float to = min(3.0 * sigma, p.y + extent.y);
        if (to <= from) {
            return 0.0;
        }
        float slice = (to - from) / 12.0;
        float total = 0.0;
        for (int i = 0; i < 12; i++) {
            float t = from + slice * (float(i) + 0.5);
            total += across(float2(p.x, p.y - t), extent, radii) * exp(-t * t / (2.0 * sigma * sigma));
        }
        return total * slice * 0.39894228 / sigma;
    }

    half4 main(float2 at) {
        float2 p = at - box.xy;
        float mask = soft(p, box.zw, corners);
        if (rim > 0.0) {
            mask -= soft(p, max(box.zw - rim, float2(0.0)), max(corners - rim, float2(0.0)));
        }
        if (around > 0.5) {
            mask = 1.0 - mask;
        }
        if (fadeTo > 0.0) {
            mask *= 1.0 - clamp(at.y / fadeTo, 0.0, 1.0);
        }
        half alpha = tint.a * half(clamp(mask, 0.0, 1.0));
        return half4(tint.rgb * alpha, alpha);
    }
"""
