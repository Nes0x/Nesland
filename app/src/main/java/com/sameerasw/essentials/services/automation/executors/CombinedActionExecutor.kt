/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Background Services & Receivers
 * File: CombinedActionExecutor.kt
 * Description: Background service component for CombinedActionExecutor.kt.
 */

package com.sameerasw.essentials.services.automation.executors

import android.app.ActivityManager
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import android.view.KeyEvent
import android.widget.Toast
import androidx.core.location.LocationManagerCompat
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.controller.CaffeinateController
import com.sameerasw.essentials.domain.controller.HotspotController
import com.sameerasw.essentials.domain.diy.Action
import com.sameerasw.essentials.services.NotificationListener
import com.sameerasw.essentials.services.tiles.ScreenOffAccessibilityService
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.utils.ShizukuUtils
import com.sameerasw.essentials.utils.SplitScreenUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

object CombinedActionExecutor {
    private suspend fun vibrateModeHaptic(context: Context) {
        delay(350)
        HapticUtil.performStrongDoubleHaptic(context)
    }

    const val ACTION_SEQUENCE_GAP_MS = 150L

    suspend fun execute(
        context: Context,
        action: Action,
    ) {
        withContext(Dispatchers.Main) {
            when (action) {
                is Action.TurnOnLowPower -> setLowPowerMode(context, true)
                is Action.TurnOnCaffeinate -> CaffeinateController.start(context)
                is Action.TurnOffCaffeinate -> CaffeinateController.cancelAll(context)
                is Action.TurnOffLowPower -> setLowPowerMode(context, false)
                is Action.HapticVibration -> {
                    HapticUtil.performCustomHaptic(context, 0.6f)
                }

                is Action.TurnOnFlashlight -> toggleFlashlight(context, true)
                is Action.TurnOffFlashlight -> toggleFlashlight(context, false)
                is Action.ToggleFlashlight -> {
                    val camManager =
                        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                    try {
                        camManager.cameraIdList[0]
                        camManager.registerTorchCallback(
                            object : CameraManager.TorchCallback() {
                                override fun onTorchModeChanged(
                                    cameraId: String,
                                    enabled: Boolean,
                                ) {
                                    super.onTorchModeChanged(cameraId, enabled)
                                    camManager.unregisterTorchCallback(this)
                                    try {
                                        camManager.setTorchMode(cameraId, !enabled)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                            },
                            null,
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                is Action.MediaPlayPause -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    am.dispatchMediaKeyEvent(
                        KeyEvent(
                            KeyEvent.ACTION_DOWN,
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        ),
                    )
                    am.dispatchMediaKeyEvent(
                        KeyEvent(
                            KeyEvent.ACTION_UP,
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        ),
                    )
                }

                is Action.MediaNext -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    am.dispatchMediaKeyEvent(
                        KeyEvent(
                            KeyEvent.ACTION_DOWN,
                            KeyEvent.KEYCODE_MEDIA_NEXT,
                        ),
                    )
                    am.dispatchMediaKeyEvent(
                        KeyEvent(
                            KeyEvent.ACTION_UP,
                            KeyEvent.KEYCODE_MEDIA_NEXT,
                        ),
                    )
                }

                is Action.MediaPrevious -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    am.dispatchMediaKeyEvent(
                        KeyEvent(
                            KeyEvent.ACTION_DOWN,
                            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                        ),
                    )
                    am.dispatchMediaKeyEvent(
                        KeyEvent(
                            KeyEvent.ACTION_UP,
                            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                        ),
                    )
                }

                is Action.ToggleMediaVolume -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val currentVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val prefs =
                        context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)

                    if (currentVolume > 0) {
                        prefs.edit().putInt("last_media_volume", currentVolume).apply()
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
                    } else {
                        val lastVolume =
                            prefs.getInt(
                                "last_media_volume",
                                am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) / 2,
                            )
                        am.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            lastVolume,
                            AudioManager.FLAG_SHOW_UI,
                        )
                    }
                }

                is Action.CycleSoundModes -> {
                    com.sameerasw.essentials.services.handlers
                        .SoundModeHandler(context)
                        .cycleNextMode()
                }

                is Action.ToggleDoNotDisturb -> {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    if (nm.isNotificationPolicyAccessGranted) {
                        nm.setInterruptionFilter(
                            if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                                NotificationManager.INTERRUPTION_FILTER_PRIORITY
                            } else {
                                NotificationManager.INTERRUPTION_FILTER_ALL
                            },
                        )
                    }
                }

