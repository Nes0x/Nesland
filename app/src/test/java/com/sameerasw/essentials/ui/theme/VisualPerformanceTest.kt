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

    @Test fun decorativeCadenceDoesNotDriftOrCatchUpAfterSleep() {
        for (hz in listOf(60, 90, 120, 144, 165)) {
            val gate = VisualFrameGate(30)
            val accepted = (0 until 10 * hz).count { gate.accept(it * 1_000_000_000L / hz) }
            assertEquals("$hz Hz", 300, accepted)
            assertTrue(gate.accept(60_000_000_000L))
            assertFalse(gate.accept(60_001_000_000L))
        }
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
