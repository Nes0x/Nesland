package com.sameerasw.essentials.ui.components.sliders

import java.math.BigDecimal
import java.math.RoundingMode

/** Fine geometry adjustments use the displayed unit, not the underlying storage unit. */
enum class SliderPrecision(
    internal val increment: Float,
    private val multiplier: Float,
    private val decimalPlaces: Int,
    private val suffix: String,
) {
    DP(0.1f, 1f, 1, " dp"),
    PERCENT(0.1f, 1f, 1, "%"),
    PERCENT_FACTOR(0.001f, 100f, 1, "%"),
    SCALE_FACTOR(0.001f, 1f, 3, "x");

    internal fun toEntryValue(value: Float): Float = value * multiplier
    internal fun fromEntryValue(value: Float): Float = value / multiplier

    internal fun format(value: Float): String =
        "%.${decimalPlaces}f".format(toEntryValue(value)) + suffix

    internal fun entryText(value: Float): String =
        BigDecimal(toEntryValue(value).toString())
            .setScale(decimalPlaces, RoundingMode.HALF_UP)
            .stripTrailingZeros().toPlainString()

    internal fun normalize(value: Float, range: ClosedFloatingPointRange<Float>): Float =
        roundedSliderValue(value, decimalPlaces + if (multiplier == 100f) 2 else 0)
            .coerceIn(range)
}

internal fun roundedSliderValue(value: Float, places: Int): Float =
    BigDecimal(value.toString()).setScale(places, RoundingMode.HALF_UP).toFloat()

internal fun stepSliderValue(
    value: Float,
    increment: Float,
    direction: Int,
    range: ClosedFloatingPointRange<Float>,
    precision: SliderPrecision? = null,
    coarse: Boolean = false,
): Float {
    val step = BigDecimal((precision?.increment ?: increment).toString())
    val base = BigDecimal(value.toString())
    val delta = step.multiply(BigDecimal.valueOf(direction.toLong() * if (coarse) 10 else 1))
    val updated = base + delta
    return precision?.normalize(updated.toFloat(), range)
        ?: updated.setScale(2, RoundingMode.HALF_UP).toFloat().coerceIn(range)
}
