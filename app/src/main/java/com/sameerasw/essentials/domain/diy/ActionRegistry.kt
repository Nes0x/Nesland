/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Models & Registries
 * File: ActionRegistry.kt
 * Description: Central registry providing categorised action lists for Button Remap.
 */

package com.sameerasw.essentials.domain.diy

import android.os.Build
import pl.nes0x.nesland.R

object ActionRegistry {
    data class ActionCategory(
        val titleRes: Int,
        val actions: List<Action>,
    )

    /**
     * Returns all action categories available for the given context.
     *
     * @param sdkInt Current SDK level, used to gate Android-version-specific actions.
     * @param screenOnOnly When true, actions that only make sense with the screen on (e.g. screenshot) are included;
     *                     when false they are excluded. Used by Button Remap screen-off tab.
     */
    fun getCategories(
        sdkInt: Int = Build.VERSION.SDK_INT,
        screenOnOnly: Boolean? = null,
    ): List<ActionCategory> {
        val connectivityActions =
            listOf(
                Action.TurnOnWifi,
                Action.TurnOffWifi,
                Action.ToggleWifi,
                Action.TurnOnBluetooth,
                Action.TurnOffBluetooth,
                Action.ToggleBluetooth,
                Action.TurnOnCellularData,
                Action.TurnOffCellularData,
                Action.ToggleCellularData,
                Action.TurnOnLocation,
                Action.TurnOffLocation,
                Action.ToggleLocation,
                Action.TurnOnHotspot,
                Action.TurnOffHotspot,
                Action.ToggleHotspot,
            )

        val displayActions =
            buildList {
                add(Action.TurnOnDarkTheme)
                add(Action.TurnOffDarkTheme)
                add(Action.ToggleDarkTheme)
                add(Action.TurnOnShowTaps)
                add(Action.TurnOffShowTaps)
                add(Action.ToggleShowTaps)
                add(Action.TurnOnAutoBrightness)
                add(Action.TurnOffAutoBrightness)
                add(Action.ToggleAutoBrightness)
                add(Action.TurnOnCaffeinate)
                add(Action.TurnOffCaffeinate)
            }

        val appsActions =
            listOf(
                Action.OpenApp(),
                Action.PinApp,
                Action.SplitScreen,
                Action.ClearRecents,
                Action.OpenCamera,
                Action.OpenVideoCamera,
                Action.OpenQrScanner,
            )

        val systemActions =
            buildList {
                add(Action.TurnOnFlashlight)
                add(Action.TurnOffFlashlight)
                add(Action.ToggleFlashlight)
                add(Action.TurnOnLowPower)
                add(Action.TurnOffLowPower)
                add(Action.CircleToSearch())
            }

        val soundMediaActions =
            buildList {
                add(Action.CycleSoundModes)
                add(Action.ToggleMute)
                add(Action.ToggleDoNotDisturb)
                add(Action.ToggleVibrate)
                add(Action.HapticVibration)
                add(Action.ToggleMediaVolume)
                add(Action.MediaPlayPause)
                add(Action.MediaNext)
                add(Action.MediaPrevious)
                add(Action.LikeCurrentSong)
                add(Action.OpenNowPlayingApp)
            }

        return listOf(
            ActionCategory(R.string.diy_category_connectivity, connectivityActions),
            ActionCategory(R.string.diy_category_display, displayActions),
            ActionCategory(R.string.diy_category_apps, appsActions),
            ActionCategory(R.string.diy_category_system, systemActions),
            ActionCategory(R.string.diy_category_sound_media, soundMediaActions),
        )
    }

    fun getLockscreenCategories(sdkInt: Int = Build.VERSION.SDK_INT): List<ActionCategory> =
        listOf(
            ActionCategory(
                R.string.diy_category_pixel_shortcuts,
                listOf(
                    Action.ToggleFlashlight,
                    Action.ToggleDoNotDisturb,
                    Action.ToggleMute,
                    Action.OpenCamera,
                    Action.OpenVideoCamera,
                    Action.OpenQrScanner,
                ),
            ),
        ) + getCategories(sdkInt, screenOnOnly = true)
}