                is Action.OpenCamera -> {
                    // The secure camera opens over the lock screen without unlocking, like the Pixel shortcut
                    val isLocked =
                        (context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager)
                            .isKeyguardLocked
                    val cameraAction =
                        if (isLocked) {
                            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE
                        } else {
                            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
                        }
                    try {
                        context.startActivity(Intent(cameraAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                is Action.OpenQrScanner -> openQrScanner(context)

                is Action.OpenVideoCamera -> {
                    try {
                        context.startActivity(
                            Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                is Action.ToggleMute -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    com.sameerasw.essentials.services.handlers.SoundModeHandler(context).setMode(
                        if (am.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                            AudioManager.RINGER_MODE_NORMAL
                        } else {
                            AudioManager.RINGER_MODE_SILENT
                        },
                    )
                }

                is Action.ToggleVibrate -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val enteringVibrate = am.ringerMode != AudioManager.RINGER_MODE_VIBRATE
                    com.sameerasw.essentials.services.handlers.SoundModeHandler(context).setMode(
                        if (enteringVibrate) AudioManager.RINGER_MODE_VIBRATE else AudioManager.RINGER_MODE_NORMAL,
                    )
                    if (enteringVibrate) vibrateModeHaptic(context)
                }

                is Action.LikeCurrentSong -> {
                    context.sendBroadcast(
                        Intent("pl.nes0x.nesland.ACTION_LIKE_CURRENT_SONG").setPackage(
                            context.packageName,
                        ),
                    )
                }

                is Action.OpenNowPlayingApp -> {
                    openNowPlayingApp(context)
                }

                is Action.CircleToSearch -> {
                    com.sameerasw.essentials.utils.OmniTriggerUtil
                        .trigger(context, useShizuku = action.method == Action.CircleToSearchMethod.SHIZUKU)
                }

                is Action.SplitScreen -> SplitScreenUtil.toggle(context)

                is Action.ClearRecents ->
                    ShellUtils.runCommand(
                        context,
                        "cmd statusbar wmshell-passthrough recents clearAll",
                        context.getString(R.string.diy_action_clear_recents),
                    )

                is Action.OpenApp -> {
                    try {
                        val launchIntent =
                            context.packageManager.getLaunchIntentForPackage(action.packageName)
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchIntent)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                is Action.TurnOnHotspot -> setHotspotEnabled(context, true)
                is Action.TurnOffHotspot -> setHotspotEnabled(context, false)
                is Action.ToggleHotspot -> setHotspotEnabled(context, !isHotspotEnabled(context))

                is Action.TurnOnIsland -> SettingsRepository(context).setIslandEnabled(true)
                is Action.TurnOffIsland -> SettingsRepository(context).setIslandEnabled(false)
                is Action.ToggleIsland -> SettingsRepository(context).let { it.setIslandEnabled(!it.isIslandEnabled()) }

                is Action.PinApp -> {
                    try {
                        val useActivityTask = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        val serviceName =
                            if (useActivityTask) "activity_task" else Context.ACTIVITY_SERVICE
                        val stubClassName =
                            if (useActivityTask) "android.app.IActivityTaskManager\$Stub" else "android.app.IActivityManager\$Stub"
                        val interfaceClassName =
                            if (useActivityTask) "android.app.IActivityTaskManager" else "android.app.IActivityManager"

                        val binder = requireNotNull(SystemServiceHelper.getSystemService(serviceName)) { "$serviceName service unavailable" }
                        val stubClass = Class.forName(stubClassName)
                        val interfaceClass = Class.forName(interfaceClassName)

                        val serviceInstance =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                org.lsposed.hiddenapibypass.HiddenApiBypass.invoke(
                                    stubClass,
                                    null,
                                    "asInterface",
                                    ShizukuBinderWrapper(binder),
                                )
                            } else {
                                val asInterfaceMethod =
                                    stubClass.getMethod("asInterface", android.os.IBinder::class.java)
                                asInterfaceMethod.invoke(null, ShizukuBinderWrapper(binder))
                            }

                        val tasks =
                            if (useActivityTask) {
                                org.lsposed.hiddenapibypass.HiddenApiBypass.invoke(
                                    interfaceClass,
                                    serviceInstance,
                                    "getTasks",
                                    5,
                                    false,
                                    false,
                                    0,
                                ) as List<*>
                            } else {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                    org.lsposed.hiddenapibypass.HiddenApiBypass.invoke(
                                        interfaceClass,
                                        serviceInstance,
                                        "getTasks",
                                        5,
                                        0,
                                    ) as List<*>
                                } else {
                                    val getTasksMethod =
                                        interfaceClass.getMethod(
                                            "getTasks",
                                            Int::class.javaPrimitiveType,
                                            Int::class.javaPrimitiveType,
                                        )
                                    getTasksMethod.invoke(serviceInstance, 5, 0) as List<*>
                                }
                            }

                        var targetTaskId = -1
                        for (task in tasks) {
                            val taskInfo = task as? ActivityManager.RunningTaskInfo ?: continue
                            val topActivity = taskInfo.topActivity
                            if (topActivity != null && topActivity.packageName != context.packageName) {
                                targetTaskId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) taskInfo.taskId else @Suppress("DEPRECATION") taskInfo.id
                                break
                            }
                        }

                        if (targetTaskId == -1 && tasks.isNotEmpty()) {
                            val firstTask = tasks.firstOrNull() as? ActivityManager.RunningTaskInfo
                            if (firstTask != null) {
                                targetTaskId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) firstTask.taskId else @Suppress("DEPRECATION") firstTask.id
                            }
                        }

                        if (targetTaskId != -1) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                org.lsposed.hiddenapibypass.HiddenApiBypass.invoke(
                                    interfaceClass,
                                    serviceInstance,
                                    "startSystemLockTaskMode",
                                    targetTaskId,
                                )
                            } else {
                                val startLockTaskMethod =
                                    interfaceClass.getMethod(
                                        "startSystemLockTaskMode",
                                        Int::class.javaPrimitiveType,
                                    )
                                startLockTaskMethod.invoke(serviceInstance, targetTaskId)
                            }
                        } else {
                            Toast
                                .makeText(
                                    context,
                                    context.getString(R.string.diy_no_foreground_task),
                                    Toast.LENGTH_SHORT,
                                ).show()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast
                            .makeText(
                                context,
                                context.getString(R.string.diy_pin_app_failed),
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                }

                is Action.TurnOnBluetooth -> setBluetoothEnabled(context, true)
                is Action.TurnOffBluetooth -> setBluetoothEnabled(context, false)
                is Action.ToggleBluetooth ->
                    isBluetoothEnabled(context)?.let { setBluetoothEnabled(context, !it) }
                        ?: showStateUnknown(context, R.string.diy_action_bluetooth_toggle)
                is Action.TurnOnWifi -> setWifiEnabled(context, true)
                is Action.TurnOffWifi -> setWifiEnabled(context, false)
                is Action.ToggleWifi ->
                    isWifiEnabled(context)?.let { setWifiEnabled(context, !it) }
                        ?: showStateUnknown(context, R.string.diy_action_wifi_toggle)
                is Action.TurnOnCellularData -> setCellularDataEnabled(context, true)
                is Action.TurnOffCellularData -> setCellularDataEnabled(context, false)
                is Action.ToggleCellularData ->
                    isCellularDataEnabled(context)?.let { setCellularDataEnabled(context, !it) }
                        ?: showStateUnknown(context, R.string.diy_action_cellular_toggle)
                is Action.TurnOnLocation -> setLocationEnabled(context, true)
                is Action.TurnOffLocation -> setLocationEnabled(context, false)
                is Action.ToggleLocation -> setLocationEnabled(context, !isLocationEnabled(context))
                is Action.TurnOnDarkTheme -> setDarkTheme(context, true)
                is Action.TurnOffDarkTheme -> setDarkTheme(context, false)
                is Action.ToggleDarkTheme -> setDarkTheme(context, !isDarkTheme(context))
                is Action.TurnOnShowTaps -> setShowTaps(context, true)
                is Action.TurnOffShowTaps -> setShowTaps(context, false)
                is Action.ToggleShowTaps -> setShowTaps(context, !isShowTaps(context))
                is Action.TurnOnAutoBrightness -> setAutoBrightnessEnabled(context, true)
                is Action.TurnOffAutoBrightness -> setAutoBrightnessEnabled(context, false)
                is Action.ToggleAutoBrightness -> setAutoBrightnessEnabled(context, !isAutoBrightnessEnabled(context))
            }
        }
    }

