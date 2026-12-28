package com.sameerasw.essentials.island.gestures

import android.content.Context
import com.sameerasw.essentials.island.ui.IslandHaptics
import kotlin.math.abs

/**
 * Shared behavior for compact Island gestures. Both the in-island pointer detector and the hidden
 * gesture window use these helpers, so feedback, commit thresholds and haptics stay identical.
 */
fun compactSlideFeedback(mode: SlideMode, dx: Float, armed: Boolean, config: CompactGestures): SlideFeedback? = when (mode) {
    SlideMode.Volume -> SlideFeedback.Level(brightness = false, percent = config.levelPercent())
    SlideMode.Brightness -> SlideFeedback.Level(brightness = true, percent = config.levelPercent())
    SlideMode.SoundMode -> SlideFeedback.Sound(if (armed) config.soundModeAfter(dx) else config.soundMode())
    SlideMode.Track -> SlideFeedback.Track(next = config.trackForward(dx), armed = armed)
    SlideMode.None -> null
}

fun isHorizontalGesture(dx: Float, dy: Float): Boolean = abs(dx) > abs(dy)

/** Only sound mode and track change need a deliberate swipe past the commit distance. */
fun isCompactSlideCommit(mode: SlideMode, dx: Float, threshold: Float): Boolean =
    (mode == SlideMode.SoundMode || mode == SlideMode.Track) && abs(dx) >= threshold

fun compactThresholdHaptic(context: Context, reached: Boolean) {
    if (reached) IslandHaptics.thresholdReached(context) else IslandHaptics.thresholdLeft(context)
}
