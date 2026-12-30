package com.sameerasw.essentials.domain.registry

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import pl.nes0x.nesland.R

internal data class IslandSourceLabel(@StringRes val title: Int, @DrawableRes val icon: Int)

/** The same names and icons identify a source in both tabs and in display rules. */
internal val islandSourceLabels = mapOf(
    "brief" to IslandSourceLabel(R.string.island_brief_title, R.drawable.rounded_widgets_24),
    "calls" to IslandSourceLabel(R.string.island_show_calls_title, R.drawable.rounded_call_24),
    "live_updates" to IslandSourceLabel(R.string.island_progress_notifications_title, R.drawable.rounded_downloading_24),
    "notifications" to IslandSourceLabel(R.string.island_notification_source_title, R.drawable.rounded_notifications_unread_24),
    "time" to IslandSourceLabel(R.string.island_show_time_title, R.drawable.rounded_schedule_24),
    "battery" to IslandSourceLabel(R.string.island_show_battery_title, R.drawable.rounded_battery_android_0_24),
    "flashlight" to IslandSourceLabel(R.string.feat_flashlight_title, R.drawable.rounded_flashlight_on_24),
    "timer" to IslandSourceLabel(R.string.island_show_timers_title, R.drawable.rounded_timer_24),
    "media" to IslandSourceLabel(R.string.duo_show_media_title, R.drawable.rounded_motion_play_24),
    IslandPriorityEntries.NATIVE_ITEMS to IslandSourceLabel(R.string.island_source_custom_items, R.drawable.rounded_apps_24),
    "conscious_gate" to IslandSourceLabel(R.string.feat_conscious_gate_title, R.drawable.rounded_pause_24),
    "caffeinate" to IslandSourceLabel(R.string.feat_caffeinate_title, R.drawable.rounded_coffee_24),
    "travel" to IslandSourceLabel(R.string.feat_location_reached_title, R.drawable.rounded_map_24),
    "calendar" to IslandSourceLabel(R.string.status_glance_show_calendar_title, R.drawable.rounded_calendar_today_24),
    "sound_mode" to IslandSourceLabel(R.string.island_show_sound_mode_title, R.drawable.rounded_volume_up_24),
    "network" to IslandSourceLabel(R.string.island_show_network_title, R.drawable.rounded_android_wifi_3_bar_24),
    "alarm" to IslandSourceLabel(R.string.island_show_alarm_title, R.drawable.rounded_alarm_24),
    "navigation" to IslandSourceLabel(R.string.island_show_navigation_title, R.drawable.rounded_navigation_24),
    "nfc" to IslandSourceLabel(R.string.island_show_nfc_title, R.drawable.rounded_nfc_24),
    "other_profile" to IslandSourceLabel(R.string.island_show_other_profile_title, R.drawable.rounded_business_center_24),
    "google_sports" to IslandSourceLabel(R.string.island_show_google_sports_title, R.drawable.rounded_sports_score_24),
    "hotspot" to IslandSourceLabel(R.string.island_show_hotspot_title, R.drawable.rounded_wifi_tethering_24),
    "starlink" to IslandSourceLabel(R.string.island_show_starlink_title, R.drawable.ic_starlink_24),
    "device_state" to IslandSourceLabel(R.string.island_show_device_state_title, R.drawable.rounded_lock_24),
    "devices" to IslandSourceLabel(R.string.island_show_devices_title, R.drawable.rounded_bluetooth_24),
)
