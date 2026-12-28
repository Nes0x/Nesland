package com.sameerasw.essentials.utils

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository

data class BluetoothDeviceIcon(val id: String, @StringRes val label: Int, @DrawableRes val res: Int)

data class BluetoothDeviceIconGroup(@StringRes val title: Int, val icons: List<BluetoothDeviceIcon>)

object BluetoothDeviceIcons {
    val groups: List<BluetoothDeviceIconGroup> = listOf(
        BluetoothDeviceIconGroup(
            R.string.bt_icon_group_audio,
            listOf(
                BluetoothDeviceIcon("headphones", R.string.bt_icon_headphones, R.drawable.rounded_headphones_24),
                BluetoothDeviceIcon("earbuds_2", R.string.bt_icon_earbuds_2, R.drawable.rounded_earbuds_2_24),
                BluetoothDeviceIcon("earbud_left", R.string.bt_icon_earbud_left, R.drawable.rounded_earbud_left_24),
                BluetoothDeviceIcon("earbud_right", R.string.bt_icon_earbud_right, R.drawable.rounded_earbud_right_24),
                BluetoothDeviceIcon("earbud_case", R.string.bt_icon_earbud_case, R.drawable.rounded_earbud_case_24),
                BluetoothDeviceIcon("earbuds", R.string.bt_icon_earbuds, R.drawable.rounded_earbuds_24),
                BluetoothDeviceIcon("headset_mic", R.string.bt_icon_headset_mic, R.drawable.rounded_headset_mic_24),
                BluetoothDeviceIcon("speaker", R.string.bt_icon_speaker, R.drawable.rounded_speaker_24),
                BluetoothDeviceIcon("speaker_group", R.string.bt_icon_speaker_group, R.drawable.rounded_speaker_group_24),
                BluetoothDeviceIcon("soundbar", R.string.bt_icon_soundbar, R.drawable.rounded_soundbar_24),
                BluetoothDeviceIcon("home_speaker", R.string.bt_icon_home_speaker, R.drawable.rounded_home_speaker_24),
                BluetoothDeviceIcon("nest_audio", R.string.bt_icon_nest_audio, R.drawable.rounded_nest_audio_24),
                BluetoothDeviceIcon("hearing_aid", R.string.bt_icon_hearing_aid, R.drawable.rounded_hearing_aid_24),
                BluetoothDeviceIcon("hearing", R.string.bt_icon_hearing, R.drawable.rounded_hearing_24),
                BluetoothDeviceIcon("music_note", R.string.bt_icon_music_note, R.drawable.rounded_music_note_24),
                BluetoothDeviceIcon("radio", R.string.bt_icon_radio, R.drawable.rounded_radio_24),
                BluetoothDeviceIcon("piano", R.string.bt_icon_piano, R.drawable.rounded_piano_24),
                BluetoothDeviceIcon("mic", R.string.bt_icon_mic, R.drawable.rounded_mic_24),
            ),
        ),
        BluetoothDeviceIconGroup(
            R.string.bt_icon_group_wearables,
            listOf(
                BluetoothDeviceIcon("watch", R.string.bt_icon_watch, R.drawable.rounded_watch_24),
                BluetoothDeviceIcon("watch_wake", R.string.bt_icon_watch_wake, R.drawable.rounded_watch_wake_24),
                BluetoothDeviceIcon("fitness_center", R.string.bt_icon_fitness_center, R.drawable.rounded_fitness_center_24),
                BluetoothDeviceIcon("monitor_heart", R.string.bt_icon_monitor_heart, R.drawable.rounded_monitor_heart_24),
                BluetoothDeviceIcon("ecg_heart", R.string.bt_icon_ecg_heart, R.drawable.rounded_ecg_heart_24),
                BluetoothDeviceIcon("directions_run", R.string.bt_icon_directions_run, R.drawable.rounded_directions_run_24),
                BluetoothDeviceIcon("eyeglasses", R.string.bt_icon_eyeglasses, R.drawable.rounded_eyeglasses_24),
                BluetoothDeviceIcon("view_in_ar", R.string.bt_icon_view_in_ar, R.drawable.rounded_view_in_ar_24),
                BluetoothDeviceIcon("scale", R.string.bt_icon_scale, R.drawable.rounded_scale_24),
            ),
        ),
        BluetoothDeviceIconGroup(
            R.string.bt_icon_group_input,
            listOf(
                BluetoothDeviceIcon("keyboard", R.string.bt_icon_keyboard, R.drawable.rounded_keyboard_24),
                BluetoothDeviceIcon("keyboard_alt", R.string.bt_icon_keyboard_alt, R.drawable.rounded_keyboard_alt_24),
                BluetoothDeviceIcon("mouse", R.string.bt_icon_mouse, R.drawable.rounded_mouse_24),
                BluetoothDeviceIcon("trackpad_input", R.string.bt_icon_trackpad_input, R.drawable.rounded_trackpad_input_24),
                BluetoothDeviceIcon("stylus_note", R.string.bt_icon_stylus_note, R.drawable.rounded_stylus_note_24),
                BluetoothDeviceIcon("stylus", R.string.bt_icon_stylus, R.drawable.rounded_stylus_24),
                BluetoothDeviceIcon("joystick", R.string.bt_icon_joystick, R.drawable.rounded_joystick_24),
                BluetoothDeviceIcon("gamepad", R.string.bt_icon_gamepad, R.drawable.rounded_gamepad_24),
                BluetoothDeviceIcon("stadia_controller", R.string.bt_icon_stadia_controller, R.drawable.rounded_stadia_controller_24),
                BluetoothDeviceIcon("sports_esports", R.string.bt_icon_sports_esports, R.drawable.rounded_sports_esports_24),
                BluetoothDeviceIcon("videogame_asset", R.string.bt_icon_videogame_asset, R.drawable.rounded_videogame_asset_24),
                BluetoothDeviceIcon("settings_remote", R.string.bt_icon_settings_remote, R.drawable.rounded_settings_remote_24),
                BluetoothDeviceIcon("remote_gen", R.string.bt_icon_remote_gen, R.drawable.rounded_remote_gen_24),
            ),
        ),
        BluetoothDeviceIconGroup(
            R.string.bt_icon_group_computers,
            listOf(
                BluetoothDeviceIcon("laptop_mac", R.string.bt_icon_laptop_mac, R.drawable.rounded_laptop_mac_24),
                BluetoothDeviceIcon("laptop_windows", R.string.bt_icon_laptop_windows, R.drawable.rounded_laptop_windows_24),
                BluetoothDeviceIcon("laptop_chromebook", R.string.bt_icon_laptop_chromebook, R.drawable.rounded_laptop_chromebook_24),
                BluetoothDeviceIcon("computer", R.string.bt_icon_computer, R.drawable.rounded_computer_24),
                BluetoothDeviceIcon("desktop_windows", R.string.bt_icon_desktop_windows, R.drawable.rounded_desktop_windows_24),
                BluetoothDeviceIcon("desktop_mac", R.string.bt_icon_desktop_mac, R.drawable.rounded_desktop_mac_24),
                BluetoothDeviceIcon("monitor", R.string.bt_icon_monitor, R.drawable.rounded_monitor_24),
                BluetoothDeviceIcon("tv", R.string.bt_icon_tv, R.drawable.rounded_tv_24),
                BluetoothDeviceIcon("tv_gen", R.string.bt_icon_tv_gen, R.drawable.rounded_tv_gen_24),
                BluetoothDeviceIcon("smart_display", R.string.bt_icon_smart_display, R.drawable.rounded_smart_display_24),
                BluetoothDeviceIcon("tablet", R.string.bt_icon_tablet, R.drawable.rounded_tablet_24),
                BluetoothDeviceIcon("tablet_android", R.string.bt_icon_tablet_android, R.drawable.rounded_tablet_android_24),
                BluetoothDeviceIcon("tablet_mac", R.string.bt_icon_tablet_mac, R.drawable.rounded_tablet_mac_24),
                BluetoothDeviceIcon("smartphone", R.string.bt_icon_smartphone, R.drawable.rounded_smartphone_24),
                BluetoothDeviceIcon("phone_android", R.string.bt_icon_phone_android, R.drawable.rounded_phone_android_24),
                BluetoothDeviceIcon("phone_iphone", R.string.bt_icon_phone_iphone, R.drawable.rounded_phone_iphone_24),
            ),
        ),
        BluetoothDeviceIconGroup(
            R.string.bt_icon_group_cameras,
            listOf(
                BluetoothDeviceIcon("photo_camera", R.string.bt_icon_photo_camera, R.drawable.rounded_photo_camera_24),
                BluetoothDeviceIcon("camera", R.string.bt_icon_camera, R.drawable.rounded_camera_24),
                BluetoothDeviceIcon("videocam", R.string.bt_icon_videocam, R.drawable.rounded_videocam_24),
                BluetoothDeviceIcon("print", R.string.bt_icon_print, R.drawable.rounded_print_24),
            ),
        ),
        BluetoothDeviceIconGroup(
            R.string.bt_icon_group_vehicles,
            listOf(
                BluetoothDeviceIcon("directions_car", R.string.bt_icon_directions_car, R.drawable.rounded_directions_car_24),
                BluetoothDeviceIcon("electric_car", R.string.bt_icon_electric_car, R.drawable.rounded_electric_car_24),
                BluetoothDeviceIcon("two_wheeler", R.string.bt_icon_two_wheeler, R.drawable.rounded_two_wheeler_24),
                BluetoothDeviceIcon("pedal_bike", R.string.bt_icon_pedal_bike, R.drawable.rounded_pedal_bike_24),
                BluetoothDeviceIcon("electric_bike", R.string.bt_icon_electric_bike, R.drawable.rounded_electric_bike_24),
                BluetoothDeviceIcon("electric_scooter", R.string.bt_icon_electric_scooter, R.drawable.rounded_electric_scooter_24),
                BluetoothDeviceIcon("local_shipping", R.string.bt_icon_local_shipping, R.drawable.rounded_local_shipping_24),
                BluetoothDeviceIcon("directions_bus", R.string.bt_icon_directions_bus, R.drawable.rounded_directions_bus_24),
                BluetoothDeviceIcon("train", R.string.bt_icon_train, R.drawable.rounded_train_24),
                BluetoothDeviceIcon("flight", R.string.bt_icon_flight, R.drawable.rounded_flight_24),
                BluetoothDeviceIcon("directions_boat", R.string.bt_icon_directions_boat, R.drawable.rounded_directions_boat_24),
                BluetoothDeviceIcon("sports_motorsports", R.string.bt_icon_sports_motorsports, R.drawable.rounded_sports_motorsports_24),
                BluetoothDeviceIcon("ev_station", R.string.bt_icon_ev_station, R.drawable.rounded_ev_station_24),
            ),
        ),
        BluetoothDeviceIconGroup(
            R.string.bt_icon_group_trackers,
            listOf(
                BluetoothDeviceIcon("key", R.string.bt_icon_key, R.drawable.rounded_key_24),
                BluetoothDeviceIcon("nfc", R.string.bt_icon_nfc, R.drawable.rounded_nfc_24),
                BluetoothDeviceIcon("sell", R.string.bt_icon_sell, R.drawable.rounded_sell_24),
                BluetoothDeviceIcon("luggage", R.string.bt_icon_luggage, R.drawable.rounded_luggage_24),
                BluetoothDeviceIcon("backpack", R.string.bt_icon_backpack, R.drawable.rounded_backpack_24),
                BluetoothDeviceIcon("pets", R.string.bt_icon_pets, R.drawable.rounded_pets_24),
                BluetoothDeviceIcon("lock", R.string.bt_icon_lock, R.drawable.rounded_lock_24),
                BluetoothDeviceIcon("usb", R.string.bt_icon_usb, R.drawable.rounded_usb_24),
                BluetoothDeviceIcon("memory", R.string.bt_icon_memory, R.drawable.rounded_memory_24),
                BluetoothDeviceIcon("sensors", R.string.bt_icon_sensors, R.drawable.rounded_sensors_24),
                BluetoothDeviceIcon("thermostat", R.string.bt_icon_thermostat, R.drawable.rounded_thermostat_24),
                BluetoothDeviceIcon("lightbulb", R.string.bt_icon_lightbulb, R.drawable.rounded_lightbulb_24),
                BluetoothDeviceIcon("flashlight_on", R.string.island_lifecycle_flashlight, R.drawable.rounded_flashlight_on_24),
                BluetoothDeviceIcon("power", R.string.bt_icon_power, R.drawable.rounded_power_24),
                BluetoothDeviceIcon("router", R.string.bt_icon_router, R.drawable.rounded_router_24),
                BluetoothDeviceIcon("hub", R.string.bt_icon_hub, R.drawable.rounded_hub_24),
                BluetoothDeviceIcon("cast", R.string.bt_icon_cast, R.drawable.rounded_cast_24),
                BluetoothDeviceIcon("robot_2", R.string.bt_icon_robot_2, R.drawable.rounded_robot_2_24),
                BluetoothDeviceIcon("vacuum", R.string.bt_icon_vacuum, R.drawable.rounded_vacuum_24),
                BluetoothDeviceIcon("mop", R.string.bt_icon_mop, R.drawable.rounded_mop_24),
                BluetoothDeviceIcon("cleaning_services", R.string.bt_icon_cleaning_services, R.drawable.rounded_cleaning_services_24),
                BluetoothDeviceIcon("microwave", R.string.bt_icon_microwave, R.drawable.rounded_microwave_24),
                BluetoothDeviceIcon("smart_toy", R.string.bt_icon_smart_toy, R.drawable.rounded_smart_toy_24),
                BluetoothDeviceIcon("toys", R.string.bt_icon_toys, R.drawable.rounded_toys_24),
                BluetoothDeviceIcon("health_and_safety", R.string.bt_icon_health_and_safety, R.drawable.rounded_health_and_safety_24),
                BluetoothDeviceIcon("sports_soccer", R.string.bt_icon_sports_soccer, R.drawable.rounded_sports_soccer_24),
                BluetoothDeviceIcon("sports_tennis", R.string.bt_icon_sports_tennis, R.drawable.rounded_sports_tennis_24),
                BluetoothDeviceIcon("sports_basketball", R.string.bt_icon_sports_basketball, R.drawable.rounded_sports_basketball_24),
                BluetoothDeviceIcon("sports_baseball", R.string.bt_icon_sports_baseball, R.drawable.rounded_sports_baseball_24),
                BluetoothDeviceIcon("bluetooth", R.string.bt_icon_bluetooth, R.drawable.rounded_bluetooth_24),
                BluetoothDeviceIcon("bluetooth_connected", R.string.bt_icon_bluetooth_connected, R.drawable.rounded_bluetooth_connected_24),
                BluetoothDeviceIcon("devices_other", R.string.bt_icon_devices_other, R.drawable.rounded_devices_other_24),
                BluetoothDeviceIcon("bed", R.string.bt_icon_bed, R.drawable.rounded_bed_24),
                BluetoothDeviceIcon("bedtime", R.string.bt_icon_bedtime, R.drawable.rounded_bedtime_24),
                BluetoothDeviceIcon("restaurant", R.string.bt_icon_restaurant, R.drawable.rounded_restaurant_24),
                BluetoothDeviceIcon("dock", R.string.bt_icon_dock, R.drawable.rounded_dock_24),
                BluetoothDeviceIcon("cable", R.string.bt_icon_cable, R.drawable.rounded_cable_24),
                BluetoothDeviceIcon("light_mode", R.string.bt_icon_light_mode, R.drawable.rounded_light_mode_24),
            ),
        ),
    )

