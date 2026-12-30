package com.sameerasw.essentials.island.model

import pl.nes0x.nesland.R

/** Three explicit choices over the existing two preference fields; no backup migration. */
enum class IslandIconColorMode(val wire: String, val titleRes: Int, val descriptionRes: Int) {
    Dynamic("dynamic", R.string.island_icon_colors_from_content, R.string.island_icon_colors_from_content_desc),
    Wallpaper("wallpaper", R.string.island_icon_colors_from_wallpaper, R.string.island_icon_colors_from_wallpaper_desc),
    Custom("custom", R.string.island_icon_color_custom, R.string.island_icon_colors_custom_desc);

    companion object {
        fun fromStored(mode: String?, materialYou: Boolean): IslandIconColorMode =
            if (mode == "custom") {
                if (materialYou) Wallpaper else Custom
            } else Dynamic

        fun fromWire(value: String): IslandIconColorMode = entries.first { it.wire == value }
    }
}
