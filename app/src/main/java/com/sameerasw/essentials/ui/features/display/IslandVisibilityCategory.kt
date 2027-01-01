package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.domain.model.SearchSetting
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandSettingsCategory
import pl.nes0x.nesland.ui.design.categoryForSetting
import pl.nes0x.nesland.ui.design.categorySearchSettings

/** Category routing for visibility defaults; other Island default pages retain their own routes. */
internal enum class IslandVisibilityCategory(
    override val key: String,
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val iconRes: Int,
    override val settings: List<SearchSetting>,
    override val legacyKeys: Set<String> = emptySet(),
) : NeslandSettingsCategory {
    Screen(
        "island_visibility_category_screen", R.string.island_visibility_category_screen_title,
        R.string.island_visibility_category_screen_desc, R.drawable.rounded_lock_24,
        listOf(
            SearchSetting(R.string.island_show_when_title, R.string.island_visibility_category_screen_desc, "island_show_when"),
            SearchSetting(R.string.island_hide_on_shade_title, R.string.island_visibility_category_screen_desc, "island_hide_on_shade"),
        ),
        legacyKeys = setOf("island_hide_when_screen_off", "island_show_when_always_picker"),
    ),
    Modes(
        "island_visibility_category_modes", R.string.island_visibility_category_modes_title,
        R.string.island_visibility_category_modes_desc, R.drawable.rounded_mobile_rotate_24,
        listOf(
            SearchSetting(R.string.island_keep_on_landscape_title, R.string.island_settings_landscape_desc, "island_keep_on_landscape"),
            SearchSetting(R.string.island_hide_in_fullscreen_title, R.string.island_visibility_category_modes_desc, "island_keep_in_fullscreen"),
        ),
        // The foldable-only control remains discoverable through its copied link on supported devices.
        legacyKeys = setOf("foldable_hide_current_orientation_title_2"),
    ),
    Elements(
        "island_visibility_category_elements", R.string.island_visibility_category_elements_title,
        R.string.island_visibility_category_elements_desc, R.drawable.rounded_apps_24,
        listOf(
            SearchSetting(R.string.island_max_items_title, R.string.island_rule_defaults_summary, "island_max_items"),
            SearchSetting(R.string.island_hide_in_owner_app_title, R.string.island_owner_all_desc, "island_hide_in_owner_app"),
            SearchSetting(R.string.island_hide_media_in_owner_app_title, R.string.island_settings_media_owner_desc, "island_hide_media_in_owner_app"),
            SearchSetting(R.string.island_navigation_hide_in_app_title, R.string.island_settings_navigation_owner_desc, "island_navigation_hide_in_app"),
        ),
        legacyKeys = setOf("island_max_items_title_picker"),
    );

    companion object {
        fun forSetting(setting: String?): IslandVisibilityCategory? = entries.categoryForSetting(setting)

        val searchableSettings: List<SearchSetting> get() = entries.categorySearchSettings()
    }
}
