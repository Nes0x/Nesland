package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.domain.model.SearchSetting
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.SettingsCategoryPresentation
import pl.nes0x.nesland.ui.design.NeslandSettingsCategory
import pl.nes0x.nesland.ui.design.categoryForSetting
import pl.nes0x.nesland.ui.design.categorySearchSettings

/** Daily overview category routing; the master switch remains on the parent page. */
internal enum class IslandBriefCategory(
    override val key: String,
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val iconRes: Int,
    override val settings: List<SearchSetting>,
    override val legacyKeys: Set<String> = emptySet(),
    override val legacyPrefixes: List<String> = emptyList(),
) : NeslandSettingsCategory {
    Header(
        "island_brief_category_header", R.string.island_brief_header_section_title,
        R.string.island_brief_category_header_desc, R.drawable.rounded_schedule_24,
        listOf(
            SearchSetting(R.string.island_brief_header_clock, R.string.island_brief_header_section_title, "island_brief_part_clock"),
            SearchSetting(R.string.island_time_show_seconds_title, R.string.island_brief_header_section_title, "island_brief_show_seconds"),
            SearchSetting(R.string.island_brief_header_date, R.string.island_brief_header_section_title, "island_brief_part_date"),
            SearchSetting(R.string.island_brief_header_battery, R.string.island_brief_header_section_title, "island_brief_part_header_battery"),
            SearchSetting(R.string.island_brief_header_signal, R.string.island_brief_header_section_title, "island_brief_part_signal"),
            SearchSetting(R.string.island_brief_wifi_name_title, R.string.island_brief_header_section_title, "island_brief_wifi_name"),
            SearchSetting(R.string.island_brief_header_sound, R.string.island_brief_header_section_title, "island_brief_part_sound"),
            SearchSetting(R.string.island_brief_show_alarm_title, R.string.island_brief_alarm_help, "island_brief_show_alarm"),
        ),
    ),
    Sections(
        "island_brief_category_sections", R.string.island_brief_sections_title,
        R.string.island_brief_category_sections_desc, R.drawable.rounded_widgets_24,
        listOf(
            SearchSetting(R.string.island_brief_category_section_order_title, R.string.island_brief_sections_summary, "island_brief_section_order"),
            SearchSetting(R.string.island_brief_phone_battery_title, R.string.island_brief_section_options_title, "island_brief_phone_battery"),
            SearchSetting(R.string.island_brief_event_count_title, R.string.island_brief_section_options_title, "island_brief_event_count_title"),
            SearchSetting(R.string.island_brief_live_sources_title, R.string.island_brief_options_title, "island_brief_live_sources"),
        ),
        legacyKeys = setOf("island_brief_event_count", "island_brief_card_shapes", "island_brief_hidden_sections"),
        // Live activities are filtered by active source availability within the sheet.
        legacyPrefixes = listOf("island_brief_part_live_"),
    ),
    Lists(
        "island_brief_category_lists", R.string.island_brief_below_section_title,
        R.string.island_brief_category_lists_desc, R.drawable.rounded_view_headline_24,
        listOf(
            SearchSetting(R.string.island_section_notifications, R.string.island_brief_below_section_title, "island_brief_part_notifications"),
            SearchSetting(R.string.island_brief_show_below_hidden, R.string.island_brief_below_section_title, "island_brief_part_hidden_items"),
            SearchSetting(R.string.island_brief_show_below_title, R.string.island_brief_carousel_prefers_help, "island_brief_carousel_prefers"),
        ),
    ),
    Visuals(
        "island_brief_category_visuals", R.string.island_section_visuals,
        R.string.island_brief_category_visuals_desc, R.drawable.rounded_palette_24,
        listOf(
            SearchSetting(R.string.island_brief_translucent_cards_title, R.string.island_brief_category_visuals_desc, "island_brief_translucent_cards"),
            SearchSetting(R.string.island_brief_two_line_header_title, R.string.island_brief_category_visuals_desc, "island_brief_two_line_header"),
            SearchSetting(R.string.island_brief_wide_font_title, R.string.island_brief_category_visuals_desc, "island_brief_wide_font"),
        ),
    ),
    Behavior(
        "island_brief_category_behavior", R.string.duo_section_behavior,
        R.string.island_brief_category_behavior_desc, R.drawable.rounded_touch_app_24,
        listOf(
            SearchSetting(R.string.island_media_keep_expanded_title, R.string.island_brief_keep_expanded_help, "island_brief_keep_expanded"),
            SearchSetting(R.string.island_brief_app_search_title, R.string.island_brief_options_title, "island_brief_app_search"),
            SearchSetting(R.string.island_brief_app_search_bubbles_title, R.string.island_brief_app_search_help, "island_brief_app_search_bubbles"),
        ),
    );

    override val presentation: SettingsCategoryPresentation
        get() = if (this == Header || this == Sections) SettingsCategoryPresentation.Page
            else SettingsCategoryPresentation.Sheet

    companion object {
        fun forSetting(setting: String?): IslandBriefCategory? = entries.categoryForSetting(setting)

        val searchableSettings: List<SearchSetting> get() = entries.categorySearchSettings()
    }
}
