/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Registries
 * File: WhatsNewRegistry.kt
 * Description: Per-release list of new features and settings, resolved up the feature hierarchy.
 */

package com.sameerasw.essentials.domain.registry

import com.sameerasw.essentials.domain.model.NfcTap
import com.sameerasw.essentials.domain.model.FlashlightTap
import com.sameerasw.essentials.domain.model.SportsOptions
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.R
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sameerasw.essentials.domain.DIYTabs
import pl.nes0x.nesland.ui.shell.NeslandTab

data class WhatsNewItem(
    val featureId: String,
    val settingKey: String? = null,
)

/** A revision identifies a shipped change batch independently of APK version/name. Keep it append-only. */
data class WhatsNewNote(
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
    @StringRes val description: Int,
)

enum class WhatsNewSummaryKind { WELCOME, UPDATE }

data class WhatsNewSummary(
    val kind: WhatsNewSummaryKind,
    val notes: List<WhatsNewNote>,
)

data class WhatsNewBatch(
    val revision: Int,
    val items: List<WhatsNewItem>,
    val notes: List<WhatsNewNote> = emptyList(),
)

data class WhatsNewHighlights(
    val features: Set<String> = emptySet(),
    val settings: Set<Pair<String, String>> = emptySet(),
) {
    val hasChanges: Boolean get() = features.isNotEmpty()
}

object WhatsNewRegistry {
    const val SETTINGS = "Settings"
    const val ISLAND = "Island"
    const val BUILDER = "Builder"
    const val INTEGRATIONS = "Integrations"
    const val TOOLS = "Tools"
    const val CONFIG_SHARE = "config_share"
    const val PAGE_HELP = "page_help"
    const val BUILDER_PREVIEW = "builder_preview"
    const val BUILDER_OPTIONS = "builder_options"
    const val BUILDER_DIAGNOSTICS = "builder_diagnostics"

    fun tabId(tab: DIYTabs) = "tab:${tab.name}"

    fun scope(tab: NeslandTab): String = when (tab) {
        NeslandTab.ISLAND -> ISLAND
        NeslandTab.BUILDER -> BUILDER
        NeslandTab.INTEGRATIONS -> INTEGRATIONS
        NeslandTab.TOOLS -> TOOLS
        NeslandTab.SETTINGS -> SETTINGS
    }

    private val pseudoParents = mapOf(
        SETTINGS to tabId(DIYTabs.SETTINGS),
        AppSettingsRegistry.FEATURE_KEY to SETTINGS,
        "Statusbar icons" to ISLAND,
        "Location reached" to TOOLS,
        "Caffeinate" to TOOLS,
        "Conscious gate" to TOOLS,
    )

