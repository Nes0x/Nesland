package com.sameerasw.essentials.ui.components.sliders

import org.junit.Assert.assertEquals
import org.junit.Test

class SliderPrecisionTest {
    @Test
    fun dpAndPositionUseTenthsInBothDirections() {
        for (precision in listOf(SliderPrecision.DP, SliderPrecision.PERCENT)) {
            val range = 0f..100f
            assertEquals(42.4f, stepSliderValue(42.3f, 10f, 1, range, precision), 0.00001f)
            assertEquals(42.2f, stepSliderValue(42.3f, 10f, -1, range, precision), 0.00001f)
            assertEquals(43.3f, stepSliderValue(42.3f, 10f, 1, range, precision, coarse = true), 0.00001f)
        }
    }

    @Test
    fun factorBackedPercentageUsesTenthsOfOnePercentagePoint() {
        val precision = SliderPrecision.PERCENT_FACTOR
        assertEquals(1.001f, stepSliderValue(1f, 0.05f, 1, 0.6f..1.6f, precision), 0.00001f)
        assertEquals(100.1f, precision.toEntryValue(1.001f), 0.0001f)
        assertEquals(1.234f, precision.fromEntryValue(123.4f), 0.00001f)
        assertEquals("123.4", precision.entryText(1.234f))
    }

    @Test
    fun factorAndDragRetainTheirVisiblePrecision() {
        val precision = SliderPrecision.SCALE_FACTOR
        assertEquals(0.731f, stepSliderValue(0.73f, 0.05f, 1, 0.05f..2f, precision), 0.00001f)
        assertEquals(0.732f, precision.normalize(0.7322f, 0.05f..2f), 0.00001f)
        assertEquals("0.732", precision.entryText(0.732f))
    }

    @Test
    fun stepAndEntryStayWithinCurrentRangeWithoutDrift() {
        val range = 0f..16f
        var value = 0f
        repeat(15) { value = stepSliderValue(value, 1f, 1, range, SliderPrecision.DP) }
        assertEquals(1.5f, value, 0f)
        assertEquals(0f, stepSliderValue(0f, 1f, -1, range, SliderPrecision.DP), 0f)
        assertEquals(16f, stepSliderValue(15.9f, 1f, 1, range, SliderPrecision.DP, coarse = true), 0f)
        assertEquals(16f, SliderPrecision.DP.normalize(20f, range), 0f)
    }

    @Test
    fun ordinaryDiscreteSlidersKeepConfiguredStep() {
        assertEquals(3f, stepSliderValue(2f, 1f, 1, 0f..5f), 0f)
        assertEquals(0.25f, stepSliderValue(0.2f, 0.05f, 1, 0f..1f), 0f)
    }
}
