/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Registries
 * File: AppSettingsRegistry.kt
 * Description: Keys for rows in the app's own Settings tab, used by search, deep links and highlighting.
 */

package com.sameerasw.essentials.domain.registry

import pl.nes0x.islandkit.cards.ui.R as KitR
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import pl.nes0x.nesland.R

data class AppSetting(
    val key: String,
    @StringRes val title: Int,
    @DrawableRes val iconRes: Int,
    @StringRes val description: Int? = null,
)

object AppSettingsRegistry {
    const val FEATURE_KEY = "App settings"

    const val AUTO_CHECK_UPDATES = "auto_check_updates"
    const val UPDATE_NOTIFICATIONS = "update_notifications"
    const val CHECK_FOR_UPDATES = "check_for_updates"
    const val APP_COLOR = "app_color"
    const val SYSTEM_FONT = "system_font"
    const val PITCH_BLACK_THEME = "pitch_black_theme"
    const val SHOW_TOOLS = "show_tools"
    const val APP_NAVIGATION_SWIPE = "swipe_tabs"
    const val BUILDER_STEP_SWIPE = "builder_step_swipe"
    const val VISUAL_PRESETS = "visual_presets"
    const val REDUCED_VISUAL_COST = "reduced_visual_cost"
    const val ADAPTIVE_VISUAL_QUALITY = "adaptive_visual_quality"
    const val MARQUEE_SPEED = "marquee_speed"
    const val LANGUAGE = "language"
    const val TEMPERATURE_UNIT = com.sameerasw.essentials.utils.TemperatureUnit.KEY
    const val TRANSLATION = "translation"
    const val PERMISSIONS = "permissions"
    const val COMPATIBILITY = "compatibility_mode"
    const val HIDDEN_DEBUGGING = "hidden_debugging"
    const val USAGE_ACCESS = "usage_access"
    const val BACKUP = "backup"
    const val BACKUP_PRESETS = "backup_presets"
    const val BACKUP_EXPORT = "backup_export"
    const val BACKUP_IMPORT = "backup_import"
    const val BACKUP_PERSONAL_CONFIG = "backup_personal_config"
    const val BACKUP_IMPORT_PERSONAL_CONFIG = "backup_import_personal_config"
    const val RESTART_SYSTEMUI = "restart_systemui"
    const val HELP_GUIDE = "help_guide"
    const val TUTORIAL_REPLAY = "tutorial_replay"
    const val CLEAR_WHATS_NEW = "clear_whats_new"
    const val SHOW_WHATS_NEW_HIGHLIGHTS = "show_whats_new_highlights"
    const val WHATS_NEW_SUMMARY = "whats_new_summary"
    const val ESSENTIALS_IMPORT = "essentials_import"
    const val BUG_REPORT = "bug_report"
    const val CRASH_REPORTS = "crash_reports"
    const val PRIVILEGED_MODE = "privileged_mode"
    const val API = "api_settings"
    const val PERMISSION_PREFIX = "permission_"

    const val GUIDE_ISLAND = "guide_island"
    const val GUIDE_BUILDER = "guide_builder"
    const val GUIDE_API = "guide_api"
    const val GUIDE_PERMISSIONS = "guide_perms"

