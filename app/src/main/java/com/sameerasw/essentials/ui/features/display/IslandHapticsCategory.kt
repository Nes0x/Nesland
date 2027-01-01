package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.domain.model.SearchSetting
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.IslandHapticTarget
import pl.nes0x.nesland.ui.design.SettingsCategoryPresentation
import pl.nes0x.nesland.ui.design.NeslandSettingsCategory
import pl.nes0x.nesland.ui.design.categoryForSetting
import pl.nes0x.nesland.ui.design.categorySearchSettings

/** Category routing only: the existing master, profile and override keys remain unchanged. */
internal enum class IslandHapticsCategory(
    override val key: String,
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val iconRes: Int,
    val targets: List<IslandHapticTarget> = emptyList(),
) : NeslandSettingsCategory {
    Default(
        "island_haptics_base", R.string.island_haptics_section_default,
        R.string.island_haptics_default_desc, R.drawable.rounded_mobile_vibrate_24,
    ),
    Elements(
        "island_haptics_category_elements", R.string.island_haptics_section_elements,
        R.string.island_haptics_category_elements_desc, R.drawable.rounded_widgets_24,
        listOf(IslandHapticTarget.PILL, IslandHapticTarget.LINE, IslandHapticTarget.CARD, IslandHapticTarget.NOTIFICATION),
    ),
    Controls(
        "island_haptics_category_controls", R.string.island_haptics_category_controls_title,
        R.string.island_haptics_category_controls_desc, R.drawable.rounded_smart_button_24,
        listOf(IslandHapticTarget.BUTTON, IslandHapticTarget.SWITCH),
    ),
    Gestures(
        "island_haptics_category_gestures", R.string.island_haptics_section_gestures,
        R.string.island_haptics_category_gestures_desc, R.drawable.rounded_touch_app_24,
        listOf(IslandHapticTarget.GESTURE, IslandHapticTarget.HOLD, IslandHapticTarget.THRESHOLD, IslandHapticTarget.ISLAND_SURFACE),
    );

    override val settings: List<SearchSetting> =
        targets.map { target -> SearchSetting(targetTitle(target), targetDescription(target), targetHighlightKey(target)) }

    override val presentation: SettingsCategoryPresentation
        get() = if (this == Elements || this == Gestures) SettingsCategoryPresentation.Page
            else SettingsCategoryPresentation.Sheet

    companion object {
        const val MASTER_SETTING = "island_haptics_enabled"

        fun forSetting(setting: String?): IslandHapticsCategory? = entries.categoryForSetting(setting)

        val searchableSettings: List<SearchSetting>
            get() = listOf(SearchSetting(R.string.island_haptics_enabled_title, R.string.island_haptics_summary, MASTER_SETTING)) +
                entries.categorySearchSettings()
    }
}

internal fun targetHighlightKey(target: IslandHapticTarget): String = "island_haptics_target_${target.key}"

internal fun targetTitle(target: IslandHapticTarget): Int = when (target) {
    IslandHapticTarget.PILL -> R.string.island_haptics_target_pill_title
    IslandHapticTarget.LINE -> R.string.island_haptics_target_line_title
    IslandHapticTarget.CARD -> R.string.island_haptics_target_card_title
    IslandHapticTarget.BUTTON -> R.string.island_haptics_target_button_title
    IslandHapticTarget.SWITCH -> R.string.island_haptics_target_switch_title
    IslandHapticTarget.NOTIFICATION -> R.string.island_haptics_target_notification_title
    IslandHapticTarget.GESTURE -> R.string.island_haptics_target_gesture_title
    IslandHapticTarget.HOLD -> R.string.island_haptics_target_hold_title
    IslandHapticTarget.THRESHOLD -> R.string.island_haptics_target_threshold_title
    IslandHapticTarget.ISLAND_SURFACE -> R.string.island_haptics_target_island_title
}

internal fun targetDescription(target: IslandHapticTarget): Int = when (target) {
    IslandHapticTarget.PILL -> R.string.island_haptics_target_pill_desc
    IslandHapticTarget.LINE -> R.string.island_haptics_target_line_desc
    IslandHapticTarget.CARD -> R.string.island_haptics_target_card_desc
    IslandHapticTarget.BUTTON -> R.string.island_haptics_target_button_desc
    IslandHapticTarget.SWITCH -> R.string.island_haptics_target_switch_desc
    IslandHapticTarget.NOTIFICATION -> R.string.island_haptics_target_notification_desc
    IslandHapticTarget.GESTURE -> R.string.island_haptics_target_gesture_desc
    IslandHapticTarget.HOLD -> R.string.island_haptics_target_hold_desc
    IslandHapticTarget.THRESHOLD -> R.string.island_haptics_target_threshold_desc
    IslandHapticTarget.ISLAND_SURFACE -> R.string.island_haptics_target_island_desc
}
