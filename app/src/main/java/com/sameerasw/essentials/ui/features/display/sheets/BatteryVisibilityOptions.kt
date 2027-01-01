package com.sameerasw.essentials.ui.features.display.sheets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.content.SharedPreferences
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.BatteryAlert
import com.sameerasw.essentials.island.model.BatteryAlertMode
import com.sameerasw.essentials.island.model.BatteryDisplayMode
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import pl.nes0x.nesland.R

internal const val PHONE_BATTERY_VISIBILITY_LINK = "island_battery_options_island_battery_only_low_title"
internal const val DEVICE_BATTERY_VISIBILITY_LINK = "island_devices_battery_options_island_battery_only_low_title"
internal const val PHONE_BATTERY_ALERT_LINK = "island_battery_options_island_battery_peek_alerts_title"
internal const val PHONE_BATTERY_LEVEL_LINK = "island_battery_options_visibility_level"
internal const val DEVICE_BATTERY_LEVEL_LINK = "island_devices_battery_options_visibility_level"

@Composable
internal fun BatteryVisibilityOptions(devices: Boolean = false) {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository.islandEditor(context) }
    var mode by remember(settings, devices) { mutableStateOf(settings.getIslandBatteryDisplayMode(devices)) }
    var alerts by remember(settings) { mutableStateOf(settings.getIslandBatteryAlertMode()) }
    var level by remember(settings) { mutableStateOf(settings.getIslandBatteryVisibilityLevel(devices).toFloat()) }
    DisposableEffect(settings, devices) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                null, SettingsRepository.KEY_ISLAND_BATTERY_DISPLAY_MODE, SettingsRepository.KEY_ISLAND_DEVICES_BATTERY_DISPLAY_MODE,
                SettingsRepository.KEY_ISLAND_BATTERY_ONLY_LOW, SettingsRepository.KEY_ISLAND_DEVICES_BATTERY_ONLY_LOW ->
                    mode = settings.getIslandBatteryDisplayMode(devices)
            }
            if (key == null || key == SettingsRepository.KEY_ISLAND_BATTERY_ALERT_MODE ||
                key == SettingsRepository.KEY_ISLAND_BATTERY_PEEK_ALERTS) alerts = settings.getIslandBatteryAlertMode()
            if (key == null || key == SettingsRepository.KEY_ISLAND_BATTERY_VISIBILITY_LEVEL ||
                key == SettingsRepository.KEY_ISLAND_DEVICES_BATTERY_VISIBILITY_LEVEL ||
                key == SettingsRepository.KEY_DUO_BATTERY_LOW_LEVEL) level = settings.getIslandBatteryVisibilityLevel(devices).toFloat()
        }
        settings.registerOnSharedPreferenceChangeListener(listener)
        onDispose { settings.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val link = if (devices) DEVICE_BATTERY_VISIBILITY_LINK else PHONE_BATTERY_VISIBILITY_LINK
    RoundedCardContainer {
        BatteryModePicker(
            titleRes = R.string.battery_display_when,
            selected = mode,
            options = if (devices) BatteryDisplayMode.deviceModes else BatteryDisplayMode.entries,
            label = { it.label() },
            helpRes = if (devices) R.string.device_battery_display_help else R.string.phone_battery_display_help,
            modifier = Modifier.highlight(link),
            onSelected = {
                mode = it
                settings.setIslandBatteryDisplayMode(it, devices)
            },
        )
        if (!devices) {
            BatteryModePicker(
                titleRes = R.string.battery_alert_when,
                selected = alerts,
                options = BatteryAlertMode.entries,
                label = { it.label() },
                helpRes = R.string.phone_battery_alert_help,
                descriptionRes = R.string.battery_alert_required.takeIf {
                    mode == BatteryDisplayMode.AlertsOnly && alerts == BatteryAlertMode.Off
                },
                modifier = Modifier.highlight(PHONE_BATTERY_ALERT_LINK),
                onSelected = {
                    alerts = it
                    settings.setIslandBatteryAlertMode(it)
                },
            )
        }
        val levelLink = if (devices) DEVICE_BATTERY_LEVEL_LINK else PHONE_BATTERY_LEVEL_LINK
        if (mode.usesLowLevel || (!devices && alerts.includes(BatteryAlert.Low)) || LocalHighlightSetting.current == levelLink) {
            ConfigSliderItem(
                titleRes = R.string.battery_visibility_level_title,
                value = level,
                onValueChange = { level = kotlin.math.round(it) },
                onValueChangeFinished = { settings.setIslandBatteryVisibilityLevel(level.toInt(), devices) },
                valueRange = 1f..99f,
                steps = 97,
                increment = 1f,
                valueFormatter = { "${it.toInt()}%" },
                iconRes = R.drawable.rounded_percent_24,
                helpTextRes = if (devices) R.string.device_battery_visibility_level_help else R.string.battery_visibility_level_help,
                modifier = Modifier.highlight(levelLink),
            )
        }
    }
}

@Composable
private fun <T> BatteryModePicker(
    titleRes: Int,
    selected: T,
    options: List<T>,
    label: (T) -> Int,
    helpRes: Int,
    modifier: Modifier,
    descriptionRes: Int? = null,
    onSelected: (T) -> Unit,
) {
    ConfigPickerItem(
        title = stringResource(titleRes),
        titleRes = titleRes,
        selectedValue = stringResource(label(selected)),
        iconRes = R.drawable.rounded_filter_alt_24,
        helpTextRes = helpRes,
        descriptionRes = descriptionRes,
        modifier = modifier,
    ) {
        options.forEach { option ->
            SegmentedDropdownMenuItem(labelRes = label(option), onClick = { onSelected(option) })
        }
    }
}

private fun BatteryDisplayMode.label(): Int = when (this) {
    BatteryDisplayMode.Always -> R.string.island_lock_mode_always
    BatteryDisplayMode.Charging -> R.string.battery_display_charging
    BatteryDisplayMode.Low -> R.string.island_battery_state_low
    BatteryDisplayMode.ChargingOrLow -> R.string.battery_charging_or_low
    BatteryDisplayMode.PowerSaving -> R.string.island_battery_state_saver
    BatteryDisplayMode.AlertsOnly -> R.string.battery_display_alerts_only
}

private fun BatteryAlertMode.label(): Int = when (this) {
    BatteryAlertMode.Off -> R.string.battery_alert_off
    BatteryAlertMode.All -> R.string.battery_alert_all
    BatteryAlertMode.Charging -> R.string.battery_alert_charging
    BatteryAlertMode.Low -> R.string.battery_alert_low
    BatteryAlertMode.ChargingOrLow -> R.string.battery_alert_charging_or_low
    BatteryAlertMode.PowerSaving -> R.string.battery_alert_saver
}