    private const val KEY_OVERRIDES = "bluetooth_device_icon_overrides"

    private val byId: Map<String, BluetoothDeviceIcon> by lazy { groups.flatMap { it.icons }.associateBy { it.id } }

    private fun overrides(context: Context): Map<String, String> =
        try {
            val json = SettingsRepository(context).getString(KEY_OVERRIDES, null) ?: return emptyMap()
            Gson().fromJson(json, object : TypeToken<Map<String, String>>() {}.type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }

    fun getOverrideId(context: Context, address: String): String? = overrides(context)[address]

    fun setOverride(context: Context, address: String, iconId: String?) {
        val next = overrides(context).toMutableMap()
        if (iconId == null) next.remove(address) else next[address] = iconId
        SettingsRepository(context).putString(KEY_OVERRIDES, Gson().toJson(next))
    }

    fun resolve(context: Context, address: String?, name: String): Int {
        val id = address?.let { overrides(context)[it] }
        return id?.let { byId[it]?.res } ?: auto(name)
    }

    fun auto(name: String): Int {
        fun has(vararg keys: String) = keys.any { name.contains(it, ignoreCase = true) }
        return when {
            has("watch", "gear", "fit", "band", "amazfit", "garmin", "galaxy ring") -> R.drawable.rounded_watch_24
            has("bud", "pod", "ear", "tws", "freebuds", "wf-") -> R.drawable.rounded_earbuds_2_24
            has("soundbar") -> R.drawable.rounded_soundbar_24
            has("speaker", "boom", "jbl", "homepod") -> R.drawable.rounded_speaker_24
            has("head", "momentum", "audio", "sound", "wh-", "xm", "buds max") -> R.drawable.rounded_headphones_24
            has("keyboard", "keys") -> R.drawable.rounded_keyboard_24
            has("mouse", "mx master") -> R.drawable.rounded_mouse_24
            has("trackpad") -> R.drawable.rounded_trackpad_input_24
            has("controller", "gamepad", "dualsense", "dualshock", "xbox", "joy-con") -> R.drawable.rounded_stadia_controller_24
            has("pen", "stylus") -> R.drawable.rounded_stylus_note_24
            has("macbook", "laptop", "notebook", "thinkpad") -> R.drawable.rounded_laptop_mac_24
            has("desktop", "computer") -> R.drawable.rounded_computer_24
            has("tv", "bravia", "roku", "chromecast") -> R.drawable.rounded_tv_24
            has("ipad") -> R.drawable.rounded_tablet_android_24
            has("iphone", "pixel", "galaxy", "phone", "oneplus", "xiaomi") -> R.drawable.rounded_smartphone_24
            has("car", "bmw", "audi", "tesla", "toyota", "honda") -> R.drawable.rounded_directions_car_24
            has("tag", "tile", "airtag", "tracker", "key") -> R.drawable.rounded_sell_24
            has("print") -> R.drawable.rounded_print_24
            has("glass", "ray-ban", "vr", "quest") -> R.drawable.rounded_eyeglasses_24
            else -> R.drawable.rounded_bluetooth_24
        }
    }
}
