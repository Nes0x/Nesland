package com.sameerasw.essentials.island.ui

/** Horizontal preview bounds from one rendered frame. Fading accessories contribute smoothly. */
internal class IslandPreviewHorizontalBounds(
    private val hostWidth: Float,
    private val mainLeft: Float,
    private val mainRight: Float,
) {
    private var left = mainLeft
    private var right = mainRight

    fun include(start: Float, width: Float, presence: Float = 1f) {
        if (!start.isFinite() || !width.isFinite() || width <= 0f || !presence.isFinite()) return
        val amount = presence.coerceIn(0f, 1f)
        // Weight only the part outside the main surface, so entering and exiting layers
        // cannot abruptly change the center when their composition is added or removed.
        left = minOf(left, mainLeft + (start - mainLeft).coerceAtMost(0f) * amount)
        right = maxOf(right, mainRight + (start + width - mainRight).coerceAtLeast(0f) * amount)
    }

    fun translation(): Float = if (hostWidth > 0f && hostWidth.isFinite() && left.isFinite() && right.isFinite() && right > left) {
        hostWidth / 2f - (left + right) / 2f
    } else 0f
}
