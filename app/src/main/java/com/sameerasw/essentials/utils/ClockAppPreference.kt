package com.sameerasw.essentials.utils

/** Persist the package, not an activity class, so clock app updates retain the choice. */
internal object ClockAppPreference {
    const val KEY = "island_time_clock_app"
    const val HIGHLIGHT = "island_time_options_island_time_clock_app"
    const val SYSTEM = "system"
    const val MAX_LENGTH = 255
    private val packagePattern = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")

    fun isValid(value: String): Boolean = value == SYSTEM ||
        (value.length in 1..MAX_LENGTH && packagePattern.matches(value))

    fun normalize(value: String?): String = value?.takeIf(::isValid) ?: SYSTEM
}
