package com.sameerasw.essentials.island.model

import pl.nes0x.nesland.R

/** Stable roles, rather than storing a color sampled from a previous wallpaper. */
enum class IslandWallpaperTone(val wire: String, val titleRes: Int) {
    Automatic("automatic", R.string.island_wallpaper_tone_auto),
    Primary("primary", R.string.island_wallpaper_tone_primary),
    Secondary("secondary", R.string.island_wallpaper_tone_secondary),
    Tertiary("tertiary", R.string.island_wallpaper_tone_tertiary),
    Neutral("neutral", R.string.island_wallpaper_tone_neutral);

    companion object {
        fun fromStored(value: String?): IslandWallpaperTone =
            entries.firstOrNull { it.wire == value } ?: Automatic
    }
}
