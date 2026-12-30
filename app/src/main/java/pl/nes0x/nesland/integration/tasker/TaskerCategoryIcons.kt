package pl.nes0x.nesland.integration.tasker

import pl.nes0x.islandkit.cards.ui.R as KitR
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.elementModeSelectionIcon
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.nesland.integration.automation.app.AppAutomationSetting
import pl.nes0x.nesland.integration.automation.app.AppAutomationValue
import pl.nes0x.nesland.integration.island.IslandLifecycleGesture
import pl.nes0x.taskerislandintegration.design.HostChoiceScope
import pl.nes0x.taskerislandintegration.tasker.IslandQueryType

/** Icons identify categories visually without depending on localized titles or changing wire IDs. */
@DrawableRes
internal fun taskerCategoryIcon(@StringRes category: Int): Int = when (category) {
    R.string.tasker_picker_camera_position -> R.drawable.rounded_camera_24
    R.string.tasker_picker_layout_text,
    R.string.island_section_compact_layout,
    R.string.island_section_expanded -> R.drawable.rounded_padding_24
    R.string.tasker_picker_effects,
    R.string.settings_section_animations -> R.drawable.rounded_auto_awesome_24
    R.string.tasker_picker_communication,
    R.string.island_notif_section_sources,
    R.string.island_notif_section_heads_up,
    R.string.island_notif_hub_panel,
    R.string.tasker_picker_notification_groups,
    R.string.panel_quick -> R.drawable.rounded_notifications_24
    R.string.island_otp_section -> R.drawable.rounded_mobile_check_24
    R.string.tasker_picker_time_calendar -> R.drawable.rounded_calendar_month_24
    R.string.tasker_picker_device_connections -> R.drawable.rounded_devices_24
    R.string.island_brief_options_title,
    R.string.island_haptics_section_global -> R.drawable.rounded_settings_24
    R.string.island_brief_header_section_title,
    R.string.island_brief_sections_title -> R.drawable.rounded_view_headline_24
    R.string.island_brief_live_activities_title -> R.drawable.rounded_event_24
    R.string.island_sources_title -> R.drawable.rounded_widgets_24
    R.string.tasker_picker_gesture_actions,
    R.string.island_section_gestures -> R.drawable.rounded_touch_app_24
    R.string.tasker_picker_elements,
    R.string.island_tab_section_elements,
    R.string.island_source_custom_items -> R.drawable.rounded_widgets_24
    R.string.tasker_picker_commands -> R.drawable.rounded_bolt_24
    R.string.tasker_picker_visibility -> R.drawable.rounded_visibility_24
    R.string.tasker_picker_manage_elements -> KitR.drawable.rounded_edit_24
    R.string.tasker_picker_apps -> R.drawable.rounded_apps_24
    R.string.tasker_picker_island_events,
    R.string.app_tasker_all_settings -> R.drawable.rounded_event_repeat_24
    R.string.tasker_picker_any_event,
    R.string.tasker_picker_builtin_any -> R.drawable.rounded_event_24
    R.string.tasker_picker_builtin_interactions -> R.drawable.rounded_touch_app_24
    R.string.tasker_picker_builtin_visibility -> R.drawable.rounded_visibility_24
    R.string.tasker_picker_builtin_sources -> R.drawable.rounded_widgets_24
    R.string.tasker_picker_interactions,
    R.string.island_section_interactions,
    R.string.island_haptics_target_gesture_title,
    R.string.island_haptics_target_hold_title -> R.drawable.rounded_touch_app_24
    R.string.tasker_picker_element_lifecycle -> R.drawable.rounded_sync_24
    R.string.tasker_picker_host -> R.drawable.rounded_info_24
    R.string.cat_interface -> R.drawable.rounded_smartphone_24
    R.string.island_title,
    R.string.island_tab_section_behavior -> R.drawable.rounded_settings_24
    R.string.island_section_placement -> R.drawable.rounded_padding_24
    R.string.island_section_visuals -> R.drawable.rounded_palette_24
    R.string.island_section_duration,
    R.string.island_show_timers_title -> R.drawable.rounded_timer_24
    R.string.island_bubbles_layout_section -> R.drawable.rounded_chat_bubble_24
    R.string.island_section_notifications,
    R.string.island_notification_source_title,
    R.string.island_haptics_target_notification_title -> R.drawable.rounded_notifications_24
    R.string.duo_show_media_title -> R.drawable.rounded_music_note_24
    R.string.island_brief_title -> R.drawable.rounded_view_headline_24
    R.string.island_progress_notifications_title -> R.drawable.rounded_data_usage_24
    R.string.island_haptics_title,
    R.string.island_haptics_target_threshold_title,
    R.string.island_haptics_target_island_title -> R.drawable.rounded_mobile_vibrate_24
    R.string.island_haptics_target_pill_title,
    R.string.island_haptics_target_line_title,
    R.string.island_haptics_target_card_title -> R.drawable.rounded_widgets_24
    R.string.island_haptics_target_button_title,
    R.string.island_haptics_target_switch_title -> R.drawable.rounded_smart_button_24
    R.string.island_show_time_title -> R.drawable.rounded_schedule_24
    R.string.island_show_battery_title -> R.drawable.rounded_battery_android_frame_3_24
    R.string.island_show_device_state_title -> R.drawable.rounded_mobile_check_24
    R.string.island_show_devices_title -> R.drawable.rounded_devices_24
    R.string.feat_flashlight_title -> R.drawable.rounded_flashlight_on_24
    R.string.island_show_navigation_title -> R.drawable.rounded_navigation_24
    R.string.feat_conscious_gate_title -> R.drawable.rounded_touch_app_24
    R.string.feat_caffeinate_title -> R.drawable.rounded_timer_24
    R.string.feat_location_reached_title -> R.drawable.rounded_location_on_24
    R.string.status_glance_show_calendar_title -> R.drawable.rounded_calendar_month_24
    R.string.island_show_sound_mode_title -> R.drawable.rounded_volume_up_24
    R.string.island_show_network_title -> R.drawable.rounded_signal_cellular_alt_24
    R.string.island_show_nfc_title -> R.drawable.rounded_nfc_24
    R.string.island_show_other_profile_title -> R.drawable.rounded_business_center_24
    R.string.island_show_google_sports_title -> R.drawable.rounded_sports_score_24
    R.string.island_show_hotspot_title,
    R.string.island_show_starlink_title -> R.drawable.rounded_wifi_24
    R.string.island_show_alarm_title -> R.drawable.rounded_alarm_24
    R.string.island_show_calls_title -> R.drawable.rounded_call_24
    else -> R.drawable.rounded_grid_view_24
}

