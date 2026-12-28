package com.sameerasw.essentials.island.state

import kotlin.math.roundToInt

/** Budgets the actual cells and leading bubble/counter on each side independently. */
internal data class CompactWidthFit(
    val leftRoom: Int,
    val rightRoom: Int,
    val cell: Int,
    val spacing: Int,
    val inset: Int,
    val bubbleHeight: Float,
    val mirrored: Boolean = false,
) {
    // Widest occupied side in px, or null when cells cannot fit their own side.
    // A bubble-only side is sized by the renderer and must not evict the other side's cells.
    fun measure(
        before: List<String>,
        after: List<String>,
        leftHub: Float,
        rightHub: Float,
        cellWidth: (String) -> Int?,
    ): Int? {
        fun need(keys: List<String>, hub: Float): Int {
            if (keys.isEmpty()) return 0
            val bubble = if (hub > 0f) (bubbleHeight * hub).roundToInt() + spacing else 0
            return keys.sumOf { cellWidth(it) ?: cell } + spacing * keys.size + inset + bubble
        }
        val needLeft = need(before, leftHub)
        val needRight = need(after, rightHub)
        if (before.isNotEmpty() && needLeft > leftRoom) return null
        if (after.isNotEmpty() && needRight > rightRoom) return null
        val widest = maxOf(needLeft, needRight)
        if (mirrored && leftHub <= 0f && rightHub <= 0f && widest > minOf(leftRoom, rightRoom)) return null
        return widest
    }
}
