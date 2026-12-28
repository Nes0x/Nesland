package com.sameerasw.essentials.island.gestures

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactGestureRuntimeTest {
    private class FakeConfig : CompactGestures {
        override val hasLongPress = false
        override val slideMode = SlideMode.Volume
        override fun longPress() = Unit
        override fun slideStep(forward: Boolean) = Unit
        override fun slideCommit(dx: Float) = Unit
        override fun levelPercent() = 40
        override fun soundMode() = RingMode.Normal
        override fun soundModeAfter(dx: Float) = RingMode.Vibrate
        override fun trackForward(dx: Float) = dx > 0f
    }

    @Test
    fun horizontalIntentComparesBothAxes() {
        assertTrue(isHorizontalGesture(30f, 10f))
        assertFalse(isHorizontalGesture(10f, 30f))
        assertFalse(isHorizontalGesture(10f, 10f))
    }

    @Test
    fun onlySoundModeAndTrackNeedACommitThreshold() {
        assertFalse(isCompactSlideCommit(SlideMode.Volume, 200f, 56f))
        assertFalse(isCompactSlideCommit(SlideMode.Brightness, 200f, 56f))
        assertTrue(isCompactSlideCommit(SlideMode.SoundMode, 60f, 56f))
        assertTrue(isCompactSlideCommit(SlideMode.Track, -60f, 56f))
        assertFalse(isCompactSlideCommit(SlideMode.Track, 20f, 56f))
    }

    @Test
    fun feedbackFollowsTheActiveSlideMode() {
        val config = FakeConfig()
        assertEquals(SlideFeedback.Level(brightness = false, percent = 40), compactSlideFeedback(SlideMode.Volume, 10f, false, config))
        assertEquals(SlideFeedback.Sound(RingMode.Normal), compactSlideFeedback(SlideMode.SoundMode, 10f, false, config))
        assertEquals(SlideFeedback.Sound(RingMode.Vibrate), compactSlideFeedback(SlideMode.SoundMode, 10f, true, config))
        assertEquals(SlideFeedback.Track(next = true, armed = false), compactSlideFeedback(SlideMode.Track, 10f, false, config))
        assertEquals(null, compactSlideFeedback(SlideMode.None, 10f, false, config))
    }
}
