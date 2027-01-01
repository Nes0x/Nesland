package pl.nes0x.nesland.integration.tasker

import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.automation.app.AppAutomationSetting

/** The picker hierarchy is presentation only; the catalog owns all supported wire IDs. */
internal fun appTaskerCategoryPath(setting: AppAutomationSetting): List<Int> {
    val group = setting.groupRes
    val title = setting.titleRes
    if (title in sourceDefaults) return listOf(R.string.island_sources_title, group)
    if (title in hapticOptions && group != R.string.island_haptics_title) {
        return listOf(R.string.island_haptics_title, group)
    }

    val subgroup = when (group) {
        R.string.island_section_placement -> placementGroups.subgroup(title)
        R.string.island_section_visuals -> visualGroups.subgroup(title)
        R.string.island_tab_section_elements -> elementGroups.subgroup(title)
        R.string.island_section_notifications -> notificationGroups.subgroup(title)
        R.string.island_brief_title -> overviewGroups.subgroup(title)
        R.string.island_section_interactions -> interactionGroups.subgroup(title)
        R.string.island_haptics_title -> R.string.island_haptics_section_global
        R.string.panel_quick -> return listOf(R.string.island_section_notifications, group)
        else -> null
    }
    return listOfNotNull(group, subgroup)
}

private val sourceDefaults = setOf(
    R.string.island_launcher_mode_title, R.string.island_rotation_mode_title,
    R.string.island_brief_only_title, R.string.island_show_in_bubble_title, R.string.island_time_chip_title,
)

private val hapticOptions = setOf(
    R.string.app_automation_catalog_pattern, R.string.app_automation_catalog_intensity,
)

private fun Map<Int, Set<Int>>.subgroup(title: Int): Int =
    entries.firstOrNull { title in it.value }?.key ?: R.string.tasker_picker_other

private val placementGroups = mapOf(
    R.string.tasker_picker_camera_position to setOf(
        R.string.foldable_orientation_profiles_title, R.string.island_camera_gap_toggle_title,
        R.string.island_bond_edge_title, R.string.island_always_bond_title,
        R.string.island_bond_keep_gap_title, R.string.island_camera_offset_x_title,
        R.string.island_camera_offset_y_title, R.string.island_camera_size_title,
        R.string.island_cutout_gap_title, R.string.island_landscape_top_spacing_title,
        R.string.island_bond_scale_title, R.string.island_camera_position_title,
    ),
    R.string.island_section_compact_layout to setOf(
        R.string.island_max_width_title, R.string.island_peek_width_title,
        R.string.island_padding_around_title,
    ),
    R.string.island_section_expanded to setOf(
        R.string.island_expanded_scale_title, R.string.island_carousel_scale_title,
        R.string.island_expanded_width_title, R.string.island_expanded_offset_y_title,
        R.string.island_expanded_roundness_title, R.string.island_expanded_padding_title,
        R.string.island_expanded_top_padding_title, R.string.island_expanded_bottom_padding_title,
    ),
)

private val visualGroups = mapOf(
    R.string.tasker_picker_layout_text to setOf(
        R.string.island_balance_compact_title, R.string.island_persistent_order_title,
        R.string.island_font_scale_title, R.string.island_section_icon_color,
        R.string.island_wallpaper_tone_title, R.string.island_themed_app_icons_title,
    ),
    R.string.tasker_picker_effects to setOf(
        R.string.island_show_glow_title, R.string.island_transparency_title,
        R.string.island_border_outline_title, R.string.island_shadow_title,
        R.string.island_other_pulse_title, R.string.island_progressive_blur_title,
        R.string.island_progressive_blur_exact_title, R.string.island_transparency_intensity_title,
        R.string.island_progressive_blur_strength_title, R.string.island_progressive_blur_reach_title,
    ),
    R.string.settings_section_animations to setOf(
        R.string.island_neural_expressive_title, R.string.island_neural_expressive_always_title,
        R.string.island_prefer_still_title, R.string.island_still_hide_media_icon_title,
        R.string.island_animation_style_title, R.string.island_animation_speed_title,
        R.string.island_animation_expand_title,
        R.string.island_animation_collapse_title,
        R.string.island_animation_appear_title,
        R.string.island_animation_disappear_title,
    ),
)

