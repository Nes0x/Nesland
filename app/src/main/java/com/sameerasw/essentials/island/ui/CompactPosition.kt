package com.sameerasw.essentials.island.ui

// The preview and the committed compact layout must meet at the same offset.
internal fun compactReveal(collapse: Float): Float =
    ((collapse - 0.2f) / 0.5f).coerceIn(0f, 1f)

internal fun compactOffsetPx(
    cellDifference: Float,
    compactProgress: Float,
    bubbleExtent: Float,
    bubbleProgress: Float,
    bubbleSide: Float,
    balance: Float,
): Float {
    val natural = cellDifference * compactProgress
    val balanced = bubbleExtent * bubbleProgress * (1f - 2f * bubbleSide)
    return (natural + (balanced - natural) * balance) / 2f
}

/** A split bubble contributes its current extent, side and visibility to the balanced camera offset. */
internal fun splitBubbleContributionPx(extent: Float, progress: Float, side: Float): Float =
    extent * progress.coerceIn(0f, 1f) * (1f - 2f * side.coerceIn(0f, 1f)) / 2f

/** The camera stays inside the compact surface even if a side is cramped. */
internal fun clampCompactCameraShiftPx(shift: Int, width: Int, cameraSlot: Int, nearSide: Int): Int {
    val limit = ((width - cameraSlot) / 2 - nearSide).coerceAtLeast(0)
    return shift.coerceIn(-limit, limit)
}
