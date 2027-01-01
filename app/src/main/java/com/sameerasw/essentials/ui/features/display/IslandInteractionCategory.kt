package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.domain.model.SearchSetting
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.SettingsCategoryPresentation
import pl.nes0x.nesland.ui.design.NeslandSettingsCategory
import pl.nes0x.nesland.ui.design.categoryForSetting
import pl.nes0x.nesland.ui.design.categorySearchSettings

internal enum class IslandInteractionCategory(
    override val key: String,
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val iconRes: Int,
    override val settings: List<SearchSetting>,
    override val legacyKeys: Set<String> = emptySet(),
) : NeslandSettingsCategory {
    Touch(
        "island_interaction_category_touch", R.string.island_interaction_touch_title,
        R.string.island_interaction_touch_desc, R.drawable.rounded_touch_app_24,
        listOf(
            SearchSetting(R.string.island_tap_to_open_expanded_title, R.string.island_section_interactions, "island_tap_to_open_expanded"),
            SearchSetting(R.string.island_dismiss_on_outside_title, R.string.island_section_interactions, "island_dismiss_on_outside"),
            SearchSetting(R.string.duo_action_long_press_title, R.string.island_interaction_touch_desc, "island_long_press_action"),
            SearchSetting(R.string.island_like_while_playing_title, R.string.island_interaction_touch_desc, "island_like_while_playing"),
        ),
    ),
    Dismiss(
        "island_interaction_category_dismiss", R.string.island_interaction_dismiss_title,
        R.string.island_interaction_dismiss_desc, R.drawable.rounded_swipe_right_alt_24,
        listOf(
            SearchSetting(R.string.island_dismiss_direction_title, R.string.island_section_interactions, "island_dismiss_direction"),
            SearchSetting(R.string.island_dismissible_title, R.string.island_section_interactions, "island_dismissible"),
            SearchSetting(R.string.island_swipe_switch_bubbles_title, R.string.island_secondary_bubble_title, "island_swipe_switch_bubbles"),
        ),
        legacyKeys = setOf("island_dismiss_direction_down_picker"),
    ),
    Horizontal(
        "island_interaction_category_horizontal", R.string.island_interaction_horizontal_title,
        R.string.island_interaction_horizontal_desc, R.drawable.rounded_compare_arrows_24,
        listOf(
            SearchSetting(R.string.duo_action_horizontal_slide_title, R.string.island_interaction_horizontal_desc, "island_slide_mode"),
            SearchSetting(R.string.duo_action_horizontal_slide_track, R.string.duo_action_horizontal_slide_track_desc, "island_slide_track"),
            SearchSetting(R.string.sound_mode_use_shizuku_title, R.string.duo_action_horizontal_slide_sound_mode, "island_slide_sound_mode_shizuku"),
            SearchSetting(R.string.duo_slide_mirror_direction_title, R.string.island_interaction_horizontal_desc, "island_slide_invert_direction"),
        ),
    ),
    Availability(
        "island_interaction_category_availability", R.string.island_interaction_availability_title,
        R.string.island_interaction_availability_desc, R.drawable.rounded_do_not_touch_24,
        listOf(
            SearchSetting(R.string.island_gesture_hints_title, R.string.island_section_interactions, "island_gesture_hints"),
            SearchSetting(R.string.disable_interactions_in_full_screen_title, R.string.island_interaction_availability_desc, "island_disable_interactions_in_fullscreen"),
            SearchSetting(R.string.island_always_gestures_title, R.string.island_always_gestures_desc, "island_always_gestures"),
            SearchSetting(R.string.island_always_gestures_portrait_only_title, R.string.island_always_gestures_desc, "island_always_gestures_portrait_only"),
        ),
    );

    override val presentation: SettingsCategoryPresentation
        get() = if (this == Touch || this == Horizontal) SettingsCategoryPresentation.Page
            else SettingsCategoryPresentation.Sheet

    companion object {
        fun forSetting(setting: String?): IslandInteractionCategory? = entries.categoryForSetting(setting)

        val searchableSettings: List<SearchSetting> get() = entries.categorySearchSettings()
    }
}