// Native identity and typed values determine glyphs, never translated labels or protocol changes.
@DrawableRes
internal fun nativeChoiceIcon(scope: HostChoiceScope, value: String): Int = when (scope) {
    HostChoiceScope.ISLAND_EVENT -> when (IslandLifecycleGesture.fromWire(value)) {
        IslandLifecycleGesture.EXPANDED -> R.drawable.rounded_keyboard_arrow_down_24
        IslandLifecycleGesture.COLLAPSED -> R.drawable.rounded_keyboard_arrow_up_24
        IslandLifecycleGesture.ISLAND_SHOWN -> R.drawable.rounded_visibility_24
        IslandLifecycleGesture.ISLAND_HIDDEN -> R.drawable.rounded_visibility_off_24
        IslandLifecycleGesture.NOTIFICATION -> R.drawable.rounded_notifications_24
        IslandLifecycleGesture.SOURCE_STARTED -> R.drawable.rounded_play_arrow_24
        IslandLifecycleGesture.SOURCE_STOPPED -> R.drawable.rounded_pause_24
        IslandLifecycleGesture.BUILTIN_ANY -> R.drawable.rounded_event_24
        IslandLifecycleGesture.BUILTIN_TAP -> R.drawable.rounded_touch_app_24
        IslandLifecycleGesture.BUILTIN_LONG_PRESS -> R.drawable.rounded_hourglass_empty_24
        IslandLifecycleGesture.BUILTIN_OPEN -> R.drawable.rounded_open_in_new_24
        IslandLifecycleGesture.BUILTIN_DISMISS -> R.drawable.rounded_swipe_right_alt_24
        IslandLifecycleGesture.BUILTIN_ADVANCE -> R.drawable.rounded_compare_arrows_24
        IslandLifecycleGesture.BUILTIN_SHOWN -> R.drawable.rounded_visibility_24
        IslandLifecycleGesture.BUILTIN_HIDDEN -> R.drawable.rounded_visibility_off_24
        IslandLifecycleGesture.BUILTIN_EXPANDED -> R.drawable.rounded_keyboard_arrow_down_24
        IslandLifecycleGesture.BUILTIN_COLLAPSED -> R.drawable.rounded_keyboard_arrow_up_24
        null -> when (CardEvent.fromWire(value)) {
            CardEvent.ANY -> R.drawable.rounded_event_24
            CardEvent.TAP -> R.drawable.rounded_touch_app_24
            CardEvent.CARD_TAP -> R.drawable.rounded_view_headline_24
            CardEvent.LONG_PRESS -> R.drawable.rounded_hourglass_empty_24
            CardEvent.BACKGROUND_TAP -> R.drawable.rounded_grid_view_24
            CardEvent.BUTTON -> R.drawable.rounded_smart_button_24
            CardEvent.INPUT -> R.drawable.rounded_keyboard_return_24
            CardEvent.PAGE -> R.drawable.rounded_compare_arrows_24
            CardEvent.OPTION -> R.drawable.rounded_toggle_on_24
            CardEvent.OPEN -> R.drawable.rounded_open_in_new_24
            CardEvent.SHOWN -> R.drawable.rounded_visibility_24
            CardEvent.HIDDEN -> R.drawable.rounded_visibility_off_24
            CardEvent.DISMISS -> R.drawable.rounded_swipe_right_alt_24
            CardEvent.TIMEOUT -> R.drawable.rounded_timer_24
            CardEvent.EXPIRE -> R.drawable.rounded_timer_off_24
            null -> R.drawable.rounded_event_24
        }
    }
    HostChoiceScope.BUILDER_COMMAND -> when (CardCommand.fromWire(value)) {
        CardCommand.EXPAND -> R.drawable.rounded_keyboard_arrow_down_24
        CardCommand.COLLAPSE -> R.drawable.rounded_keyboard_arrow_up_24
        CardCommand.PEEK -> R.drawable.rounded_visibility_24
        CardCommand.DISMISS -> R.drawable.rounded_swipe_right_alt_24
        CardCommand.REMOVE, CardCommand.CLEAR -> R.drawable.rounded_delete_24
        CardCommand.BATCH -> R.drawable.rounded_checklist_24
        CardCommand.REPUBLISH -> R.drawable.rounded_refresh_24
        CardCommand.KEEP_ALIVE -> R.drawable.rounded_timer_24
        CardCommand.OPEN_APP -> R.drawable.rounded_apps_24
        CardCommand.SET, null -> R.drawable.rounded_bolt_24
    }
    HostChoiceScope.ISLAND_QUERY -> when (IslandQueryType.entries.firstOrNull { it.name == value }) {
        IslandQueryType.Installed -> R.drawable.rounded_mobile_check_24
        IslandQueryType.Connected -> R.drawable.rounded_link_24
        IslandQueryType.Version, IslandQueryType.Fork -> R.drawable.rounded_info_24
        IslandQueryType.Active -> R.drawable.rounded_visibility_24
        IslandQueryType.Items -> R.drawable.rounded_widgets_24
        null -> R.drawable.rounded_info_24
    }
    HostChoiceScope.BUILDER_MODE -> elementModeSelectionIcon(value)
}

@DrawableRes
internal fun appSettingIcon(setting: AppAutomationSetting): Int =
    when (val specific = taskerCategoryIcon(setting.titleRes)) {
        R.drawable.rounded_grid_view_24 -> when (setting.type) {
            AppAutomationValue.Bool -> R.drawable.rounded_toggle_on_24
            is AppAutomationValue.IntRange, is AppAutomationValue.LongRange,
            is AppAutomationValue.FloatRange -> R.drawable.rounded_numbers_24
            is AppAutomationValue.Choice -> R.drawable.rounded_checklist_24
            is AppAutomationValue.Text -> KitR.drawable.rounded_edit_24
        }
        else -> specific
    }

@DrawableRes
internal fun automationValueIcon(value: String): Int = when (value.lowercase()) {
    "true", "on", "show", "enabled" -> R.drawable.rounded_check_circle_24
    "false", "off", "hide", "disabled" -> R.drawable.rounded_visibility_off_24
    else -> R.drawable.rounded_checklist_24
}