    private fun toggleFlashlight(
        context: Context,
        on: Boolean,
    ) {
        val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            val cameraId = camManager.cameraIdList[0]
            camManager.setTorchMode(cameraId, on)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    internal fun isHotspotEnabled(context: Context): Boolean =
        try {
            val wifiManager =
                context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val result =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    org.lsposed.hiddenapibypass.HiddenApiBypass.invoke(
                        WifiManager::class.java,
                        wifiManager,
                        "isWifiApEnabled",
                    )
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager::class.java.getMethod("isWifiApEnabled").invoke(wifiManager)
                }
            result as? Boolean ?: false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }

    private fun setHotspotEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && ShellUtils.usesShizukuBinder(context) && ShizukuUtils.hasPermission()) {
            try {
                HotspotController.setEnabled(context, enabled)
                return
            } catch (e: Exception) {
                Log.e("CombinedActionExecutor", "Tethering via Shizuku failed, falling back to shell", e)
            }
        }
        val command = if (enabled) "cmd wifi start-softap" else "cmd wifi stop-softap"
        ShellUtils.runCommand(
            context,
            command,
            featureName = context.getString(if (enabled) R.string.diy_action_hotspot_on else R.string.diy_action_hotspot_off),
        )
    }

    private fun setLowPowerMode(
        context: Context,
        on: Boolean,
    ) {
        val value = if (on) 1 else 0
        try {
            Settings.Global
                .putInt(context.contentResolver, "low_power", value)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    internal fun isWifiEnabled(context: Context): Boolean? =
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            when (wifiManager.wifiState) {
                WifiManager.WIFI_STATE_ENABLED, WifiManager.WIFI_STATE_ENABLING -> true
                WifiManager.WIFI_STATE_DISABLED, WifiManager.WIFI_STATE_DISABLING -> false
                else -> null
            }
        } catch (_: Exception) {
            null
        }

    internal fun isBluetoothEnabled(context: Context): Boolean? =
        try {
            val adapter = (context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
            when (adapter?.state) {
                BluetoothAdapter.STATE_ON, BluetoothAdapter.STATE_TURNING_ON -> true
                BluetoothAdapter.STATE_OFF, BluetoothAdapter.STATE_TURNING_OFF -> false
                else -> null
            }
        } catch (_: Exception) {
            null
        }

    private fun setBluetoothEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        val state = if (enabled) "enable" else "disable"
        ShellUtils.runCommand(
            context,
            "cmd bluetooth_manager $state || svc bluetooth $state",
            featureName = context.getString(if (enabled) R.string.diy_action_bluetooth_on else R.string.diy_action_bluetooth_off),
        )
    }

    private fun setWifiEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        val state = if (enabled) "enable" else "disable"
        ShellUtils.runCommand(
            context,
            "svc wifi $state",
            featureName = context.getString(if (enabled) R.string.diy_action_wifi_on else R.string.diy_action_wifi_off),
        )
    }

    @Suppress("MissingPermission")
    internal fun isCellularDataEnabled(context: Context): Boolean? =
        try {
            (context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager).isDataEnabled
        } catch (_: Exception) {
            readMobileDataSetting(context)
        }

    private fun readMobileDataSetting(context: Context): Boolean? {
        val subId = SubscriptionManager.getDefaultDataSubscriptionId()
        val keys =
            buildList {
                if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) add("mobile_data$subId")
                add("mobile_data")
            }
        for (key in keys) {
            val value =
                try {
                    Settings.Global.getInt(context.contentResolver, key, -1)
                } catch (_: Exception) {
                    -1
                }
            if (value == 1) return true
            if (value == 0) return false
        }
        return null
    }

    private fun showStateUnknown(
        context: Context,
        actionTitle: Int,
    ) {
        android.util.Log.w("CombinedActionExecutor", "Could not read current state for ${context.getString(actionTitle)}")
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            Toast
                .makeText(
                    context,
                    context.getString(R.string.diy_action_state_unknown, context.getString(actionTitle)),
                    Toast.LENGTH_SHORT,
                ).show()
        }
    }

    private fun setCellularDataEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        val state = if (enabled) "enable" else "disable"
        ShellUtils.runCommand(
            context,
            "svc data $state",
            featureName = context.getString(if (enabled) R.string.diy_action_cellular_on else R.string.diy_action_cellular_off),
        )
    }

    internal fun isLocationEnabled(context: Context): Boolean =
        context.getSystemService(LocationManager::class.java)?.let { LocationManagerCompat.isLocationEnabled(it) } ?: false

    private fun setLocationEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        ShellUtils.runCommand(
            context,
            "cmd location set-location-enabled $enabled",
            featureName = context.getString(if (enabled) R.string.diy_action_location_on else R.string.diy_action_location_off),
        )
    }

    internal fun isAutoBrightnessEnabled(context: Context): Boolean =
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC

    private fun setAutoBrightnessEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        val value = if (enabled) 1 else 0
        try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                value,
            )
        } catch (e: Exception) {
            ShellUtils.runCommand(
                context,
                "settings put system screen_brightness_mode $value",
                featureName = context.getString(if (enabled) R.string.diy_action_auto_brightness_on else R.string.diy_action_auto_brightness_off),
            )
        }
    }

    private fun isDarkTheme(context: Context): Boolean =
        context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    private fun setDarkTheme(
        context: Context,
        enabled: Boolean,
    ) {
        ShellUtils.runCommand(
            context,
            "cmd uimode night ${if (enabled) "yes" else "no"}",
            featureName = context.getString(if (enabled) R.string.diy_action_dark_theme_on else R.string.diy_action_dark_theme_off),
        )
    }

    internal fun isShowTaps(context: Context): Boolean =
        Settings.System.getInt(context.contentResolver, "show_touches", 0) == 1

    private fun setShowTaps(
        context: Context,
        enabled: Boolean,
    ) {
        ShellUtils.runCommand(
            context,
            "settings put system show_touches ${if (enabled) 1 else 0}",
            featureName = context.getString(if (enabled) R.string.diy_action_show_taps_on else R.string.diy_action_show_taps_off),
        )
    }

    private fun openNowPlayingApp(context: Context) {
        try {
            val manager =
                context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val componentName = ComponentName(context, NotificationListener::class.java)
            val sessions = manager.getActiveSessions(componentName)
            val activeSession =
                sessions
                    .sortedWith(
                        compareByDescending<MediaController> {
                            val state = it.playbackState?.state
                            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
                        }.thenByDescending {
                            val state = it.playbackState?.state
                            state == PlaybackState.STATE_PAUSED
                        },
                    ).firstOrNull()

            val packageName = activeSession?.packageName
            if (!packageName.isNullOrEmpty()) {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                }
            }
        } catch (_: Exception) {
        }
    }

    // Same scanner System UI uses for its lock screen and Quick Settings QR shortcuts
    private fun openQrScanner(context: Context) {
        val configId =
            Resources
                .getSystem()
                .getIdentifier("config_defaultQrCodeComponent", "string", "android")
        val component =
            if (configId != 0) {
                Resources
                    .getSystem()
                    .getString(configId)
                    .takeIf { it.isNotBlank() }
                    ?.let { ComponentName.unflattenFromString(it) }
            } else {
                null
            }
        // Google's platform scanner closes itself for ordinary app callers, so start it as the shell user
        if (component != null && ShellUtils.isAvailable(context) && ShellUtils.hasPermission(context)) {
            ShellUtils.runCommand(
                context,
                "am start -n ${component.flattenToShortString()}",
                featureName = context.getString(Action.OpenQrScanner.title),
            )
            return
        }
        val intent =
            if (component != null) {
                Intent().setComponent(component)
            } else {
                Intent("com.google.android.gms.mlkit_barcode_ui.SCAN_QR_CODE")
            }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
