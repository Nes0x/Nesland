/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Models & Registries
 * File: Action.kt
 * Description: Domain model and business logic entry for Action.kt.
 */

package com.sameerasw.essentials.domain.diy

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.google.gson.annotations.SerializedName
import pl.nes0x.nesland.R

@Keep
sealed interface Action {
    @get:StringRes
    val title: Int

    @get:DrawableRes
    val icon: Int
    val permissions: List<String>
        get() = emptyList()
    val isConfigurable: Boolean
        get() = false

    @Keep
    data object HapticVibration : Action {
        override val title: Int = R.string.diy_action_haptic
        override val icon: Int = R.drawable.rounded_mobile_vibrate_24
    }

    @Keep
    data object TurnOnFlashlight : Action {
        override val title: Int = R.string.diy_action_flashlight_on
        override val icon: Int = R.drawable.round_flashlight_on_24
    }

    @Keep
    data object TurnOffFlashlight : Action {
        override val title: Int = R.string.diy_action_flashlight_off
        override val icon: Int = R.drawable.rounded_flashlight_on_24
    }

    @Keep
    data object ToggleFlashlight : Action {
        override val title: Int = R.string.diy_action_flashlight_toggle
        override val icon: Int = R.drawable.rounded_flashlight_on_24
    }

    @Keep
    data object TurnOnLowPower : Action {
        override val title: Int = R.string.diy_action_low_power_on
        override val icon: Int = R.drawable.rounded_battery_android_frame_shield_24
    }

    @Keep
    data object TurnOnCaffeinate : Action {
        override val title: Int = R.string.diy_action_caffeinate_on
        override val icon: Int = R.drawable.rounded_coffee_24
    }

    @Keep
    data object TurnOffCaffeinate : Action {
        override val title: Int = R.string.diy_action_caffeinate_off
        override val icon: Int = R.drawable.rounded_coffee_24
    }

    @Keep
    data object TurnOffLowPower : Action {
        override val title: Int = R.string.diy_action_low_power_off
        override val icon: Int = R.drawable.rounded_battery_android_frame_shield_24
    }

    @Keep
    data object MediaPlayPause : Action {
        override val title: Int = R.string.diy_action_media_play_pause
        override val icon: Int = R.drawable.round_play_arrow_24
    }

    @Keep
    data object MediaNext : Action {
        override val title: Int = R.string.diy_action_media_next
        override val icon: Int = R.drawable.rounded_skip_next_24
    }

    @Keep
    data object MediaPrevious : Action {
        override val title: Int = R.string.diy_action_media_previous
        override val icon: Int = R.drawable.rounded_skip_previous_24
    }

    @Keep
    data object ToggleMediaVolume : Action {
        override val title: Int = R.string.diy_action_toggle_media_volume
        override val icon: Int = R.drawable.rounded_mobile_sound_24
    }

    @Keep
    data object CycleSoundModes : Action {
        override val title: Int = R.string.diy_action_cycle_sound_modes
        override val icon: Int = R.drawable.rounded_volume_up_24
        override val permissions: List<String> = listOf("NOTIFICATION_POLICY")
    }

    @Keep
    data object ToggleMute : Action {
        override val title: Int = R.string.diy_action_toggle_mute
        override val icon: Int = R.drawable.rounded_volume_off_24
        override val permissions: List<String> = listOf("NOTIFICATION_POLICY")
    }

    @Keep
    data object ToggleDoNotDisturb : Action {
        override val title: Int = R.string.diy_action_toggle_dnd
        override val icon: Int = R.drawable.rounded_do_not_disturb_on_24
        override val permissions: List<String> = listOf("NOTIFICATION_POLICY")
    }

    @Keep
    data object OpenCamera : Action {
        override val title: Int = R.string.diy_action_open_camera
        override val icon: Int = R.drawable.rounded_photo_camera_24
    }

