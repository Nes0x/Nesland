package com.sameerasw.essentials.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackMotionTest {
    @Test fun crossingDockThresholdPreservesContinuousPageTravel() {
        var previous = 0f
        for (step in 0..100) {
            val progress = step / 100f * AppNavTransitions.GESTURE_PHASE
            val position = AppNavTransitions.elasticSlide.transform(progress)
            assertTrue(position >= previous)
            assertTrue(position - previous < 0.015f)
            previous = position
        }
        assertEquals(0.26f, previous, 0.0001f)
        assertEquals(1f, AppNavTransitions.elasticSlide.transform(1f), 0.0001f)
    }
}
