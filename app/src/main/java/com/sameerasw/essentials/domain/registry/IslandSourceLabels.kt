package com.sameerasw.essentials.domain.registry

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import pl.nes0x.nesland.R

internal data class IslandSourceLabel(@StringRes val title: Int, @DrawableRes val icon: Int, @StringRes val help: Int)

/** The same names and icons identify a source in both tabs and in display rules. */
internal val islandSourceLabels = mapOf(
    "brief" to IslandSourceLabel(R.string.island_brief_title, R.drawable.rounded_widgets_24, R.string.island_brief_desc),
    "calls" to IslandSourceLabel(R.string.island_show_calls_title, R.drawable.rounded_call_24, R.string.settings_source_calls_help),
    "live_updates" to IslandSourceLabel(R.string.island_progress_notifications_title, R.drawable.rounded_downloading_24, R.string.island_progress_notifications_desc),
    "notifications" to IslandSourceLabel(R.string.island_notification_source_title, R.drawable.rounded_notifications_unread_24, R.string.settings_source_notifications_help),
    "time" to IslandSourceLabel(R.string.island_show_time_title, R.drawable.rounded_schedule_24, R.string.settings_source_time_help),
    "battery" to IslandSourceLabel(R.string.island_show_battery_title, R.drawable.rounded_battery_android_0_24, R.string.settings_source_battery_help),
    "flashlight" to IslandSourceLabel(R.string.feat_flashlight_title, R.drawable.rounded_flashlight_on_24, R.string.island_flashlight_source_desc),
    "timer" to IslandSourceLabel(R.string.island_show_timers_title, R.drawable.rounded_timer_24, R.string.island_timers_source_desc),
    "media" to IslandSourceLabel(R.string.duo_show_media_title, R.drawable.rounded_motion_play_24, R.string.settings_source_media_help),
    IslandPriorityEntries.NATIVE_ITEMS to IslandSourceLabel(R.string.island_source_custom_items, R.drawable.rounded_apps_24, R.string.island_source_custom_items_desc),
    "conscious_gate" to IslandSourceLabel(R.string.feat_conscious_gate_title, R.drawable.rounded_pause_24, R.string.settings_source_conscious_gate_help),
    "caffeinate" to IslandSourceLabel(R.string.feat_caffeinate_title, R.drawable.rounded_coffee_24, R.string.settings_source_caffeinate_help),
    "travel" to IslandSourceLabel(R.string.feat_location_reached_title, R.drawable.rounded_map_24, R.string.settings_source_travel_help),
    "calendar" to IslandSourceLabel(R.string.status_glance_show_calendar_title, R.drawable.rounded_calendar_today_24, R.string.settings_source_calendar_help),
    "sound_mode" to IslandSourceLabel(R.string.island_show_sound_mode_title, R.drawable.rounded_volume_up_24, R.string.settings_source_sound_mode_help),
    "network" to IslandSourceLabel(R.string.island_show_network_title, R.drawable.rounded_android_wifi_3_bar_24, R.string.settings_source_network_help),
    "alarm" to IslandSourceLabel(R.string.island_show_alarm_title, R.drawable.rounded_alarm_24, R.string.settings_source_alarm_help),
    "navigation" to IslandSourceLabel(R.string.island_show_navigation_title, R.drawable.rounded_navigation_24, R.string.island_navigation_source_desc),
    "nfc" to IslandSourceLabel(R.string.island_show_nfc_title, R.drawable.rounded_nfc_24, R.string.island_nfc_desc),
    "other_profile" to IslandSourceLabel(R.string.island_show_other_profile_title, R.drawable.rounded_business_center_24, R.string.island_other_profile_desc),
    "google_sports" to IslandSourceLabel(R.string.island_show_google_sports_title, R.drawable.rounded_sports_score_24, R.string.island_google_sports_desc),
    "hotspot" to IslandSourceLabel(R.string.island_show_hotspot_title, R.drawable.rounded_wifi_tethering_24, R.string.settings_source_hotspot_help),
    "starlink" to IslandSourceLabel(R.string.island_show_starlink_title, R.drawable.ic_starlink_24, R.string.settings_source_starlink_help),
    "device_state" to IslandSourceLabel(R.string.island_show_device_state_title, R.drawable.rounded_lock_24, R.string.settings_source_device_state_help),
    "devices" to IslandSourceLabel(R.string.island_show_devices_title, R.drawable.rounded_bluetooth_24, R.string.settings_source_devices_help),
)