    @Keep
    data object OpenQrScanner : Action {
        override val title: Int = R.string.diy_action_open_qr_scanner
        override val icon: Int = R.drawable.rounded_qr_code_24
        override val permissions: List<String> = listOf("SHIZUKU")
    }

    @Keep
    data object OpenVideoCamera : Action {
        override val title: Int = R.string.diy_action_open_video_camera
        override val icon: Int = R.drawable.rounded_videocam_24
    }

    @Keep
    data object ToggleVibrate : Action {
        override val title: Int = R.string.diy_action_toggle_vibrate
        override val icon: Int = R.drawable.rounded_mobile_vibrate_24
        override val permissions: List<String> = listOf("NOTIFICATION_POLICY")
    }

    @Keep
    data object LikeCurrentSong : Action {
        override val title: Int = R.string.diy_action_like_current_song
        override val icon: Int = R.drawable.rounded_favorite_24
    }

    @Keep
    data object OpenNowPlayingApp : Action {
        override val title: Int = R.string.diy_action_open_now_playing_app
        override val icon: Int = R.drawable.rounded_motion_play_24
        override val permissions: List<String> = listOf("NOTIFICATION_LISTENER")
    }

    enum class CircleToSearchMethod { ACCESSIBILITY, SHIZUKU }

    @Keep
    data class CircleToSearch(
        @SerializedName("method") val method: CircleToSearchMethod = CircleToSearchMethod.ACCESSIBILITY,
    ) : Action {
        override val title: Int get() = R.string.diy_action_circle_to_search
        override val icon: Int get() = R.drawable.rounded_search_24
        override val permissions: List<String> get() =
            if (method == CircleToSearchMethod.SHIZUKU) listOf("shizuku", "root") else listOf("ACCESSIBILITY")
    }

    @Keep
    data object PinApp : Action {
        override val title: Int = R.string.diy_action_pin_app
        override val icon: Int = R.drawable.rounded_shield_lock_24
        override val permissions: List<String> = listOf("shizuku", "root")
    }

    @Keep
    data object ClearRecents : Action {
        override val title: Int = R.string.diy_action_clear_recents
        override val icon: Int = R.drawable.rounded_cleaning_services_24
        override val permissions: List<String> = listOf("shizuku", "root")
    }

    @Keep
    data object SplitScreen : Action {
        override val title: Int = R.string.diy_action_split_screen
        override val icon: Int = R.drawable.rounded_splitscreen_24
        override val permissions: List<String> = listOf("shizuku", "root")
    }

    @Keep
    data class OpenApp(
        @SerializedName("packageName") val packageName: String = "",
    ) : Action {
        override val title: Int get() = R.string.diy_action_open_app
        override val icon: Int get() = R.drawable.rounded_open_in_new_24
        override val isConfigurable: Boolean = true
    }

    @Keep
    data object TurnOnHotspot : Action {
        override val title: Int = R.string.diy_action_hotspot_on
        override val icon: Int = R.drawable.rounded_wifi_tethering_24
        override val permissions: List<String> = listOf("shizuku", "root")
    }

    @Keep
    data object TurnOffHotspot : Action {
        override val title: Int = R.string.diy_action_hotspot_off
        override val icon: Int = R.drawable.rounded_wifi_tethering_24
        override val permissions: List<String> = listOf("shizuku", "root")
    }

    @Keep
    data object TurnOnIsland : Action {
        override val title: Int = R.string.diy_action_island_turnon
        override val icon: Int = R.drawable.rounded_upcoming_24
    }

    @Keep
    data object TurnOffIsland : Action {
        override val title: Int = R.string.diy_action_island_turnoff
        override val icon: Int = R.drawable.rounded_upcoming_24
    }

    @Keep
    data object ToggleIsland : Action {
        override val title: Int = R.string.diy_action_island_toggle
        override val icon: Int = R.drawable.rounded_upcoming_24
    }

    @Keep
    data object ToggleHotspot : Action {
        override val title: Int = R.string.diy_action_hotspot_toggle
        override val icon: Int = R.drawable.rounded_wifi_tethering_24
        override val permissions: List<String> = listOf("shizuku", "root")
    }

