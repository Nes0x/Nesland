package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.SearchSetting
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandSettingsCategory
import pl.nes0x.nesland.ui.design.SettingsCategoryPresentation
import pl.nes0x.nesland.ui.design.categoryForSetting
import pl.nes0x.nesland.ui.design.categorySearchSettings

/** Timing controls keep their existing preference keys and search/deep-link destinations. */
internal enum class IslandTimingCategory(
    override val key: String,
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val iconRes: Int,
    override val settings: List<SearchSetting>,
    override val presentation: SettingsCategoryPresentation = SettingsCategoryPresentation.Sheet,
) : NeslandSettingsCategory {
    Preview(
        "island_timing_category_preview", R.string.island_settings_preview_stage,
        R.string.island_timing_category_preview_desc, R.drawable.rounded_timer_24,
        listOf(
            SearchSetting(R.string.island_timeout_title, R.string.island_settings_preview_duration_desc, SettingsRepository.KEY_ISLAND_TIMEOUT_MS),
            SearchSetting(R.string.island_timeout_after_marquee_title, R.string.island_settings_preview_duration_desc, "island_timeout_after_marquee"),
            SearchSetting(R.string.island_touch_pause, R.string.island_touch_pause_desc, SettingsRepository.KEY_ISLAND_NOTIF_TOUCH_PAUSE),
        ),
    ),
    Expanded(
        "island_timing_category_expanded", R.string.island_settings_card_stage,
        R.string.island_timing_category_expanded_desc, R.drawable.rounded_schedule_24,
        listOf(
            SearchSetting(R.string.island_expanded_timeout_title, R.string.island_expanded_timeout_desc, SettingsRepository.KEY_ISLAND_EXPANDED_TIMEOUT_MS),
            SearchSetting(R.string.island_notif_keep_reading_title, R.string.island_notif_keep_reading_desc, SettingsRepository.KEY_ISLAND_NOTIF_KEEP_READING),
        ),
    ),
    Icons(
        "island_timing_category_icons", R.string.island_settings_icon_stage,
        R.string.island_timing_category_icons_desc, R.drawable.rounded_notifications_unread_24,
        listOf(
            SearchSetting(R.string.island_catch_up_title, R.string.island_catch_up_desc, "island_catch_up"),
            SearchSetting(R.string.island_catch_up_timeout_title, R.string.island_settings_icon_duration_desc, "island_catch_up_timeout"),
        ),
    ),
    Apps(
        "island_timing_category_apps", R.string.island_settings_app_timing,
        R.string.island_app_durations_desc, R.drawable.rounded_apps_24,
        listOf(SearchSetting(R.string.island_app_durations, R.string.island_app_durations_desc, "island_notif_durations")),
        presentation = SettingsCategoryPresentation.Page,
    );

    companion object {
        fun forSetting(setting: String?): IslandTimingCategory? = entries.categoryForSetting(setting)

        val searchableSettings: List<SearchSetting> get() = entries.categorySearchSettings()
    }
}
