package com.sameerasw.essentials.utils

import androidx.annotation.StringRes
import androidx.core.text.util.LocalePreferences
import pl.nes0x.nesland.R
import java.util.Locale

/** Sensor readings stay in Celsius; only their presentation changes. */
internal enum class TemperatureUnit(val wire: String, @StringRes val titleRes: Int) {
    System("system", R.string.temperature_unit_system),
    Celsius("celsius", R.string.temperature_unit_celsius),
    Fahrenheit("fahrenheit", R.string.temperature_unit_fahrenheit);

    fun resolve(systemLocale: Locale): TemperatureUnit = when (this) {
        System -> if (LocalePreferences.getTemperatureUnit(systemLocale) == LocalePreferences.TemperatureUnit.FAHRENHEIT) {
            Fahrenheit
        } else {
            Celsius
        }
        else -> this
    }

    companion object {
        const val KEY = "temperature_unit"
        fun fromWire(raw: String?): TemperatureUnit = entries.firstOrNull { it.wire == raw } ?: System
    }
}

internal data class TemperatureFormatter(
    val unit: TemperatureUnit,
    val systemLocale: Locale,
    val displayLocale: Locale,
) {
    private val fahrenheit = unit.resolve(systemLocale) == TemperatureUnit.Fahrenheit

    fun format(celsius: Double, decimalPlaces: Int = 1): String {
        val value = if (fahrenheit) celsius * 9.0 / 5.0 + 32.0 else celsius
        return String.format(displayLocale, "%.${decimalPlaces}f %s", value, if (fahrenheit) "°F" else "°C")
    }
}