    @Keep
    data object TurnOnDarkTheme : Action {
        override val title: Int = R.string.diy_action_dark_theme_on
        override val icon: Int = R.drawable.rounded_dark_mode_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOffDarkTheme : Action {
        override val title: Int = R.string.diy_action_dark_theme_off
        override val icon: Int = R.drawable.rounded_light_mode_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object ToggleDarkTheme : Action {
        override val title: Int = R.string.diy_action_dark_theme_toggle
        override val icon: Int = R.drawable.rounded_dark_mode_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOnShowTaps : Action {
        override val title: Int = R.string.diy_action_show_taps_on
        override val icon: Int = R.drawable.rounded_touch_app_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOffShowTaps : Action {
        override val title: Int = R.string.diy_action_show_taps_off
        override val icon: Int = R.drawable.rounded_touch_app_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object ToggleShowTaps : Action {
        override val title: Int = R.string.diy_action_show_taps_toggle
        override val icon: Int = R.drawable.rounded_touch_app_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOnBluetooth : Action {
        override val title: Int = R.string.diy_action_bluetooth_on
        override val icon: Int = R.drawable.rounded_bluetooth_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOffBluetooth : Action {
        override val title: Int = R.string.diy_action_bluetooth_off
        override val icon: Int = R.drawable.rounded_bluetooth_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object ToggleBluetooth : Action {
        override val title: Int = R.string.diy_action_bluetooth_toggle
        override val icon: Int = R.drawable.rounded_bluetooth_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOnWifi : Action {
        override val title: Int = R.string.diy_action_wifi_on
        override val icon: Int = R.drawable.rounded_android_wifi_4_bar_plus_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOffWifi : Action {
        override val title: Int = R.string.diy_action_wifi_off
        override val icon: Int = R.drawable.rounded_android_wifi_4_bar_plus_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object ToggleWifi : Action {
        override val title: Int = R.string.diy_action_wifi_toggle
        override val icon: Int = R.drawable.rounded_android_wifi_4_bar_plus_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOnCellularData : Action {
        override val title: Int = R.string.diy_action_cellular_on
        override val icon: Int = R.drawable.rounded_signal_cellular_alt_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOffCellularData : Action {
        override val title: Int = R.string.diy_action_cellular_off
        override val icon: Int = R.drawable.rounded_signal_cellular_alt_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object ToggleCellularData : Action {
        override val title: Int = R.string.diy_action_cellular_toggle
        override val icon: Int = R.drawable.rounded_signal_cellular_alt_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOnLocation : Action {
        override val title: Int = R.string.diy_action_location_on
        override val icon: Int = R.drawable.rounded_location_on_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOffLocation : Action {
        override val title: Int = R.string.diy_action_location_off
        override val icon: Int = R.drawable.rounded_location_on_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object ToggleLocation : Action {
        override val title: Int = R.string.diy_action_location_toggle
        override val icon: Int = R.drawable.rounded_location_on_24
        override val permissions: List<String> = listOf("SHIZUKU", "ROOT")
    }

    @Keep
    data object TurnOnAutoBrightness : Action {
        override val title: Int = R.string.diy_action_auto_brightness_on
        override val icon: Int = R.drawable.rounded_brightness_auto_24
        override val permissions: List<String> = listOf("WRITE_SETTINGS")
    }

    @Keep
    data object TurnOffAutoBrightness : Action {
        override val title: Int = R.string.diy_action_auto_brightness_off
        override val icon: Int = R.drawable.rounded_brightness_auto_24
        override val permissions: List<String> = listOf("WRITE_SETTINGS")
    }

    @Keep
    data object ToggleAutoBrightness : Action {
        override val title: Int = R.string.diy_action_auto_brightness_toggle
        override val icon: Int = R.drawable.rounded_brightness_auto_24
        override val permissions: List<String> = listOf("WRITE_SETTINGS")
    }

}
