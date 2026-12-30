package com.sameerasw.essentials.island.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockRollingMotionTest {
    @Test
    fun clockValuesPreserveDirectionAtRolloverAndWhenRinging() {
        assertEquals(3599L, clockSeconds("59:59"))
        assertEquals(3600L, clockSeconds("1:00:00"))
        assertTrue(clockSeconds("1:00")!! > clockSeconds("0:59")!!)
        assertTrue(clockSeconds("-0:01")!! < clockSeconds("0:00")!!)
        assertTrue(clockSeconds("-0:02")!! < clockSeconds("-0:01")!!)
        assertEquals(62L, clockSeconds("١:٠٢"))
        assertNull(clockSeconds("1 min"))
    }

    @Test
    fun numeralSlotsUseTheDigitScriptAndBoundTheMotion() {
        assertEquals('0', clockDigitZero('7'))
        assertEquals('٠', clockDigitZero('٣'))
        assertEquals('०', clockDigitZero('९'))
        assertNull(clockDigitZero(':'))
        assertEquals(120, clockRollDuration(10))
        assertEquals(320, clockRollDuration(320))
        assertEquals(450, clockRollDuration(800))
        assertEquals(0f, clockRollDisplacement(0f), 0.001f)
        assertEquals(0.62f, clockRollDisplacement(1f), 0.001f)
        assertTrue(clockRollDisplacement(1.26f) <= 0.78f)
    }
}
