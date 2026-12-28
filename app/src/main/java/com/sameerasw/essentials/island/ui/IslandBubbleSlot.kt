package com.sameerasw.essentials.island.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sameerasw.essentials.island.model.SideBubble
import kotlin.math.roundToInt

internal data class BubbleFrame(val owner: String, val bubble: SideBubble)

@Stable
internal class IslandBubbleSlot(val id: String, initialRight: Boolean, initialWidthPx: Int) {
    var frame by mutableStateOf<BubbleFrame?>(null)
    val data: SideBubble? get() = frame?.bubble
    val catchUp = Animatable(0f)
    val sideAnim = Animatable(if (initialRight) 1f else 0f)
    val widthAnim = Animatable(initialWidthPx.toFloat())
    val present by derivedStateOf { catchUp.value > 0.001f }
    val mostlyShown by derivedStateOf { catchUp.value > 0.5f }
    var tucking by mutableStateOf(false)
    var absorbing by mutableStateOf(false)
    var anchorWidth = 0
    var right = initialRight
    var shown by mutableStateOf(false)
    var widthPx = initialWidthPx
    var maxIcons = OVERLAP_MAX

    fun side(): Float = sideAnim.value

    fun widthLive(): Int = widthAnim.value.roundToInt()
}
