/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Registries
 * File: FeatureRegistry.kt
 * Description: Central registry defining all app features, categories, permission requirements, and toggles.
 */

package com.sameerasw.essentials.domain.registry

import com.sameerasw.essentials.domain.model.FinalWindow
import com.sameerasw.essentials.domain.model.NfcTap
import com.sameerasw.essentials.domain.model.FlashlightTap
import com.sameerasw.essentials.domain.model.ScoreField
import com.sameerasw.essentials.domain.model.SportsOptions
import com.sameerasw.essentials.domain.model.SportsTap
import com.sameerasw.essentials.domain.StatusBarIconBlacklistPolicy
import com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_DURATION_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_MEDIA_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_NOTIFICATIONS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sameerasw.essentials.EssentialsApp
import com.sameerasw.essentials.FeatureSettingsActivity
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.controller.CaffeinateController
import com.sameerasw.essentials.domain.model.Feature
import com.sameerasw.essentials.domain.model.SearchSetting
import com.sameerasw.essentials.liveupdates.LiveUpdatesNotifier
import com.sameerasw.essentials.ui.features.consciousgate.CONSCIOUS_GATE_FEATURE_ID
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.viewmodels.MainViewModel

object FeatureRegistry {
    private fun shellPermissionKey(): String =
        if (ShellUtils.isRootEnabled(EssentialsApp.context)) "ROOT" else "SHIZUKU"