private val elementGroups = mapOf(
    R.string.tasker_picker_communication to setOf(
        R.string.island_show_calls_title, R.string.island_notification_source_title,
        R.string.island_progress_notifications_title, R.string.island_show_google_sports_title,
        R.string.sports_score, R.string.sports_teams, R.string.sports_status,
        R.string.sports_finished, R.string.sports_duration, R.string.sports_tap,
    ),
    R.string.island_brief_live_activities_title to setOf(
        R.string.island_show_timers_title, R.string.duo_show_media_title,
        R.string.feat_conscious_gate_title, R.string.feat_caffeinate_title,
        R.string.feat_location_reached_title, R.string.island_show_navigation_title,
    ),
    R.string.tasker_picker_time_calendar to setOf(
        R.string.island_show_time_title, R.string.island_clock_app_title, R.string.status_glance_show_calendar_title,
        R.string.island_show_alarm_title,
    ),
    R.string.tasker_picker_device_connections to setOf(
        R.string.island_show_battery_title, R.string.feat_flashlight_title,
        R.string.island_show_sound_mode_title, R.string.island_show_network_title,
        R.string.island_show_nfc_title, R.string.island_show_other_profile_title,
        R.string.island_show_hotspot_title, R.string.island_show_device_state_title,
        R.string.island_show_starlink_title, R.string.island_show_devices_title,
    ),
)

private val notificationGroups = mapOf(
    R.string.island_notif_section_sources to setOf(
        R.string.island_notif_skip_silent_title, R.string.island_notif_follow_dnd_title,
    ),
    R.string.island_notif_section_heads_up to setOf(
        R.string.island_notif_show_time_title, R.string.island_line_peek_title,
        R.string.island_inline_peek_title, R.string.island_notif_preview_lines_title,
        R.string.island_notif_condensed_info_title,
    ),
    R.string.tasker_picker_notification_groups to setOf(
        R.string.island_notif_conversations_title, R.string.island_notif_queue_title,
        R.string.island_notif_group_badge_style, R.string.island_notif_group_badge_position,
    ),
    R.string.island_otp_section to setOf(
        R.string.island_otp_enabled_title, R.string.island_otp_timeout_title,
        R.string.island_otp_tap_to_copy_title, R.string.island_otp_dismiss_after_copy_title,
    ),
    R.string.island_notif_hub_panel to setOf(
        R.string.island_notif_hub_title, R.string.island_notif_hub_panel,
    ),
)

private val overviewGroups = mapOf(
    R.string.island_brief_options_title to setOf(
        R.string.island_brief_title, R.string.island_brief_show_alarm_title,
        R.string.island_brief_app_search_title, R.string.island_brief_event_count_title,
        R.string.island_brief_show_below_title,
    ),
    R.string.island_brief_header_section_title to setOf(
        R.string.island_brief_header_clock, R.string.island_brief_header_date,
        R.string.island_brief_header_battery, R.string.island_brief_header_signal,
        R.string.island_brief_header_sound,
    ),
    R.string.island_brief_sections_title to setOf(
        R.string.island_section_notifications, R.string.island_brief_show_below_hidden,
    ),
    R.string.island_brief_live_activities_title to setOf(
        R.string.island_show_timers_title, R.string.island_progress_notifications_title,
        R.string.island_show_navigation_title, R.string.feat_location_reached_title,
        R.string.island_show_calls_title, R.string.feat_caffeinate_title,
        R.string.feat_flashlight_title, R.string.island_show_hotspot_title,
    ),
)

private val interactionGroups = mapOf(
    R.string.tasker_picker_gesture_actions to setOf(
        R.string.island_tap_to_open_expanded_title, R.string.island_dismiss_on_outside_title,
        R.string.island_dismissible_title, R.string.island_swipe_switch_bubbles_title,
        R.string.island_dismiss_direction_title,
    ),
    R.string.duo_show_media_title to setOf(
        R.string.island_like_while_playing_title, R.string.duo_action_horizontal_slide_track,
    ),
    R.string.island_section_gestures to setOf(
        R.string.island_gesture_hints_title, R.string.duo_slide_mirror_direction_title,
        R.string.island_always_gestures_title, R.string.island_always_gestures_portrait_only_title,
        R.string.duo_action_horizontal_slide_title,
    ),
)

private data class PickerSetting(val setting: AppAutomationSetting, val path: List<Int>)

internal fun appTaskerPickerCategories(
    entries: List<AppAutomationSetting>,
    label: (Int) -> String,
): List<TaskerPickerCategory> {
    fun build(grouped: List<PickerSetting>): List<TaskerPickerCategory> =
        grouped.groupBy { it.path.first() }.map { (resource, options) ->
            TaskerPickerCategory(
                key = resource.toString(),
                title = label(resource),
                titleRes = resource,
                items = options.filter { it.path.size == 1 }.map { (setting, _) ->
                    TaskerPickerItem(setting.id, label(setting.titleRes), iconRes = appSettingIcon(setting), titleRes = setting.titleRes)
                },
                iconRes = taskerCategoryIcon(resource),
                children = build(options.filter { it.path.size > 1 }.map { it.copy(path = it.path.drop(1)) }),
            )
        }

    return build(entries.map { PickerSetting(it, appTaskerCategoryPath(it)) })
}