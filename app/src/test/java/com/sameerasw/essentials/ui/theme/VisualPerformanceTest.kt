package com.sameerasw.essentials.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualPerformanceTest {
    @Test fun frameGateAcceptsThirtyUpdatesPerSecondOn120Hz() {
        val gate = VisualFrameGate(30)
        val accepted = (0 until 120).count { gate.accept(it * 8_333_333L) }
        assertEquals(30, accepted)
    }

    @Test fun fullQualityDoesNotThrottleAndResetIsSafe() {
        val full = VisualFrameGate(0)
        assertTrue(full.accept(1L))
        assertTrue(full.accept(2L))
        val limited = VisualFrameGate(30)
        assertTrue(limited.accept(100_000_000L))
        assertFalse(limited.accept(110_000_000L))
        assertTrue(limited.accept(1L))
    }
}