    fun getFilteredFeatures(
        context: Context,
        includeUnsupported: Boolean,
        includeLegacy: Boolean = true,
    ): List<Feature> {
        val featureMap = ALL_FEATURES.associateBy { it.id }
        val supportCache = mutableMapOf<String, Boolean>()

        fun isVisible(feature: Feature): Boolean {
            supportCache[feature.id]?.let { return it }
            val supported = includeUnsupported || feature.isDeviceSupported(context)
            val visible =
                supported &&
                    (includeLegacy || !feature.isLegacy) &&
                    (
                        feature.parentFeatureId?.let { parentId ->
                            featureMap[parentId]?.let { parent -> isVisible(parent) } ?: true
                        } ?: true
                    )

            supportCache[feature.id] = visible
            return visible
        }

        return ALL_FEATURES.filter { isVisible(it) }
    }
    val ALL_FEATURES =
        listOf(
            // Sound Group Children
            object : Feature(
                id = "Notifications",
                title = R.string.feat_notifications_alerts_title,
                iconRes = R.drawable.rounded_notification_sound_24,
                category = R.string.cat_system,
                description = R.string.feat_notifications_alerts_desc,
                showToggle = false,
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = "Input",
                title = R.string.feat_input_actions_title,
                iconRes = R.drawable.rounded_mobile_hand_24,
                category = R.string.cat_interaction,
                description = R.string.feat_input_actions_desc,
                showToggle = false,
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = "Display",
                title = R.string.feat_display_visuals_title,
                iconRes = R.drawable.rounded_mobile_layout_24,
                category = R.string.cat_interface,
                description = R.string.feat_display_visuals_desc,
                showToggle = false,
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = "Statusbar icons",
                title = R.string.status_bar_settings_title,
                iconRes = R.drawable.rounded_signal_cellular_alt_24, // Use requested icon
                category = R.string.cat_system,
                description = R.string.feat_statusbar_icons_desc,
                aboutDescription = R.string.about_desc_statusbar_icons,
                permissionKeys = listOf("WRITE_SECURE_SETTINGS", "WRITE_SETTINGS"),
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.search_smart_wifi_title,
                            R.string.search_smart_wifi_desc,
                            "smart_wifi",
                            R.array.keywords_network_visibility,
                        ),
                        SearchSetting(
                            R.string.search_smart_data_title,
                            R.string.search_smart_data_desc,
                            "smart_data",
                            R.array.keywords_network_visibility,
                        ),
                        SearchSetting(
                            R.string.search_reset_icons_title,
                            R.string.search_reset_icons_desc,
                            "reset_icons",
                            R.array.keywords_restore_default,
                        ),
                        SearchSetting(
                            R.string.search_clock_seconds_title,
                            R.string.search_clock_seconds_desc,
                            "clock_seconds",
                        ),
                        SearchSetting(
                            R.string.search_battery_percentage_title,
                            R.string.search_battery_percentage_desc,
                            "battery_percentage",
                        ),
                        SearchSetting(
                            R.string.search_privacy_chip_title,
                            R.string.search_privacy_chip_desc,
                            "privacy_chip",
                        ),
                        SearchSetting(
                            R.string.island_statusbar_aware_width_title,
                            R.string.island_section_statusbar,
                            "island_statusbar_aware_width",
                        ),
                        SearchSetting(
                            R.string.island_statusbar_ignore_notifications_title,
                            R.string.island_section_statusbar,
                            "island_statusbar_ignore_notifications",
                        ),
                        SearchSetting(
                            R.string.island_hide_status_bar_title,
                            R.string.island_section_statusbar,
                            "island_hide_status_bar_insets",
                        ),
                        SearchSetting(
                            R.string.island_hide_live_updates_title,
                            R.string.island_section_statusbar,
                            "island_hide_live_updates",
                        ),
                        SearchSetting(
                            R.string.island_hide_icons_title,
                            R.string.island_section_statusbar,
                            "island_hide_icons_title",
                        ),
                        SearchSetting(
                            R.string.island_dynamic_hide_status_bar_title,
                            R.string.island_section_statusbar,
                            "island_dynamic_hide_status_bar",
                        ),
                    ) + if (StatusBarIconBlacklistPolicy.isMotorolaManufacturer(Build.MANUFACTURER)) {
                        listOf(
                            SearchSetting(
                                R.string.icon_motorola_ims,
                                R.string.icon_motorola_ims_desc,
                                "motorola_ims",
                            ),
                        )
                    } else {
                        emptyList()
                    },
                showToggle = true,
                parentFeatureId = "Display",
            ) {
                override fun isEnabled(viewModel: MainViewModel) = viewModel.isStatusBarIconControlEnabled.value

                override fun isToggleEnabled(
                    viewModel: MainViewModel,
                    context: Context,
                ) = viewModel.isWriteSecureSettingsEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) = viewModel.setStatusBarIconControlEnabled(enabled, context)
            },
            object : Feature(
                id = "Island",
                title = R.string.island_title,
                iconRes = R.drawable.rounded_upcoming_24,
                category = R.string.cat_interface,
                description = R.string.island_desc,
                aboutDescription = R.string.about_desc_island,
                permissionKeys = listOf("ACCESSIBILITY", "NOTIFICATION_LISTENER"),
                optionalPermissionKeys =
                    listOf(
                        "READ_PHONE_STATE",
                        "ANSWER_PHONE_CALLS",
                        "READ_CONTACTS",
                        "READ_CALENDAR",
                        "BLUETOOTH_CONNECT",
                        "BLUETOOTH_SCAN",
                        "USAGE_STATS",
                        "SENSITIVE_NOTIFICATIONS",
                        "WRITE_SECURE_SETTINGS",
                        "NOTIFICATION_POLICY",
                    ),
                hasMoreSettings = true,
                showToggle = true,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.island_show_time_title,
                            R.string.island_show_time_title,
                            "island_show_time_battery",
                        ),
                        SearchSetting(
                            R.string.island_time_tap_opens_clock_title,
                            R.string.island_show_time_title,
                            "island_time_options_island_time_tap_opens_clock_title",
                        ),
                        SearchSetting(
                            R.string.island_clock_app_title,
                            R.string.island_show_time_title,
                            com.sameerasw.essentials.utils.ClockAppPreference.HIGHLIGHT,
                        ),
                        SearchSetting(
                            R.string.island_show_battery_title,
                            R.string.island_battery_style_title,
                            "island_show_battery",
                            R.array.keywords_battery,
                        ),
                        SearchSetting(
                            R.string.island_show_timers_title,
                            R.string.island_timers_source_desc,
                            "island_show_timers",
                        ),
                        SearchSetting(
                            R.string.island_timers_show_screen_recorder_title,
                            R.string.island_timers_source_desc,
                            "island_timer_options_island_timers_show_screen_recorder_title",
                        ),
                        SearchSetting(
                            R.string.island_show_navigation_title,
                            R.string.island_navigation_desc,
                            "island_show_navigation",
                        ),
                        SearchSetting(
                            R.string.island_show_nfc_title,
                            R.string.island_nfc_desc,
                            "island_show_nfc",
                        ),
                        SearchSetting(
                            R.string.island_show_other_profile_title,
                            R.string.island_other_profile_desc,
                            "island_show_other_profile",
                        ),
                        SearchSetting(
                            R.string.island_show_google_sports_title,
                            R.string.island_google_sports_desc,
                            "island_show_google_sports",
                        ),
                        SearchSetting(R.string.nfc_tap, R.string.nfc_access_help, NfcTap.KEY),
                        SearchSetting(R.string.island_flashlight_tap, R.string.island_flashlight_tap_help, FlashlightTap.KEY),
                        SearchSetting(R.string.sports_filter, R.string.sports_filter_help, SportsOptions.FILTER),
                        SearchSetting(R.string.sports_finished, R.string.sports_finished_help, SportsOptions.FINISHED),
                        SearchSetting(R.string.sports_duration, R.string.sports_finished_help, FinalWindow.KEY),
                        SearchSetting(R.string.sports_tap, R.string.sports_tap_help, SportsTap.KEY),
                        *ScoreField.entries.map { SearchSetting(it.label, R.string.island_show_google_sports_title, it.key) }.toTypedArray(),
                        SearchSetting(
                            R.string.island_show_hotspot_title,
                            R.string.island_hotspot_desc,
                            "island_show_hotspot",
                        ),
                        SearchSetting(
                            R.string.island_show_device_state_title,
                            R.string.island_device_state_desc,
                            "island_show_device_state",
                        ),
                        SearchSetting(
                            R.string.island_show_starlink_title,
                            R.string.island_starlink_desc,
                            "island_show_starlink",
                        ),
                        SearchSetting(
                            R.string.feat_caffeinate_title,
                            R.string.caffeinate_notification_desc,
                            "island_show_caffeinate",
                        ),
                        SearchSetting(
                            R.string.feat_location_reached_title,
                            R.string.island_travel_pause,
                            "island_show_travel",
                        ),
                        SearchSetting(
                            R.string.island_show_alarm_title,
                            R.string.island_alarm_window_title,
                            "island_show_alarm",
                        ),
                        SearchSetting(
                            R.string.island_alarm_show_remaining_title,
                            R.string.island_show_alarm_title,
                            "island_alarm_options_island_alarm_show_remaining_title",
                        ),
                        SearchSetting(
                            R.string.island_show_sound_mode_title,
                            R.string.island_sound_mode_vibrate,
                            "island_show_sound_mode",
                        ),
                        SearchSetting(
                            R.string.island_progress_notifications_title,
                            R.string.island_progress_notifications_desc,
                            "island_notif_keep_progress",
                        ),
                        SearchSetting(
                            R.string.island_show_devices_title,
                            R.string.island_devices_connected,
                            "island_show_devices",
                        ),
                        SearchSetting(
                            R.string.island_show_network_title,
                            R.string.island_network_connected_to,
                            "island_show_network",
                        ),
                        SearchSetting(
                            R.string.island_notification_source_title,
                            R.string.island_notification_options_title,
                            "island_show_notifications",
                        ),
                        SearchSetting(
                            R.string.island_show_calls_title,
                            R.string.island_call_incoming,
                            "island_show_calls",
                        ),
                        SearchSetting(
                            R.string.island_show_on_update_title,
                            R.string.island_providers_title,
                            "island_provider_show_on_update",
                        ),
                    ),
                parentFeatureId = "Display",
                contributors = listOf("Slayemus"),
                creditsLabel = R.string.label_feature_designed_by,
            ) {
                override fun isEnabled(viewModel: MainViewModel) = viewModel.isIslandEnabled.value

                override fun isToggleEnabled(
                    viewModel: MainViewModel,
                    context: Context,
                ) = viewModel.isAccessibilityEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) = viewModel.setIslandEnabled(enabled)
            },
            object : Feature(
                id = pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID,
                title = R.string.health_title,
                iconRes = R.drawable.rounded_monitor_heart_24,
                category = R.string.cat_interface,
                description = R.string.health_description,
                searchableSettings = listOf(
                    SearchSetting(R.string.crash_reports_title, R.string.health_crash_report_desc, AppSettingsRegistry.CRASH_REPORTS),
                    SearchSetting(R.string.ns_settings_bug_report, R.string.health_report_bug_desc, AppSettingsRegistry.BUG_REPORT),
                ),
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true
                override fun onToggle(viewModel: MainViewModel, context: Context, enabled: Boolean) {}
            },
            object : Feature(
                id = pl.nes0x.nesland.ui.playground.ISLAND_PLAYGROUND_FEATURE_ID,
                title = R.string.playground_title,
                iconRes = R.drawable.rounded_science_24,
                category = R.string.cat_interface,
                description = R.string.playground_description,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true
                override fun onToggle(viewModel: MainViewModel, context: Context, enabled: Boolean) {}
            },
            object : Feature(
                id = ISLAND_ELEMENTS_FEATURE_ID,
                title = R.string.island_sources_title,
                iconRes = R.drawable.rounded_widgets_24,
                category = R.string.cat_interface,
                description = R.string.island_tab_elements_hint,
                searchableSettings = listOf(
                    SearchSetting(
                        R.string.island_rule_sources_title,
                        R.string.island_rule_sources_summary,
                        com.sameerasw.essentials.ui.navigation.ISLAND_SOURCE_SETTINGS_SEARCH,
                    ),
                    SearchSetting(
                        R.string.learn_sources_title,
                        R.string.learn_sources_desc,
                        pl.nes0x.nesland.learning.LEARN_SETTINGS_LINK,
                    ),
                    SearchSetting(
                        R.string.island_source_bulk_title,
                        R.string.island_source_bulk_description,
                        com.sameerasw.essentials.ui.navigation.ISLAND_SOURCE_BULK_SEARCH,
                    ),
                ),
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
            ) {
                override fun isEnabled(viewModel: MainViewModel) = viewModel.isIslandEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_PLACEMENT_FEATURE_ID,
                title = R.string.island_section_placement,
                iconRes = R.drawable.rounded_center_focus_strong_24,
                category = R.string.cat_interface,
                description = R.string.island_settings_placement_summary,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.island_max_width_title,
                            R.string.island_max_width_desc,
                            "island_max_width",
                        ),
                        SearchSetting(
                            R.string.island_peek_width_title,
                            R.string.island_section_placement,
                            "island_peek_width",
                        ),
                        SearchSetting(
                            R.string.island_camera_position_title,
                            R.string.island_camera_position_center,
                            "island_camera_position",
                        ),
                        SearchSetting(
                            R.string.island_expanded_scale_title,
                            R.string.island_expanded_scale_desc,
                            "island_expanded_scale",
                        ),
                        SearchSetting(
                            R.string.island_carousel_scale_title,
                            R.string.island_carousel_scale_title,
                            "island_carousel_scale",
                        ),
                    ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_VISUALS_FEATURE_ID,
                title = R.string.island_section_visuals,
                iconRes = R.drawable.rounded_palette_24,
                category = R.string.cat_interface,
                description = R.string.island_settings_visuals_summary,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.island_balance_compact_title,
                            R.string.island_section_visuals,
                            "island_balance_compact",
                        ),
                        SearchSetting(
                            R.string.island_persistent_order_title,
                            R.string.island_section_visuals,
                            "island_persistent_order",
                        ),
                        SearchSetting(
                            R.string.island_other_pulse_title,
                            R.string.island_other_pulse_description,
                            "island_pulse_shadow_on_notification",
                        ),
                        SearchSetting(R.string.island_section_icon_color, R.string.island_icon_colors_from_wallpaper_desc, "island_icon_color_mode"),
                        SearchSetting(R.string.island_themed_app_icons_title, R.string.island_icon_colors_themed_apps_desc, "island_themed_app_icons_title"),
                        SearchSetting(R.string.island_animation_styles_title, R.string.island_animation_style_help, "island_animation_styles"),
                        SearchSetting(R.string.island_animation_default_title, R.string.island_animation_style_help, "island_animation_style"),
                        SearchSetting(R.string.island_animation_variant_title, R.string.island_animation_variant_help, "island_animation_smooth_variant"),
                        SearchSetting(R.string.island_animation_expand_title, R.string.island_animation_phase_help, "island_animation_expand"),
                        SearchSetting(R.string.island_animation_collapse_title, R.string.island_animation_phase_help, "island_animation_collapse"),
                        SearchSetting(R.string.island_animation_appear_title, R.string.island_animation_phase_help, "island_animation_appear"),
                        SearchSetting(R.string.island_animation_disappear_title, R.string.island_animation_phase_help, "island_animation_disappear"),
                        SearchSetting(R.string.island_progressive_blur_title, R.string.island_progressive_blur_light_desc, "island_progressive_blur"),
                        SearchSetting(R.string.island_progressive_blur_exact_title, R.string.island_progressive_blur_exact_desc, "island_progressive_blur_exact"),
                        SearchSetting(R.string.island_progressive_blur_strength_title, R.string.island_progressive_blur_light_desc, "island_progressive_blur_strength"),
                        SearchSetting(R.string.island_progressive_blur_reach_title, R.string.island_progressive_blur_light_desc, "island_progressive_blur_reach"),
                    ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_DURATION_FEATURE_ID,
                title = R.string.island_section_duration,
                iconRes = R.drawable.rounded_timer_24,
                category = R.string.cat_interface,
                description = R.string.island_settings_duration_summary,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings = listOf(
                    SearchSetting(R.string.island_timeout_title, R.string.island_settings_preview_duration_desc, "island_timeout_ms"),
                    SearchSetting(R.string.island_timeout_after_marquee_title, R.string.island_settings_preview_duration_desc, "island_timeout_after_marquee"),
                    SearchSetting(R.string.island_expanded_timeout_title, R.string.island_expanded_timeout_desc, "island_expanded_timeout_ms"),
                    SearchSetting(R.string.island_notif_keep_reading_title, R.string.island_notif_keep_reading_desc, "island_notif_keep_reading"),
                    SearchSetting(R.string.island_touch_pause, R.string.island_touch_pause_desc, "island_notif_touch_pause"),
                    SearchSetting(R.string.island_app_durations, R.string.island_app_durations_desc, "island_notif_durations"),
                    SearchSetting(R.string.island_catch_up_title, R.string.island_catch_up_desc, "island_catch_up"),
                    SearchSetting(R.string.island_catch_up_timeout_title, R.string.island_settings_icon_duration_desc, "island_catch_up_timeout"),
                ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_BEHAVIOR_FEATURE_ID,
                title = R.string.island_rule_title,
                iconRes = R.drawable.rounded_filter_alt_24,
                category = R.string.cat_interface,
                description = R.string.island_settings_behavior_summary,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings =
                    listOf(
                        SearchSetting(R.string.island_navigation_hide_in_app_title, R.string.island_settings_navigation_owner_desc, "island_navigation_hide_in_app"),
                        SearchSetting(R.string.island_hide_in_owner_app_title, R.string.island_owner_all_desc, "island_hide_in_owner_app"),
                        SearchSetting(R.string.island_rule_when_owner, R.string.island_rule_when_owner_help, "island_rule_owner_context"),
                        SearchSetting(R.string.island_rule_notification_category, R.string.island_rule_manage, "island_rule_notification_category"),
                        SearchSetting(R.string.island_rule_notification_channel, R.string.island_rule_manage, "island_rule_notification_channel"),
                        SearchSetting(R.string.island_rule_exception_owner, R.string.island_rule_owner_presentation_help, "island_rule_owner_presentation"),
                        SearchSetting(R.string.island_keep_on_landscape_title, R.string.island_settings_landscape_desc, "island_keep_on_landscape"),
                        SearchSetting(
                            R.string.island_defaults_visibility_title,
                            R.string.island_defaults_visibility_desc,
                            "island_defaults_visibility",
                        ),
                        SearchSetting(R.string.island_defaults_bubbles_title, R.string.island_defaults_bubbles_desc, "island_defaults_bubbles"),
                        SearchSetting(
                            R.string.island_max_items_title,
                            R.string.island_rule_defaults_summary,
                            "island_max_items",
                        ),
                        SearchSetting(
                            R.string.island_secondary_bubble_title,
                            R.string.island_bubbles_layout_section,
                            "island_secondary_bubble",
                        ),
                        SearchSetting(
                            R.string.island_secondary_bubble_split_title,
                            R.string.island_secondary_bubble_title,
                            "island_secondary_bubble_split",
                        ),
                        SearchSetting(
                            R.string.island_expanded_bubbles_title,
                            R.string.island_secondary_bubble_title,
                            "island_expanded_bubbles",
                        ),
                        SearchSetting(
                            R.string.island_secondary_bubble_side_title,
                            R.string.island_bubbles_layout_section,
                            "island_secondary_bubble_side",
                        ),
                        SearchSetting(
                            R.string.island_secondary_bubbles_count_title,
                            R.string.island_bubbles_layout_section,
                            "island_secondary_bubbles_count",
                        ),
                        SearchSetting(
                            R.string.island_live_order_title,
                            R.string.island_bubbles_layout_section,
                            "island_live_order_picker",
                        ),
                        SearchSetting(
                            R.string.island_attachments_title,
                            R.string.island_attachments_info,
                            "island_attachments",
                        ),
                        SearchSetting(
                            R.string.island_brief_title,
                            R.string.island_brief_desc,
                            "island_brief_enabled",
                        ),
                    ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_HAPTICS_FEATURE_ID,
                title = R.string.island_haptics_title,
                iconRes = R.drawable.rounded_mobile_vibrate_24,
                category = R.string.cat_interface,
                description = R.string.island_haptics_summary,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.island_haptics_enabled_title,
                            R.string.island_haptics_summary,
                            "island_haptics_enabled",
                        ),
                        SearchSetting(
                            R.string.island_haptics_section_default,
                            R.string.island_haptics_default_desc,
                            "island_haptics_base",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_pill_title,
                            R.string.island_haptics_target_pill_desc,
                            "island_haptics_target_pill",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_line_title,
                            R.string.island_haptics_target_line_desc,
                            "island_haptics_target_line",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_card_title,
                            R.string.island_haptics_target_card_desc,
                            "island_haptics_target_card",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_button_title,
                            R.string.island_haptics_target_button_desc,
                            "island_haptics_target_button",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_switch_title,
                            R.string.island_haptics_target_switch_desc,
                            "island_haptics_target_switch",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_notification_title,
                            R.string.island_haptics_target_notification_desc,
                            "island_haptics_target_notification",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_gesture_title,
                            R.string.island_haptics_target_gesture_desc,
                            "island_haptics_target_gesture",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_hold_title,
                            R.string.island_haptics_target_hold_desc,
                            "island_haptics_target_hold",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_threshold_title,
                            R.string.island_haptics_target_threshold_desc,
                            "island_haptics_target_threshold",
                        ),
                        SearchSetting(
                            R.string.island_haptics_target_island_title,
                            R.string.island_haptics_target_island_desc,
                            "island_haptics_target_island",
                        ),
                    ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_INTERACTIONS_FEATURE_ID,
                title = R.string.island_section_interactions,
                iconRes = R.drawable.rounded_touch_app_24,
                category = R.string.cat_interface,
                description = R.string.island_settings_interactions_summary,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.island_swipe_switch_bubbles_title,
                            R.string.island_secondary_bubble_title,
                            "island_swipe_switch_bubbles",
                        ),
                        SearchSetting(
                            R.string.island_dismissible_title,
                            R.string.island_section_interactions,
                            "island_dismissible",
                        ),
                        SearchSetting(
                            R.string.island_dismiss_direction_title,
                            R.string.island_section_interactions,
                            "island_dismiss_direction",
                        ),
                        SearchSetting(
                            R.string.island_tap_to_open_expanded_title,
                            R.string.island_section_interactions,
                            "island_tap_to_open_expanded",
                        ),
                        SearchSetting(
                            R.string.island_dismiss_on_outside_title,
                            R.string.island_section_interactions,
                            "island_dismiss_on_outside",
                        ),
                        SearchSetting(
                            R.string.island_gesture_hints_title,
                            R.string.island_section_interactions,
                            "island_gesture_hints",
                        ),
                    ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_BRIEF_FEATURE_ID,
                title = R.string.island_brief_title,
                iconRes = R.drawable.rounded_calendar_today_24,
                category = R.string.cat_interface,
                description = R.string.island_brief_desc,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.island_brief_app_search_title,
                            R.string.island_brief_options_title,
                            "island_brief_app_search",
                        ),
                        SearchSetting(
                            R.string.island_brief_sections_title,
                            R.string.island_brief_options_title,
                            "island_brief_section_order",
                        ),
                        SearchSetting(R.string.island_brief_header_clock, R.string.island_brief_header_section_title, "island_brief_part_clock"),
                        SearchSetting(R.string.island_brief_header_date, R.string.island_brief_header_section_title, "island_brief_part_date"),
                        SearchSetting(R.string.island_brief_header_battery, R.string.island_brief_header_section_title, "island_brief_part_header_battery"),
                        SearchSetting(R.string.island_brief_header_signal, R.string.island_brief_header_section_title, "island_brief_part_signal"),
                        SearchSetting(R.string.island_brief_header_sound, R.string.island_brief_header_section_title, "island_brief_part_sound"),
                        SearchSetting(R.string.island_brief_live_sources_title, R.string.island_brief_options_title, "island_brief_live_sources"),
                        SearchSetting(R.string.island_section_notifications, R.string.island_brief_below_section_title, "island_brief_part_notifications"),
                        SearchSetting(R.string.island_brief_show_below_hidden, R.string.island_brief_below_section_title, "island_brief_part_hidden_items"),
                    ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_MEDIA_FEATURE_ID,
                title = R.string.duo_show_media_title,
                iconRes = R.drawable.rounded_motion_play_24,
                category = R.string.cat_interface,
                description = R.string.duo_show_media_title,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.island_media_bubble_title,
                            R.string.duo_show_media_title,
                            "island_media_bubble",
                        ),
                        SearchSetting(
                            R.string.island_media_bubble_wide_title,
                            R.string.island_media_bubble_title,
                            "island_media_bubble_wide",
                        ),
                        SearchSetting(
                            R.string.island_media_bubble_fill_art_title,
                            R.string.island_media_bubble_title,
                            "island_media_bubble_fill_art",
                        ),
                        SearchSetting(
                            R.string.island_media_player_style_title,
                            R.string.duo_show_media_title,
                            "island_media_player_style",
                        ),
                        SearchSetting(
                            R.string.island_media_peek_song_change_title,
                            R.string.duo_show_media_title,
                            "island_media_peek_song_change",
                        ),
                        SearchSetting(
                            R.string.island_media_keep_when_paused_title,
                            R.string.duo_show_media_title,
                            "island_media_keep_when_paused",
                        ),
                        SearchSetting(
                            R.string.island_media_use_art_color_title,
                            R.string.duo_show_media_title,
                            "island_media_use_art_color",
                        ),
                        SearchSetting(
                            R.string.island_media_keep_expanded_title,
                            R.string.duo_show_media_title,
                            "island_media_keep_expanded",
                        ),
                        SearchSetting(
                            R.string.island_media_show_previous_title,
                            R.string.duo_show_media_title,
                            "island_media_show_previous",
                        ),
                        SearchSetting(
                            R.string.island_media_show_like_title,
                            R.string.duo_show_media_title,
                            "island_media_show_like",
                        ),
                        SearchSetting(
                            R.string.island_media_button_shuffle_title,
                            R.string.duo_show_media_title,
                            "island_media_button_shuffle",
                        ),
                        SearchSetting(
                            R.string.island_media_button_repeat_title,
                            R.string.duo_show_media_title,
                            "island_media_button_repeat",
                        ),
                        SearchSetting(
                            R.string.island_media_button_dislike_title,
                            R.string.duo_show_media_title,
                            "island_media_button_dislike",
                        ),
                        SearchSetting(
                            R.string.island_media_button_playlist_title,
                            R.string.duo_show_media_title,
                            "island_media_button_playlist",
                        ),
                        SearchSetting(
                            R.string.island_media_button_radio_title,
                            R.string.duo_show_media_title,
                            "island_media_button_radio",
                        ),
                        SearchSetting(
                            R.string.island_media_show_other_actions_title,
                            R.string.duo_show_media_title,
                            "island_media_show_other_actions",
                        ),
                    ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = true

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = ISLAND_NOTIFICATIONS_FEATURE_ID,
                title = R.string.island_section_notifications,
                iconRes = R.drawable.rounded_notifications_unread_24,
                category = R.string.cat_interface,
                description = R.string.island_settings_notifications_summary,
                showToggle = false,
                parentFeatureId = "Island",
                isVisibleInMain = false,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.island_notif_condensed_info_title,
                            R.string.island_notif_peek_style_search_desc,
                            "island_notif_peek_style",
                        ),
                        SearchSetting(
                            R.string.island_inline_peek_title,
                            R.string.island_inline_peek_info,
                            "island_inline_peek",
                        ),
                        SearchSetting(
                            R.string.island_suppress_system_heads_up_title,
                            R.string.island_suppress_system_heads_up_desc,
                            "island_suppress_system_heads_up",
                        ),
                        SearchSetting(
                            R.string.island_line_peek_title,
                            R.string.island_line_peek_desc,
                            "island_line_stage_enabled",
                        ),
                        SearchSetting(
                            R.string.island_notif_hub_title,
                            R.string.island_notif_hub_desc,
                            "island_notif_hub",
                        ),
                        SearchSetting(R.string.island_notif_hub_panel, R.string.island_notif_hub_panel_desc, "island_notif_hub_panel"),
                        SearchSetting(R.string.island_shade_theme_title, R.string.island_notif_shade_section, "island_shade_theme"),
                        SearchSetting(R.string.panel_edge_title, R.string.panel_edge_hint, "island_notification_hub_options_edge"),
                        SearchSetting(R.string.panel_quick_show_silent, R.string.panel_quick, "island_notification_hub_options_quick_show_silent"),
                        SearchSetting(R.string.panel_quick_group_preview_count, R.string.panel_quick_group_preview_count_desc, "island_notification_hub_options_quick_group_preview_count"),
                        SearchSetting(R.string.island_notif_group_badge_style, R.string.island_notif_hub_title, "island_notification_hub_options_island_notif_group_badge_style"),
                        SearchSetting(R.string.island_notif_group_badge_position, R.string.island_notif_hub_title, "island_notification_hub_options_island_notif_group_badge_position"),
                        SearchSetting(R.string.island_notif_dismiss_elasticity, R.string.island_notif_shade_section, "island_notification_hub_options_island_notif_dismiss_elasticity"),
                        SearchSetting(R.string.island_notif_preview_lines_title, R.string.island_notif_shade_section, "island_notification_hub_options_island_notif_preview_lines"),
                        SearchSetting(R.string.island_notif_tap_to_expand, R.string.island_notif_shade_section, "island_notification_hub_options_island_notif_tap_to_expand"),
                        SearchSetting(R.string.island_notif_summaries, R.string.island_notif_shade_section, "island_notification_hub_options_island_notif_summaries"),
                        SearchSetting(R.string.island_notif_dismissal_undo, R.string.island_notif_shade_section, "island_notification_hub_options_island_notif_dismissal_undo"),
                        SearchSetting(
                            R.string.island_notif_themed_bubble_title,
                            R.string.island_notif_hub_title,
                            "island_notification_hub_options_island_notif_themed_bubble_title",
                        ),
                        SearchSetting(
                            R.string.island_notif_force_dismiss_on_open,
                            R.string.panel_shared_settings,
                            "island_notification_hub_options_island_notif_force_dismiss_on_open",
                        ),
                        SearchSetting(
                            R.string.island_notif_skip_chat_pictures_title,
                            R.string.island_notif_section_messages,
                            "island_notif_skip_chat_pictures",
                        ),
                        SearchSetting(
                            R.string.island_notif_filter_apps_title,
                            R.string.island_notif_filter_apps_desc,
                            "island_notif_filter_apps",
                        ),
                        SearchSetting(
                            R.string.island_notif_skip_silent_title,
                            R.string.island_notif_skip_silent_desc,
                            "island_notif_skip_silent",
                        ),
                        SearchSetting(
                            R.string.island_notif_show_time_title,
                            R.string.island_notif_show_time_title,
                            "island_notif_show_time",
                        ),
                        SearchSetting(
                            R.string.island_notif_follow_dnd_title,
                            R.string.island_notif_follow_dnd_desc,
                            "island_notif_follow_dnd",
                        ),
                        SearchSetting(R.string.bubble_mode_title, R.string.bubble_mode_desc, "island_bubbles"),
                        SearchSetting(
                            R.string.island_notif_conversations_title,
                            R.string.island_notif_conversations_desc,
                            "island_notif_conversations",
                        ),
                        SearchSetting(
                            R.string.island_notif_expand_apps_title,
                            R.string.island_notif_section_heads_up,
                            "island_notif_expand_apps",
                        ),
                        SearchSetting(
                            R.string.island_notif_queue_title,
                            R.string.island_notif_queue_desc,
                            "island_notif_queue",
                        ),
                        SearchSetting(
                            R.string.island_otp_enabled_title,
                            R.string.island_otp_enabled_desc,
                            "island_otp_enabled",
                        ),
                        SearchSetting(
                            R.string.island_otp_tap_to_copy_title,
                            R.string.island_otp_tap_to_copy_desc,
                            "island_otp_tap_to_copy",
                        ),
                        SearchSetting(
                            R.string.island_otp_dismiss_after_copy_title,
                            R.string.island_otp_section,
                            "island_otp_dismiss_after_copy",
                        ),
                        SearchSetting(
                            R.string.island_otp_timeout_title,
                            R.string.island_otp_section,
                            "island_otp_timeout_ms",
                        ),
                        SearchSetting(
                            R.string.island_otp_bypass_filter_title,
                            R.string.island_otp_bypass_filter_desc,
                            "island_otp_bypass_filter",
                        ),
                        SearchSetting(R.string.island_notif_peek_on_landscape_title, R.string.island_notif_section_heads_up, "island_notif_peek_on_landscape"),
                        SearchSetting(R.string.island_notif_skip_shown_title, R.string.island_notif_skip_shown_desc, "island_notif_skip_shown"),
                        SearchSetting(R.string.island_notif_conceal_locked_title, R.string.island_notif_section_lock_screen, "island_notif_conceal_locked"),
                        SearchSetting(R.string.island_notif_conceal_chat_pictures_title, R.string.island_notif_section_lock_screen, "island_notif_conceal_chat_pictures"),
                    ),
            ) {
                override fun isEnabled(viewModel: MainViewModel) = viewModel.isIslandEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {}
            },
            object : Feature(
                id = "Maps power saving mode",
                title = R.string.feat_maps_power_saving_title,
                iconRes = R.drawable.rounded_navigation_24,
                category = R.string.cat_interface,
                description = R.string.feat_maps_power_saving_desc,
                aboutDescription = R.string.about_desc_maps_power_saving,
                parentFeatureId = "Display",
                isVisibleInMain = false,
                hasMoreSettings = false,
            ) {
                override val permissionKeys: List<String>
                    get() = listOf(shellPermissionKey(), "NOTIFICATION_LISTENER")

                override fun isEnabled(viewModel: MainViewModel) = viewModel.isMapsPowerSavingEnabled.value

                override fun isToggleEnabled(
                    viewModel: MainViewModel,
                    context: Context,
                ) = ShellUtils.hasPermission(context) && viewModel.isNotificationListenerEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) = viewModel.setMapsPowerSavingEnabled(enabled, context)

                override fun onClick(
                    context: Context,
                    viewModel: MainViewModel,
                ) {}
            },
            object : Feature(
                id = "Caffeinate",
                title = R.string.feat_caffeinate_title,
                iconRes = R.drawable.rounded_coffee_24,
                category = R.string.cat_tools,
                description = R.string.feat_caffeinate_desc,
                aboutDescription = R.string.about_desc_caffeinate,
                permissionKeys = listOf("POST_NOTIFICATIONS"),
                searchableSettings =
                    listOf(
                        SearchSetting(
                            title = R.string.search_caffeinate_abort_screen_off_title,
                            description = R.string.search_caffeinate_abort_screen_off_desc,
                            targetSettingHighlightKey = "abort_screen_off",
                        ),
                    ),
                showToggle = true,
                parentFeatureId = "Display",
            ) {
                override fun isEnabled(viewModel: MainViewModel) =
                    viewModel.isCaffeinateActive.value ||
                        CaffeinateController.isActive.value ||
                        CaffeinateController.isStarting.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {
                    if (enabled) {
                        viewModel.startCaffeinate(context)
                    } else {
                        viewModel.stopCaffeinate(
                            context,
                        )
                    }
                }
            },
            object : Feature(
                id = LiveUpdatesNotifier.FEATURE_ID,
                title = R.string.island_live_updates_title,
                iconRes = R.drawable.rounded_downloading_24,
                category = R.string.cat_system,
                description = R.string.feat_live_updates_desc,
                isBeta = true,
                permissionKeys = listOf("NOTIFICATION_LISTENER", "POST_NOTIFICATIONS"),
                optionalPermissionKeys = listOf("READ_CALENDAR", "BLUETOOTH_CONNECT", "BLUETOOTH_SCAN"),
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.live_updates_enable_title,
                            R.string.feat_live_updates_desc,
                            SettingsRepository.KEY_LIVE_UPDATES_ENABLED,
                        ),
                    ),
                showToggle = true,
                parentFeatureId = "Notifications",
            ) {
                override fun isEnabled(viewModel: MainViewModel) = viewModel.isLiveUpdatesEnabled.value

                override fun isDeviceSupported(context: Context) = LiveUpdatesNotifier.isSupported()

                override fun isToggleEnabled(
                    viewModel: MainViewModel,
                    context: Context,
                ) = LiveUpdatesNotifier.isSupported() &&
                    viewModel.isNotificationListenerEnabled.value && viewModel.isPostNotificationsEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) {
                    if (!enabled || LiveUpdatesNotifier.isSupported()) viewModel.setLiveUpdatesEnabled(enabled)
                }
            },
            object : Feature(
                id = "Media chip",
                title = R.string.feat_media_chip_title,
                iconRes = R.drawable.rounded_music_note_24,
                category = R.string.cat_system,
                description = R.string.feat_media_chip_desc,
                aboutDescription = R.string.about_desc_media_chip,
                isBeta = true,
                permissionKeys = listOf("DRAW_OVERLAYS", "NOTIFICATION_LISTENER"),
                showToggle = true,
                parentFeatureId = "Notifications",
            ) {
                override fun isEnabled(viewModel: MainViewModel) = viewModel.isMediaChipEnabled.value

                override fun isDeviceSupported(context: Context) = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

                override fun isToggleEnabled(
                    viewModel: MainViewModel,
                    context: Context,
                ) = viewModel.isOverlayPermissionGranted.value && viewModel.isNotificationListenerEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) = viewModel.setMediaChipEnabled(enabled)
            },
            object : Feature(
                id = "Button remap",
                title = R.string.feat_button_remap_title,
                iconRes = R.drawable.rounded_switch_access_3_24,
                category = R.string.cat_interaction,
                description = R.string.feat_button_remap_desc,
                aboutDescription = R.string.about_desc_button_remap,
                showToggle = true,
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.search_remap_enable_title,
                            R.string.search_remap_enable_desc,
                            "enable_remap",
                            R.array.keywords_switch_master,
                        ),
                        SearchSetting(
                            R.string.search_remap_haptic_title,
                            R.string.search_remap_haptic_desc,
                            "remap_haptic",
                            R.array.keywords_vibration,
                        ),
                        SearchSetting(
                            R.string.search_remap_flashlight_title,
                            R.string.search_remap_flashlight_desc,
                            "flashlight_toggle",
                            R.array.keywords_flashlight,
                        ),
                        SearchSetting(
                            R.string.search_remap_power_camera_flip_title,
                            R.string.search_remap_power_camera_flip_desc,
                            "power_camera_flip",
                            R.array.keywords_power_camera_flip,
                        ),
                        SearchSetting(
                            R.string.search_remap_power_hold_title,
                            R.string.search_remap_power_hold_desc,
                            "power_hold",
                            R.array.keywords_power_hold,
                        ),
                        SearchSetting(
                            R.string.search_flashlight_pocket_title,
                            R.string.search_flashlight_pocket_desc,
                            "flashlight_options",
                            R.array.keywords_pocket_detection,
                        ),
                    ),
                parentFeatureId = "Input",
            ) {
                override val permissionKeys: List<String>
                    get() = listOf("ACCESSIBILITY", shellPermissionKey())

                override val optionalPermissionKeys: List<String> = listOf("WRITE_SECURE_SETTINGS")

                override fun isEnabled(viewModel: MainViewModel) = viewModel.isButtonRemapEnabled.value

                override fun isToggleEnabled(
                    viewModel: MainViewModel,
                    context: Context,
                ) = viewModel.isAccessibilityEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) = viewModel.setButtonRemapEnabled(enabled, context)
            },
            object : Feature(
                id = CONSCIOUS_GATE_FEATURE_ID,
                contributors = listOf("thomasborgogno"),
                title = R.string.feat_conscious_gate_title,
                iconRes = R.drawable.rounded_pause_24,
                category = R.string.cat_interaction,
                description = R.string.feat_conscious_gate_desc,
                aboutDescription = R.string.about_desc_conscious_gate,
                parentFeatureId = "Input",
                searchableSettings =
                    listOf(
                        SearchSetting(
                            R.string.search_conscious_gate_enable_title,
                            R.string.search_conscious_gate_enable_desc,
                            "conscious_gate_enabled",
                            R.array.keywords_privacy,
                        ),
                        SearchSetting(
                            R.string.search_conscious_gate_pick_title,
                            R.string.search_conscious_gate_pick_desc,
                            "conscious_gate_selected_apps",
                            R.array.keywords_selection,
                        ),
                        SearchSetting(
                            R.string.search_conscious_gate_delay_title,
                            R.string.search_conscious_gate_delay_desc,
                            "conscious_gate_delay_seconds",
                        ),
                    ),
            ) {
                override val permissionKeys: List<String>
                    get() =
                        if (com.sameerasw.essentials.data.repository
                                .SettingsRepository(
                                    EssentialsApp.context,
                                ).getBoolean(com.sameerasw.essentials.data.repository.SettingsRepository.KEY_USE_USAGE_ACCESS)
                        ) {
                            listOf("USAGE_STATS", "ACCESSIBILITY")
                        } else {
                            listOf("ACCESSIBILITY")
                        }

                override val optionalPermissionKeys: List<String> = listOf("XIAOMI_BACKGROUND_POPUP")

                override fun isEnabled(viewModel: MainViewModel) = viewModel.consciousGate.enabled.value

                override fun isToggleEnabled(
                    viewModel: MainViewModel,
                    context: Context,
                ) = (
                    if (viewModel.isUseUsageAccess.value) {
                        viewModel.isUsageStatsPermissionGranted.value
                    } else {
                        viewModel.isAccessibilityEnabled.value
                    }
                )

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) = viewModel.setConsciousGateEnabled(enabled, context)
            },
            object : Feature(
                id = "Location reached",
                title = R.string.feat_location_reached_title,
                iconRes = R.drawable.rounded_navigation_24,
                category = R.string.cat_tools,
                description = R.string.feat_location_reached_desc,
                aboutDescription = R.string.about_desc_location_reached,
                permissionKeys = listOf("LOCATION", "BACKGROUND_LOCATION", "POST_NOTIFICATIONS", "USE_FULL_SCREEN_INTENT"),
                showToggle = true,
            ) {
                override fun isEnabled(viewModel: MainViewModel) = viewModel.isLocationReachedEnabled.value

                override fun onToggle(
                    viewModel: MainViewModel,
                    context: Context,
                    enabled: Boolean,
                ) = viewModel.setLocationReachedEnabled(enabled)
            },
        )
}