    val ALL =
        listOf(
            AppSetting(HELP_GUIDE, R.string.label_help_guide, R.drawable.rounded_help_24),
            AppSetting(TUTORIAL_REPLAY, R.string.settings_tutorial_replay, R.drawable.rounded_school_24, R.string.settings_tutorial_replay_desc),
            AppSetting(BUG_REPORT, R.string.ns_settings_bug_report, R.drawable.rounded_bug_report_24),
            AppSetting(CRASH_REPORTS, R.string.crash_reports_title, R.drawable.rounded_description_24),
            AppSetting(APP_COLOR, R.string.setting_app_color_title, R.drawable.rounded_palette_24),
            AppSetting(LANGUAGE, R.string.label_app_language, KitR.drawable.rounded_language_24),
            AppSetting(TEMPERATURE_UNIT, R.string.temperature_unit_title, R.drawable.rounded_device_thermostat_24, R.string.temperature_unit_note),
            AppSetting(TRANSLATION, KitR.string.local_translation_title, KitR.drawable.rounded_translate_24, KitR.string.local_translation_summary),
            AppSetting(SYSTEM_FONT, R.string.setting_use_system_font_title, R.drawable.rounded_format_size_24),
            AppSetting(PITCH_BLACK_THEME, R.string.setting_pitch_black_theme_title, R.drawable.rounded_invert_colors_24),
            AppSetting(SHOW_TOOLS, R.string.setting_show_tools_title, R.drawable.rounded_handyman_24, R.string.setting_show_tools_desc),
            AppSetting(APP_NAVIGATION_SWIPE, R.string.setting_app_navigation_swipe_title, R.drawable.rounded_swipe_right_alt_24, R.string.setting_app_navigation_swipe_desc),
            AppSetting(BUILDER_STEP_SWIPE, R.string.setting_builder_step_swipe_title, R.drawable.rounded_compare_arrows_24, R.string.setting_builder_step_swipe_desc),
            AppSetting(REDUCED_VISUAL_COST, R.string.label_reduced_visual_cost, R.drawable.rounded_settings_motion_mode_24),
            AppSetting(MARQUEE_SPEED, R.string.label_marquee_speed, R.drawable.rounded_speed_24),
            AppSetting(AUTO_CHECK_UPDATES, R.string.label_auto_check_updates, R.drawable.rounded_mobile_check_24, R.string.desc_auto_check_updates),
            AppSetting(UPDATE_NOTIFICATIONS, R.string.label_notify_new_updates, R.drawable.rounded_notifications_unread_24),
            AppSetting(WHATS_NEW_SUMMARY, R.string.whats_new_summary_title, R.drawable.rounded_auto_awesome_24, R.string.whats_new_summary_setting_desc),
            AppSetting(SHOW_WHATS_NEW_HIGHLIGHTS, R.string.whats_new_highlights_title, R.drawable.rounded_auto_awesome_24, R.string.whats_new_highlights_desc),
            AppSetting(CLEAR_WHATS_NEW, R.string.whats_new_clear_title, R.drawable.rounded_celebration_24, R.string.whats_new_clear_summary),
            AppSetting(CHECK_FOR_UPDATES, R.string.action_check_for_updates, R.drawable.rounded_mobile_arrow_down_24),
            AppSetting(COMPATIBILITY, R.string.compatibility_title, R.drawable.rounded_shield_lock_24, R.string.compatibility_summary),
            AppSetting(PERMISSIONS, R.string.settings_section_permissions, R.drawable.rounded_shield_24),
            AppSetting(PRIVILEGED_MODE, R.string.ns_settings_privileged_mode, R.drawable.rounded_admin_panel_settings_24),
            AppSetting(API, R.string.ns_settings_advanced, R.drawable.rounded_extension_24),
            AppSetting(HIDDEN_DEBUGGING, R.string.setting_hidden_debugging_title, R.drawable.rounded_adb_24),
            AppSetting(USAGE_ACCESS, R.string.setting_use_usage_access_title, R.drawable.rounded_data_usage_24, R.string.setting_use_usage_access_desc),
            AppSetting(BACKUP, R.string.ns_settings_backup, R.drawable.rounded_download_24),
            AppSetting(BACKUP_PRESETS, R.string.preset_catalog_title, R.drawable.rounded_auto_awesome_24, R.string.preset_catalog_summary),
            AppSetting(BACKUP_EXPORT, R.string.backup_save_title, R.drawable.rounded_vertical_align_top_24, R.string.backup_save_summary),
            AppSetting(BACKUP_IMPORT, R.string.backup_load_title, R.drawable.rounded_vertical_align_bottom_24, R.string.backup_load_summary),
            AppSetting(RESTART_SYSTEMUI, R.string.action_restart_systemui, R.drawable.rounded_refresh_24),
        )

    /** Old copied links remain valid after consolidating the backup rows. */
    fun canonicalBackupKey(key: String?): String? = when (key) {
        BACKUP_PERSONAL_CONFIG -> BACKUP_EXPORT
        BACKUP_IMPORT_PERSONAL_CONFIG, ESSENTIALS_IMPORT -> BACKUP_IMPORT
        else -> key
    }

    fun find(key: String?): AppSetting? = ALL.find { it.key == canonicalBackupKey(key) }
}