    // Register every user-visible change here. Never edit or reuse an acknowledged revision;
    // append a new batch, even when versionName/versionCode stay the same.
    val batches: List<WhatsNewBatch> = listOf(
        // Revisions 1 through 51 belonged to private builds. The public baseline has no badges.
        WhatsNewBatch(
            revision = 52,
            items = emptyList(),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_school_24, R.string.launch_import_title, R.string.launch_import_body),
                WhatsNewNote(R.drawable.rounded_edit_note_24, R.string.launch_creator_title, R.string.launch_creator_body),
                WhatsNewNote(R.drawable.rounded_filter_alt_24, R.string.launch_rules_title, R.string.launch_rules_body),
                WhatsNewNote(R.drawable.rounded_hub_24, R.string.launch_automation_title, R.string.launch_automation_body),
                WhatsNewNote(R.drawable.rounded_settings_accessibility_24, R.string.launch_pause_title, R.string.launch_pause_body),
                WhatsNewNote(KitR.drawable.rounded_translate_24, R.string.launch_translate_title, R.string.launch_translate_body),
            ),
        ),
        WhatsNewBatch(
            revision = 53,
            items = listOf(
                WhatsNewItem("Location reached"),
                WhatsNewItem(ISLAND, "island_show_notifications"),
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.TRANSLATION),
                WhatsNewItem(SETTINGS),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_navigation_24, R.string.audit_trip_title, R.string.audit_trip_body),
                WhatsNewNote(KitR.drawable.rounded_translate_24, R.string.audit_controls_title, R.string.audit_controls_body),
            ),
        ),
        WhatsNewBatch(
            revision = 54,
            items = listOf(
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.LANGUAGE),
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.TRANSLATION),
                WhatsNewItem(SETTINGS),
            ),
            notes = listOf(
                WhatsNewNote(KitR.drawable.rounded_translate_24, R.string.locale_update_title, R.string.locale_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 55,
            items = listOf(
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.TRANSLATION),
                WhatsNewItem(SETTINGS),
            ),
            notes = listOf(
                WhatsNewNote(KitR.drawable.rounded_translate_24, KitR.string.local_translation_github, KitR.string.local_translation_github_info),
            ),
        ),
        WhatsNewBatch(
            revision = 56,
            items = listOf(
                WhatsNewItem(ISLAND, "island_dismissible"),
                WhatsNewItem(ISLAND, "island_swipe_switch_bubbles"),
                WhatsNewItem(ISLAND, "island_notif_hub_panel"),
                WhatsNewItem(ISLAND, "island_notification_hub_options_island_notif_dismiss_elasticity"),
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.REDUCED_VISUAL_COST),
                WhatsNewItem(SETTINGS),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_swipe_right_alt_24, R.string.motion_update_title, R.string.motion_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 57,
            items = listOf(WhatsNewItem(ISLAND, "island_animation_style")),
            notes = listOf(WhatsNewNote(R.drawable.rounded_motion_play_24, R.string.island_animation_style_title, R.string.island_animation_style_help)),
        ),
        WhatsNewBatch(
            revision = 58,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_style"),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.SHOW_WHATS_NEW_HIGHLIGHTS),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_motion_play_24, R.string.island_animation_style_title, R.string.island_animation_style_help),
                WhatsNewNote(R.drawable.rounded_auto_awesome_24, R.string.whats_new_highlights_title, R.string.whats_new_highlights_desc),
            ),
        ),
        WhatsNewBatch(
            revision = 59,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_style"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_smooth_variant"),
            ),
            notes = listOf(WhatsNewNote(R.drawable.rounded_motion_play_24, R.string.island_animation_style_title, R.string.island_animation_style_help)),
        ),
        WhatsNewBatch(
            revision = 60,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_expand"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_collapse"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_appear"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_disappear"),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.SHOW_WHATS_NEW_HIGHLIGHTS),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_motion_play_24, R.string.island_animation_phases_title, R.string.island_animation_phases_note),
                WhatsNewNote(R.drawable.rounded_auto_awesome_24, R.string.whats_new_history_title, R.string.whats_new_history_note),
            ),
        ),
        WhatsNewBatch(
            revision = 61,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_expand"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_collapse"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_progressive_blur"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_motion_play_24, R.string.island_motion_update_title, R.string.island_motion_update_note),
            ),
        ),
        WhatsNewBatch(
            revision = 62,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID, "island_secondary_bubble"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID, "island_attachments"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_bubble_24, R.string.island_effects_update_title, R.string.island_effects_update_note),
            ),
        ),
        WhatsNewBatch(
            revision = 63,
            items = listOf(WhatsNewItem(SETTINGS, AppSettingsRegistry.TEMPERATURE_UNIT)),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_device_thermostat_24, R.string.temperature_unit_title, R.string.temperature_unit_note),
            ),
        ),
        WhatsNewBatch(
            revision = 64,
            items = listOf(WhatsNewItem(ISLAND, com.sameerasw.essentials.utils.ClockAppPreference.HIGHLIGHT)),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_alarm_24, R.string.island_clock_app_title, R.string.island_clock_app_note),
            ),
        ),
        WhatsNewBatch(
            revision = 65,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_styles"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_settings_24, R.string.island_source_configure_inactive_title, R.string.island_source_configure_inactive_note),
                WhatsNewNote(R.drawable.rounded_motion_play_24, R.string.island_animation_styles_title, R.string.island_animation_styles_note),
            ),
        ),
        WhatsNewBatch(
            revision = 66,
            items = listOf(WhatsNewItem(SETTINGS, AppSettingsRegistry.WHATS_NEW_SUMMARY)),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_school_24, R.string.welcome_update_title, R.string.welcome_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 67,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_icon_color_mode"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_themed_app_icons_title"),
                WhatsNewItem(ISLAND, "island_apps_section"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_palette_24, R.string.island_icon_colors_from_wallpaper, R.string.island_icon_colors_from_wallpaper_desc),
                WhatsNewNote(R.drawable.rounded_link_24, R.string.island_provider_pair_compat_update_title, R.string.island_provider_pair_compat_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 68,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID),
                WhatsNewItem(ISLAND, "island_entry_timer"),
                WhatsNewItem(ISLAND, "island_show_timers"),
                WhatsNewItem(ISLAND, "island_entry_live_updates"),
                WhatsNewItem(ISLAND, "island_notif_keep_progress"),
                WhatsNewItem(ISLAND, "island_entry_navigation"),
                WhatsNewItem(ISLAND, "island_show_navigation"),
                WhatsNewItem(ISLAND, "island_show_notifications"),
                WhatsNewItem(ISLAND, "island_apps_section"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_icon_color_mode"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_themed_app_icons_title"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_style"),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.WHATS_NEW_SUMMARY),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_timer_24, R.string.island_timer_update_title, R.string.island_timer_update_body),
                WhatsNewNote(R.drawable.rounded_downloading_24, R.string.island_transfer_update_title, R.string.island_transfer_update_body),
                WhatsNewNote(R.drawable.rounded_motion_play_24, R.string.island_interaction_update_title, R.string.island_interaction_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 69,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID),
                WhatsNewItem(ISLAND, "island_entry_nfc"),
                WhatsNewItem(ISLAND, "island_show_nfc"),
                WhatsNewItem(ISLAND, "island_entry_other_profile"),
                WhatsNewItem(ISLAND, "island_show_other_profile"),
                WhatsNewItem(ISLAND, "island_entry_google_sports"),
                WhatsNewItem(ISLAND, "island_show_google_sports"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_nfc_24, R.string.island_indicators_update_title, R.string.island_indicators_update_body),
                WhatsNewNote(R.drawable.rounded_sports_score_24, R.string.island_show_google_sports_title, R.string.island_sports_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 70,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID),
                WhatsNewItem(ISLAND, "island_entry_timer"),
                WhatsNewItem(ISLAND, "island_show_timers"),
                WhatsNewItem(ISLAND, "island_entry_time"),
                WhatsNewItem(ISLAND, "island_show_time_battery"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_animation_style"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_timer_24, R.string.island_clock_motion_update_title, R.string.island_clock_motion_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 71,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID),
                WhatsNewItem(ISLAND, "island_entry_nfc"),
                WhatsNewItem(ISLAND, "island_entry_conscious_gate"),
                WhatsNewItem(ISLAND, "island_entry_caffeinate"),
                WhatsNewItem(ISLAND, "island_entry_travel"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_nfc_24, R.string.island_source_interaction_fix_title, R.string.island_source_interaction_fix_body),
            ),
        ),
        WhatsNewBatch(
            revision = 72,
            items = listOf(
                WhatsNewItem(BUILDER),
                WhatsNewItem(BUILDER, BUILDER_OPTIONS),
                WhatsNewItem(BUILDER, "nesland_expanded_image_size"),
                WhatsNewItem(BUILDER, "nesland_brief_image_size"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_edit_note_24, R.string.island_creator_image_size_update_title, R.string.island_creator_image_size_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 73,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID),
                WhatsNewItem(ISLAND, "island_entry_nfc"),
                WhatsNewItem(ISLAND, NfcTap.KEY),
                WhatsNewItem(ISLAND, "island_entry_google_sports"),
                WhatsNewItem(ISLAND, "island_entry_timer"),
                WhatsNewItem(ISLAND, "island_entry_live_updates"),
                WhatsNewItem(ISLAND, "island_entry_time"),
                WhatsNewItem(ISLAND, "island_entry_other_profile"),
                WhatsNewItem(ISLAND, "island_entry_conscious_gate"),
                WhatsNewItem(ISLAND, "island_entry_travel"),
                WhatsNewItem(ISLAND, "island_entry_caffeinate"),
                WhatsNewItem(BUILDER),
                WhatsNewItem(BUILDER, BUILDER_OPTIONS),
                WhatsNewItem(BUILDER, "nesland_expanded_image_size"),
                WhatsNewItem(BUILDER, "nesland_brief_image_size"),
            ) + SportsOptions.keys.map { WhatsNewItem(ISLAND, it) },
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_nfc_24, R.string.nfc_options_note, R.string.nfc_options_body),
                WhatsNewNote(R.drawable.rounded_sports_score_24, R.string.sports_options_note, R.string.sports_options_body),
                WhatsNewNote(R.drawable.rounded_edit_note_24, R.string.island_audit_note, R.string.island_audit_body),
            ),
        ),
        WhatsNewBatch(
            revision = 74,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID,
                    pl.nes0x.nesland.learning.LEARN_SETTINGS_LINK),
                WhatsNewItem(ISLAND, "island_entry_google_sports"),
                WhatsNewItem(ISLAND, "island_entry_navigation"),
                WhatsNewItem(ISLAND, "island_entry_timer"),
                WhatsNewItem(ISLAND, "island_entry_live_updates"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_school_24, R.string.learn_sources_note, R.string.learn_sources_body),
            ),
        ),
        WhatsNewBatch(
            revision = 75,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID,
                    pl.nes0x.nesland.learning.LEARN_SETTINGS_LINK),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_school_24, R.string.learn_tracking_note, R.string.learn_tracking_body),
            ),
        ),
        WhatsNewBatch(
            revision = 76,
            items = listOf(
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
                WhatsNewItem(ISLAND, NfcTap.KEY),
                WhatsNewItem(ISLAND, "island_entry_alarm"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_monitor_heart_24, R.string.health_whats_new_title, R.string.health_whats_new_body),
            ),
        ),
        WhatsNewBatch(
            revision = 77,
            items = listOf(
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
                WhatsNewItem(ISLAND, "island_entry_alarm"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_alarm_24, R.string.health_alarm_profile_note, R.string.health_alarm_profile_body),
            ),
        ),
        WhatsNewBatch(
            revision = 78,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID,
                    pl.nes0x.nesland.learning.LEARN_SETTINGS_LINK),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_touch_app_24, R.string.learn_custom_options_note, R.string.learn_custom_options_body),
            ),
        ),
        WhatsNewBatch(
            revision = 79,
            items = listOf(
                WhatsNewItem(ISLAND, "island_entry_alarm"),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_alarm_24, R.string.health_alarm_refresh_note, R.string.health_alarm_refresh_body),
            ),
        ),
        WhatsNewBatch(
            revision = 80,
            items = listOf(WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID)),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_monitor_heart_24, R.string.health_central_note, R.string.health_central_body),
            ),
        ),
        WhatsNewBatch(
            revision = 81,
            items = listOf(
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID, AppSettingsRegistry.CRASH_REPORTS),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID, AppSettingsRegistry.BUG_REPORT),
                WhatsNewItem(ISLAND, "island_entry_alarm"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_monitor_heart_24, R.string.health_cleanup_note, R.string.health_cleanup_body),
                WhatsNewNote(R.drawable.rounded_alarm_24, R.string.health_alarm_stable_note, R.string.health_alarm_stable_body),
            ),
        ),
        WhatsNewBatch(
            revision = 82,
            items = listOf(
                WhatsNewItem(ISLAND, "island_entry_flashlight"),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_flashlight_on_24, R.string.health_flashlight_fallback_note, R.string.health_flashlight_fallback_body),
            ),
        ),
        WhatsNewBatch(
            revision = 83,
            items = listOf(
                WhatsNewItem(ISLAND, "island_entry_flashlight"),
                WhatsNewItem(ISLAND, FlashlightTap.KEY),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_flashlight_on_24, R.string.island_flashlight_tap_note, R.string.island_flashlight_tap_body),
                WhatsNewNote(R.drawable.rounded_monitor_heart_24, R.string.health_source_icons_note, R.string.health_source_icons_body),
            ),
        ),
        WhatsNewBatch(
            revision = 85,
            items = listOf(
                WhatsNewItem("Island media"),
                WhatsNewItem(ISLAND, "island_entry_media"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_music_note_24, R.string.media_source_sheet_note, R.string.media_source_sheet_body),
            ),
        ),
        WhatsNewBatch(
            revision = 86,
            items = listOf(
                WhatsNewItem(ISLAND, "island_entry_flashlight"),
                WhatsNewItem(ISLAND, FlashlightTap.KEY),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_flashlight_on_24, R.string.health_flashlight_privileged_off_note, R.string.health_flashlight_privileged_off_body),
            ),
        ),
        WhatsNewBatch(
            revision = 87,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID,
                    pl.nes0x.nesland.learning.LEARN_SETTINGS_LINK),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
                WhatsNewItem(ISLAND, "island_entry_alarm"),
                WhatsNewItem(ISLAND, "island_brief_show_alarm"),
                WhatsNewItem(ISLAND, "island_entry_flashlight"),
                WhatsNewItem(ISLAND, FlashlightTap.KEY),
                WhatsNewItem(ISLAND, "island_entry_nfc"),
                WhatsNewItem(ISLAND, NfcTap.KEY),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_school_24, R.string.learn_preview_note, R.string.learn_preview_body),
                WhatsNewNote(R.drawable.rounded_monitor_heart_24, R.string.health_reliability_note, R.string.health_reliability_body),
            ),
        ),
        WhatsNewBatch(
            revision = 88,
            items = listOf(
                WhatsNewItem("Statusbar icons", "island_hide_icons_title"),
                WhatsNewItem("Statusbar icons", "island_dynamic_hide_status_bar"),
                WhatsNewItem("Statusbar icons", "island_hide_status_bar_insets"),
                WhatsNewItem("Statusbar icons", "hide_system_icons"),
                WhatsNewItem("Statusbar icons", "hide_clock"),
                WhatsNewItem("Statusbar icons", "hide_notifications"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_icon_color_mode"),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_visibility_off_24, R.string.status_bar_wake_note, R.string.status_bar_wake_body),
                WhatsNewNote(R.drawable.rounded_palette_24, R.string.wallpaper_accent_note, R.string.wallpaper_accent_body),
            ),
        ),
        WhatsNewBatch(
            revision = 90,
            items = listOf(WhatsNewItem(ISLAND, "island_playground_mode")),
            notes = listOf(WhatsNewNote(R.drawable.rounded_science_24, R.string.playground_mode_title, R.string.playground_mode_note)),
        ),
        WhatsNewBatch(
            revision = 91,
            items = listOf(
                WhatsNewItem(ISLAND, "island_playground_mode"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_wallpaper_tone"),
                WhatsNewItem(ISLAND),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_science_24, R.string.playground_realistic_note, R.string.playground_realistic_body),
                WhatsNewNote(R.drawable.rounded_palette_24, R.string.island_wallpaper_tone_note, R.string.island_wallpaper_tone_note_body),
                WhatsNewNote(R.drawable.rounded_refresh_24, R.string.island_window_recovery_note, R.string.island_window_recovery_body),
            ),
        ),
        WhatsNewBatch(
            revision = 92,
            items = listOf(
                WhatsNewItem(ISLAND),
                WhatsNewItem(ISLAND, pl.nes0x.nesland.playground.IslandPlayground.SETTING),
                WhatsNewItem(ISLAND, "island_entry_network"),
                WhatsNewItem(ISLAND, "island_entry_devices"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID),
                WhatsNewItem(ISLAND, "island_entry_timer"),
                WhatsNewItem(ISLAND, "island_entry_alarm"),
                WhatsNewItem(ISLAND, "island_entry_google_sports"),
                WhatsNewItem(ISLAND, NfcTap.KEY),
                WhatsNewItem(ISLAND, FlashlightTap.KEY),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_science_24, R.string.playground_isolation_title, R.string.playground_isolation_body),
                WhatsNewNote(R.drawable.rounded_timer_24, R.string.island_countdown_note, R.string.island_countdown_body),
            ),
        ),
        WhatsNewBatch(
            revision = 93,
            items = listOf(
                WhatsNewItem(ISLAND),
                WhatsNewItem(ISLAND, pl.nes0x.nesland.playground.IslandPlayground.SETTING),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID,
                    pl.nes0x.nesland.learning.LEARN_SETTINGS_LINK),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_wallpaper_tone"),
                WhatsNewItem(ISLAND, "island_entry_alarm"),
                WhatsNewItem(ISLAND, "island_entry_timer"),
                WhatsNewItem(ISLAND, FlashlightTap.KEY),
                WhatsNewItem(ISLAND, NfcTap.KEY),
                WhatsNewItem(ISLAND, "island_entry_google_sports"),
                WhatsNewItem(INTEGRATIONS, "integrations_app_automation"),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.PERMISSIONS),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.COMPATIBILITY),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.BACKUP),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.TUTORIAL_REPLAY),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.SHOW_TOOLS),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.APP_NAVIGATION_SWIPE),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.BUILDER_STEP_SWIPE),
                WhatsNewItem(SETTINGS, AppSettingsRegistry.ESSENTIALS_IMPORT),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_search_24, R.string.island_language_note, R.string.island_language_body),
            ),
        ),
        WhatsNewBatch(
            revision = 94,
            items = listOf(WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID)) +
                com.sameerasw.essentials.ui.features.display.IslandVisualCategory.entries.map {
                    WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, it.key)
                },
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_palette_24, R.string.island_visual_categories_note, R.string.island_visual_categories_body),
            ),
        ),
        WhatsNewBatch(
            revision = 95,
            items = listOf(WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID)) +
                com.sameerasw.essentials.ui.features.display.IslandPlacementCategory.entries.map {
                    WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID, it.key)
                },
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_center_focus_strong_24, R.string.island_placement_categories_note, R.string.island_placement_categories_body),
            ),
        ),
        WhatsNewBatch(
            revision = 96,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_visibility"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID),
            ) + com.sameerasw.essentials.ui.features.display.IslandBriefCategory.entries.map {
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID, it.key)
            } + com.sameerasw.essentials.ui.features.display.IslandVisibilityCategory.entries.map {
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID, it.key)
            } + com.sameerasw.essentials.ui.features.display.IslandInteractionCategory.entries.map {
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID, it.key)
            } + com.sameerasw.essentials.ui.features.display.IslandHapticsCategory.entries.map {
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID, it.key)
            },
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_widgets_24, R.string.island_settings_category_update_note, R.string.island_settings_category_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 97,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID),
            ) + com.sameerasw.essentials.ui.features.display.IslandVisualCategory.entries
                .filter { it.presentation == pl.nes0x.nesland.ui.design.SettingsCategoryPresentation.Page }
                .map { WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, it.key) } +
                com.sameerasw.essentials.ui.features.display.IslandBriefCategory.entries
                    .filter { it.presentation == pl.nes0x.nesland.ui.design.SettingsCategoryPresentation.Page }
                    .map { WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID, it.key) } +
                com.sameerasw.essentials.ui.features.display.IslandInteractionCategory.entries
                    .filter { it.presentation == pl.nes0x.nesland.ui.design.SettingsCategoryPresentation.Page }
                    .map { WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID, it.key) } +
                com.sameerasw.essentials.ui.features.display.IslandHapticsCategory.entries
                    .filter { it.presentation == pl.nes0x.nesland.ui.design.SettingsCategoryPresentation.Page }
                    .map { WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID, it.key) },
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_widgets_24, R.string.island_settings_category_page_note, R.string.island_settings_category_page_body),
            ),
        ),
        WhatsNewBatch(
            revision = 98,
            items = listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_widgets_24, R.string.settings_category_master_note, R.string.settings_category_master_body),
            ),
        ),
        WhatsNewBatch(
            revision = 99,
            items = listOf(WhatsNewItem(ISLAND, "island_playground_mode"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_icon_color_mode"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_wallpaper_tone"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID)),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_science_24, R.string.playground_apply_note, R.string.playground_apply_note_body),
                WhatsNewNote(R.drawable.rounded_palette_24, R.string.playground_color_note, R.string.playground_color_note_body),
                WhatsNewNote(R.drawable.rounded_help_24, R.string.settings_help_update_note, R.string.settings_help_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 100,
            items = listOf(WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_DURATION_FEATURE_ID)) +
                com.sameerasw.essentials.ui.features.display.IslandTimingCategory.entries.map {
                    WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_DURATION_FEATURE_ID, it.key)
                },
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_timer_24, R.string.island_timing_category_update_note, R.string.island_timing_category_update_body),
            ),
        ),
        // 1.2.0 user-facing release rollup. Preserve detailed historical highlight batches.
        WhatsNewBatch(
            revision = 101,
            items = emptyList(),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_school_24, R.string.release_120_learn_title, R.string.release_120_learn_body),
                WhatsNewNote(R.drawable.rounded_science_24, R.string.release_120_playground_title, R.string.release_120_playground_body),
                WhatsNewNote(R.drawable.rounded_monitor_heart_24, R.string.release_120_diagnostics_title, R.string.release_120_diagnostics_body),
                WhatsNewNote(R.drawable.rounded_widgets_24, R.string.release_120_settings_title, R.string.release_120_settings_body),
                WhatsNewNote(R.drawable.rounded_palette_24, R.string.release_120_colors_title, R.string.release_120_colors_body),
                WhatsNewNote(R.drawable.rounded_timer_24, R.string.release_120_sources_title, R.string.release_120_sources_body),
                WhatsNewNote(R.drawable.rounded_refresh_24, R.string.release_120_reliability_title, R.string.release_120_reliability_body),
            ),
        ),
        WhatsNewBatch(
            revision = 102,
            items = listOf(
                WhatsNewItem(ISLAND, pl.nes0x.nesland.playground.IslandPlayground.SETTING),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID,
                    pl.nes0x.nesland.learning.LEARN_SETTINGS_LINK),
                WhatsNewItem(ISLAND, "island_entry_alarm"),
                WhatsNewItem(ISLAND, "island_brief_show_alarm"),
                WhatsNewItem(ISLAND, "island_entry_flashlight"),
                WhatsNewItem(ISLAND, FlashlightTap.KEY),
                WhatsNewItem(ISLAND, "island_entry_nfc"),
                WhatsNewItem(ISLAND, NfcTap.KEY),
                WhatsNewItem(ISLAND, "island_entry_starlink"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID, "island_show_when"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_icon_material_you_title"),
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_refresh_24, R.string.release_120_reliability_title, R.string.release_120_refresh_body),
            ),
        ),
        WhatsNewBatch(
            revision = 103,
            items = com.sameerasw.essentials.ui.features.display.IslandPlacementCategory.entries.flatMap { category ->
                category.settings.filterNot { it.targetSettingHighlightKey in setOf("island_camera_position", "island_use_auto_detect", "island_camera_gap_enabled",
                    "island_bond_edge", "island_always_bond", "island_bond_keep_gap") }.map {
                    WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID, it.targetSettingHighlightKey)
                } + WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID, category.key)
            } + listOf(
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID, "island_font_scale"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, "island_entry_battery"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, "island_entry_devices"),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, com.sameerasw.essentials.ui.features.display.sheets.PHONE_BATTERY_VISIBILITY_LINK),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, com.sameerasw.essentials.ui.features.display.sheets.PHONE_BATTERY_ALERT_LINK),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, com.sameerasw.essentials.ui.features.display.sheets.PHONE_BATTERY_LEVEL_LINK),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, com.sameerasw.essentials.ui.features.display.sheets.DEVICE_BATTERY_VISIBILITY_LINK),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, com.sameerasw.essentials.ui.features.display.sheets.DEVICE_BATTERY_LEVEL_LINK),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_center_focus_strong_24, R.string.alignment_precision_note, R.string.alignment_precision_note_body),
                WhatsNewNote(R.drawable.rounded_battery_alert_24, R.string.battery_visibility_note, R.string.battery_visibility_note_body),
            ),
        ),
        WhatsNewBatch(
            revision = 104,
            items = listOf(
                WhatsNewItem(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID),
                WhatsNewItem(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID,
                    com.sameerasw.essentials.ui.features.display.ISLAND_PROVIDERS_LINK),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_warning_24, R.string.health_provider_note_title, R.string.health_provider_note_body),
            ),
        ),
    )

    val latestRevision: Int get() = batches.maxOfOrNull { it.revision } ?: 0

    // An evergreen introduction to Nesland, independent of historical release notes.
    val launchSummary: List<WhatsNewNote> = listOf(
        WhatsNewNote(R.drawable.rounded_palette_24, R.string.welcome_customization_title, R.string.welcome_customization_body),
        WhatsNewNote(R.drawable.rounded_motion_play_24, R.string.welcome_motion_title, R.string.welcome_motion_body),
        WhatsNewNote(R.drawable.rounded_notifications_24, R.string.welcome_notifications_title, R.string.welcome_notifications_body),
        WhatsNewNote(R.drawable.rounded_edit_note_24, R.string.launch_creator_title, R.string.welcome_creator_body),
        WhatsNewNote(R.drawable.rounded_filter_alt_24, R.string.launch_rules_title, R.string.welcome_rules_body),
        WhatsNewNote(R.drawable.rounded_hub_24, R.string.launch_automation_title, R.string.launch_automation_body),
        WhatsNewNote(R.drawable.rounded_calendar_clock_24, R.string.welcome_overview_title, R.string.welcome_overview_body),
        WhatsNewNote(R.drawable.rounded_settings_accessibility_24, R.string.welcome_compatibility_title, R.string.welcome_compatibility_body),
        WhatsNewNote(KitR.drawable.rounded_translate_24, R.string.welcome_languages_title, R.string.welcome_languages_body),
        WhatsNewNote(R.drawable.rounded_download_24, R.string.welcome_feature_migration_title, R.string.welcome_feature_migration_body),
    )

    // Version 1.1.0 ended at revision 73. The curated 1.2.0 rollup covers revisions
    // 74 through 100. Start the next release with its own rollup; later unread development
    // notes remain visible until the next rollup. Do not mix historical release notes
    // or individual highlight registrations into the current-version sheet.
    private const val CURRENT_RELEASE_SUMMARY_REVISION = 101

    // Keep the curated topic order when a later batch updates an existing topic.
    val latestSummary: List<WhatsNewNote> by lazy {
        val topics = linkedMapOf<Int, WhatsNewNote>()
        batches.filter { it.revision >= CURRENT_RELEASE_SUMMARY_REVISION }
            .forEach { batch -> batch.notes.forEach { topics[it.title] = it } }
        topics.values.toList()
    }

    internal fun releaseSummaryForUpdate(readThrough: Int): List<WhatsNewNote> =
        if (readThrough >= CURRENT_RELEASE_SUMMARY_REVISION) summaryForUpdate(readThrough) else latestSummary

    internal fun latestNotes(batches: List<WhatsNewBatch>): List<WhatsNewNote> =
        batches.filter { it.notes.isNotEmpty() }.maxByOrNull { it.revision }?.notes.orEmpty()

    /** A version-only rebuild must not replay old notes. */
    internal fun summaryForUpdate(
        readThrough: Int,
        batches: List<WhatsNewBatch> = this.batches,
    ): List<WhatsNewNote> = batches.asReversed()
        .filter { it.revision > readThrough }
        .flatMap { it.notes }
        .distinctBy { it.title }

    private val featureParents by lazy {
        FeatureRegistry.ALL_FEATURES.associate { it.id to it.parentFeatureId } + pseudoParents
    }

    // Legacy batches registered some settings at the Island/Settings parent. Resolve the real
    // owning page using the same index as search, without altering acknowledged revision history.
    private val settingOwners: Map<String, Set<String>> by lazy {
        val entries = FeatureRegistry.ALL_FEATURES.flatMap { feature ->
            feature.searchableSettings.map { setting -> setting.targetSettingHighlightKey to feature.id }
        } + AppSettingsRegistry.ALL.map { it.key to SETTINGS }
        entries.groupBy({ it.first }, { it.second }).mapValues { (_, owners) -> owners.toSet() }
    }

    private fun lineage(feature: String, hierarchy: Map<String, String?>): Set<String> = buildSet {
        var current: String? = feature
        while (current != null && add(current)) current = hierarchy[current]
    }

    internal fun highlightsAfter(
        acknowledgedThrough: Int,
        batches: List<WhatsNewBatch> = this.batches,
        parents: Map<String, String?>? = null,
        owners: Map<String, Set<String>>? = null,
    ): WhatsNewHighlights {
        val items = batches.filter { it.revision > acknowledgedThrough }.flatMap { it.items }
        if (items.isEmpty()) return WhatsNewHighlights()
        val hierarchy = parents ?: featureParents
        val indexed = owners ?: if (parents == null) settingOwners else emptyMap()
        val resolved = items.flatMap { item ->
            val key = item.settingKey
            val relatedOwners = if (key == null) emptySet() else indexed[key].orEmpty().filterTo(linkedSetOf()) { owner ->
                item.featureId in lineage(owner, hierarchy) || owner in lineage(item.featureId, hierarchy)
            }
            // Prefer the deepest known owning page instead of marking every sibling via a broad ancestor.
            if (relatedOwners.isEmpty()) listOf(item) else relatedOwners.filter { owner ->
                relatedOwners.none { other -> other != owner && owner in lineage(other, hierarchy) }
            }.map { owner -> WhatsNewItem(owner, key) }
        }
        val features = resolved.flatMap { lineage(it.featureId, hierarchy) }.toSet()
        val settings = resolved.mapNotNull { item -> item.settingKey?.let { item.featureId to it } }.toSet()
        return WhatsNewHighlights(features, settings)
    }

    // A detail sheet can inherit the exact key from its parent, and a parent page can show
    // the same control inline. An unrelated sibling with a similarly named field must not glow.
    internal fun matchesSetting(
        highlights: WhatsNewHighlights, featureId: String, key: String,
        parents: Map<String, String?>? = null,
    ): Boolean {
        val hierarchy = parents ?: featureParents
        val scopeLineage = lineage(featureId, hierarchy)
        return highlights.settings.any { (registered, setting) ->
            key == setting && (registered in scopeLineage || featureId in lineage(registered, hierarchy))
        }
    }
}
