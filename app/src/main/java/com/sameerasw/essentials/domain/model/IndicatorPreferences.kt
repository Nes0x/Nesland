package com.sameerasw.essentials.domain.model

import pl.nes0x.nesland.R

internal enum class NfcTap(val wire: String, val label: Int) {
    SETTINGS("settings", R.string.nfc_open_settings),
    DISABLE("disable", R.string.nfc_disable);

    companion object {
        const val KEY = "island_nfc_options_tap"
    }
}

/** Local, explicit opt-in for a flashlight capsule tap. */
internal enum class FlashlightTap(val wire: String, val label: Int) {
    EXPAND("expand", R.string.island_flashlight_tap_expand),
    TURN_OFF("turn_off", R.string.island_flashlight_tap_off),
    PRIVILEGED_TURN_OFF("privileged_turn_off", R.string.island_flashlight_tap_privileged_off),
    QUICK_SETTINGS("quick_settings", R.string.island_flashlight_tap_quick_settings);

    fun effective(canControl: Boolean, canPrivileged: Boolean = false): FlashlightTap = when (this) {
        TURN_OFF -> if (canControl) TURN_OFF else EXPAND
        PRIVILEGED_TURN_OFF -> if (canControl) TURN_OFF else if (canPrivileged) PRIVILEGED_TURN_OFF else EXPAND
        else -> this
    }

    companion object {
        const val KEY = "island_flashlight_options_tap"
        fun fromWire(value: String?): FlashlightTap = entries.firstOrNull { it.wire == value } ?: EXPAND
    }
}

internal enum class SportsTap(val wire: String, val label: Int) {
    EXPAND("expand", R.string.sports_expand),
    OPEN("open", R.string.sports_open);

    companion object {
        const val KEY = "island_google_sports_options_tap"
    }
}

internal enum class FinalWindow(val minutes: Int, val label: Int) {
    FIVE(5, R.string.sports_duration_5),
    FIFTEEN(15, R.string.sports_duration_15),
    THIRTY(30, R.string.sports_duration_30),
    SIXTY(60, R.string.sports_duration_60);

    val wire = minutes.toString()
    val millis = minutes * 60_000L

    companion object {
        const val KEY = "island_google_sports_options_duration"
    }
}

internal enum class ScoreField(val key: String, val label: Int, val icon: Int) {
    SCORE("island_google_sports_options_score", R.string.sports_score, R.drawable.rounded_sports_score_24),
    TEAMS("island_google_sports_options_teams", R.string.sports_teams, R.drawable.rounded_groups_24),
    STATUS("island_google_sports_options_status", R.string.sports_status, R.drawable.rounded_schedule_24),
}

internal data class SportsOptions(
    val filter: String = "",
    val fields: Set<ScoreField> = ScoreField.entries.toSet(),
    val showFinished: Boolean = false,
    val window: FinalWindow = FinalWindow.FIFTEEN,
    val tap: SportsTap = SportsTap.EXPAND,
) {
    private val teams = filter.split(',').map(String::trim).filter(String::isNotEmpty).distinct()

    fun accepts(names: String) = teams.isEmpty() || teams.any { names.contains(it, ignoreCase = true) }

    fun visible(match: GoogleMatch, now: Long): Boolean =
        (!match.finished || (showFinished && now - match.postTime in 0 until window.millis)) &&
            accepts(match.teams) && (ScoreField.SCORE in fields || ScoreField.TEAMS in fields ||
            (ScoreField.STATUS in fields && match.status != null))

    companion object {
        const val FILTER = "island_google_sports_options_filter"
        const val FINISHED = "island_google_sports_options_finished"
        const val MAX_FILTER = 240
        val keys = ScoreField.entries.mapTo(mutableSetOf(FILTER, FINISHED, FinalWindow.KEY, SportsTap.KEY)) { it.key }
        fun validFilter(raw: String) = raw.length <= MAX_FILTER && raw.none(Char::isISOControl)
    }
}
