/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Background Services & Receivers
 * File: AppFlowHandler.kt
 * Description: Background service component for AppFlowHandler.kt.
 */

package com.sameerasw.essentials.services.handlers

import android.accessibilityservice.AccessibilityService
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import com.google.gson.Gson
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.HapticFeedbackType
import com.sameerasw.essentials.domain.model.AppSelection
import com.sameerasw.essentials.services.tiles.ScreenOffAccessibilityService
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.OwnAppForeground
import com.sameerasw.essentials.utils.LauncherUtils
import com.sameerasw.essentials.utils.StatusBarManager
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppFlowHandler(
    private val context: Context,
    private val service: AccessibilityService? = null,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(Dispatchers.Main)

    private var appLockSessionActive = false
    private var appLockLeftAt = 0L
    private val lastLeaveTimes = mutableMapOf<String, Long>()
    private val activeCountdowns = mutableMapOf<String, Job>()
    private val settingsRepository by lazy { SettingsRepository(context) }

    // App Lock State
    private var lockingPackage: String? = null
    private var lastLockRequestTime: Long = 0
    var currentPackage: String? = null
        private set
    private var currentUsageStatsPackage: String? = null

    // Conscious Gate State
    data class ConsciousGateSession(
        val packageName: String,
        val startTimeMillis: Long,
        val durationMillis: Long,
    )

    var currentConsciousGateSession: ConsciousGateSession? = null
        private set

    private var gatingPackage: String? = null
    private var lastGateRequestTime: Long = 0
    private var gateShownFor: String? = null
    private var gateShownAt: Long = 0
    private val confirmedGatePackages = mutableSetOf<String>()
    private val pendingReappearRunnables = mutableMapOf<String, Runnable>()
    private val pendingGateLeaveRunnables = mutableMapOf<String, Runnable>()


    // Night Light State
    private var wasNightLightOnBeforeAutoToggle = false
    private var isNightLightAutoToggledOff = false
    private var pendingNLRunnable: Runnable? = null
    private val nlDebounceDelay = 500L

    private val ignoredSystemPackages =
        listOf(
            "android",
            "com.android.systemui",
            "com.google.android.inputmethod.latin",
        )

    private fun isIgnoredPackage(packageName: String): Boolean {
        if (packageName == "com.android.systemui" || packageName == "android") return true
        if (packageName == context.packageName && !OwnAppForeground.isVisible) return true
        if (packageName.startsWith("com.android.inputmethod") ||
            packageName.startsWith("com.google.android.inputmethod") ||
            packageName.contains("inputmethod", ignoreCase = true) ||
            packageName == "com.touchtype.swiftkey" ||
            packageName == "com.samsung.android.honeyboard"
        ) return true
        return false
    }

    fun onPackageChanged(
        packageName: String,
        isFromUsageStats: Boolean = false,
    ) {
        if (CompatibilityRuntime.isPaused(context) || CompatibilityRuntime.isProtectedPackage(context, packageName) || isIgnoredPackage(packageName)) {
            return
        }

        val prefs = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)
        val useUsageAccess = prefs.getBoolean("use_usage_access", false)

        val oldPackage = currentPackage
        currentPackage = packageName

        if (oldPackage != null && oldPackage != packageName) {
            if (oldPackage != context.packageName) {
                lastLeaveTimes[oldPackage] = System.currentTimeMillis()
            }
            if (confirmedGatePackages.contains(oldPackage)) {
                pendingGateLeaveRunnables.remove(oldPackage)?.let { handler.removeCallbacks(it) }
                val leaveRunnable = Runnable {
                    pendingGateLeaveRunnables.remove(oldPackage)
                    confirmedGatePackages.remove(oldPackage)
                    lastLeaveTimes.remove(oldPackage)
                    if (currentConsciousGateSession?.packageName == oldPackage) {
                        currentConsciousGateSession = null
                    }
                    ScreenOffAccessibilityService.instance?.let { s ->
                        s.islandOverlayHandler.updateConsciousGateState()
                    }
                }
                pendingGateLeaveRunnables[oldPackage] = leaveRunnable
                handler.postDelayed(leaveRunnable, 5_000L)
            }
            ScreenOffAccessibilityService.instance?.let { s ->
                s.islandOverlayHandler.updateConsciousGateState()
            }
        }

        if (pendingGateLeaveRunnables.containsKey(packageName)) {
            pendingGateLeaveRunnables.remove(packageName)?.let { handler.removeCallbacks(it) }
        }

        if (isFromUsageStats == useUsageAccess) {
            if (packageName != context.packageName && packageName != lockingPackage) {
                lockingPackage = null
            }
            if (packageName != context.packageName && packageName != gatingPackage) {
                gatingPackage = null
            }
            checkAppLock(packageName)
            checkConsciousGate(packageName)
            checkHighlightNightLight(packageName)
            checkGestureBarAutomation(packageName)
            checkClockOnLauncher(packageName)
        }
    }

    fun onAuthenticated(packageName: String) {
        if (CompatibilityRuntime.isPaused(context) || CompatibilityRuntime.isProtectedPackage(context, packageName)) return
        appLockSessionActive = true
        appLockLeftAt = 0L
        if (packageName == lockingPackage) {
            lockingPackage = null
        }
        lastLeaveTimes.remove(packageName)
    }

    fun clearAuthenticated() {
        appLockSessionActive = false
        appLockLeftAt = 0L
    }

    fun pauseCompatibility() {
        clearConsciousGate()
        clearAuthenticated()
        pendingNLRunnable?.let(handler::removeCallbacks)
        pendingNLRunnable = null
        activeCountdowns.values.forEach { it.cancel() }
        activeCountdowns.clear()
        currentPackage = null
        currentUsageStatsPackage = null
    }

    fun clearConsciousGate() {
        confirmedGatePackages.clear()
        pendingGateLeaveRunnables.values.forEach { handler.removeCallbacks(it) }
        pendingGateLeaveRunnables.clear()
        pendingReappearRunnables.values.forEach { handler.removeCallbacks(it) }
        pendingReappearRunnables.clear()
        currentConsciousGateSession = null
        gatingPackage = null
        gateShownFor = null
    }

    fun getActiveConsciousGateSession(): ConsciousGateSession? {
        val session = currentConsciousGateSession ?: return null
        val pkg = currentPackage ?: return null
        if (pkg != session.packageName) return null
        if (!confirmedGatePackages.contains(session.packageName)) return null
        val now = System.currentTimeMillis()
        if (now - session.startTimeMillis > session.durationMillis) return null
        return session
    }

    private fun checkAppLock(packageName: String) {
        if (CompatibilityRuntime.isPaused(context) || CompatibilityRuntime.isProtectedPackage(context, packageName)) return
        val prefs = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("app_lock_enabled", false)
        if (!isEnabled) return

        if (packageName == context.packageName) {
            return
        }

        val json = prefs.getString("app_lock_selected_apps", null)
        val selectedApps: List<AppSelection> =
            if (json != null) {
                try {
                    Gson().fromJson(json, Array<AppSelection>::class.java).toList()
                } catch (_: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }

        val isLocked = selectedApps.find { it.packageName == packageName }?.isEnabled ?: false

        if (!isLocked) {
            if (appLockSessionActive && appLockLeftAt == 0L) appLockLeftAt = System.currentTimeMillis()
        } else if (appLockSessionActive) {
            val delayMinutes =
                when (prefs.getInt("app_lock_auto_lock_delay_index", 0)) {
                    1 -> 1
                    2 -> 5
                    3 -> 10
                    4 -> 20
                    5 -> 30
                    else -> 0
                }
            if (appLockLeftAt > 0L) {
                if (System.currentTimeMillis() - appLockLeftAt > delayMinutes * 60 * 1000L) {
                    appLockSessionActive = false
                }
                appLockLeftAt = 0L
            }
        }

        if (isLocked && !appLockSessionActive) {
            // Skip if we already requested a lock for this package very recently
            val now = System.currentTimeMillis()
            if (packageName == lockingPackage && now - lastLockRequestTime < 1500) {
                return
            }

            lockingPackage = packageName
            lastLockRequestTime = now

            Log.d(
                "AppLock",
                "App $packageName is locked and not authenticated. Showing lock screen.",
            )
            val intent =
                Intent().apply {
                    component = ComponentName(context, "com.sameerasw.essentials.AppLockActivity")
                    putExtra("package_to_lock", packageName)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
                }
            context.startActivity(intent)
        }
    }

    private fun checkConsciousGate(packageName: String) {
        if (CompatibilityRuntime.isPaused(context) || CompatibilityRuntime.isProtectedPackage(context, packageName)) return
        val prefs = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("conscious_gate_enabled", false)
        if (!isEnabled || isIgnoredPackage(packageName)) return

        val json = prefs.getString("conscious_gate_selected_apps", null)
        val selectedApps: List<AppSelection> =
            if (json != null) {
                try {
                    Gson().fromJson(json, Array<AppSelection>::class.java).toList()
                } catch (_: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }

        val isGated = selectedApps.find { it.packageName == packageName }?.isEnabled ?: false
        if (!isGated) return

        val session = currentConsciousGateSession
        val now = System.currentTimeMillis()
        val isSessionActive = session != null && session.packageName == packageName &&
            (now - session.startTimeMillis < session.durationMillis) &&
            confirmedGatePackages.contains(packageName)

        val lastLeave = lastLeaveTimes[packageName] ?: 0L
        val leftDuration = if (lastLeave > 0) now - lastLeave else 0L

        if (isSessionActive && leftDuration < 5_000L) {
            lastLeaveTimes.remove(packageName)
            ScreenOffAccessibilityService.instance?.let { s ->
                s.islandOverlayHandler.updateConsciousGateState()
            }
            return
        }

        confirmedGatePackages.remove(packageName)
        lastLeaveTimes.remove(packageName)
        if (currentConsciousGateSession?.packageName == packageName) {
            currentConsciousGateSession = null
        }
        ScreenOffAccessibilityService.instance?.let { s ->
            s.islandOverlayHandler.updateConsciousGateState()
        }

        if (packageName == gatingPackage && now - lastGateRequestTime < 2500) {
            return
        }

        val delaySeconds = prefs.getInt("conscious_gate_delay_seconds", 5)
        if (packageName == gateShownFor && now - gateShownAt < delaySeconds * 1000L + GATE_SHOWING_GRACE_MS) {
            return
        }

        gatingPackage = packageName
        lastGateRequestTime = now
        gateShownFor = packageName
        gateShownAt = now

        val title = prefs.getString("conscious_gate_title", null)
        val message = prefs.getString("conscious_gate_message", null)

        Log.d("ConsciousGate", "App $packageName is gated and not confirmed. Showing pause screen.")
        val intent =
            Intent().apply {
                component = ComponentName(context, "com.sameerasw.essentials.ui.activities.ConsciousGateActivity")
                putExtra("package_to_gate", packageName)
                putExtra("delay_seconds", delaySeconds)
                title?.let { putExtra("title", it) }
                message?.let { putExtra("message", it) }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
            }
        context.startActivity(intent)
    }

    fun onConsciousGateClosed(packageName: String) {
        if (CompatibilityRuntime.isPaused(context) || CompatibilityRuntime.isProtectedPackage(context, packageName)) return
        if (gateShownFor == packageName) gateShownFor = null
        lastGateRequestTime = System.currentTimeMillis()
        gatingPackage = packageName
        lastLeaveTimes[packageName] = System.currentTimeMillis()
        pendingGateLeaveRunnables.remove(packageName)?.let { handler.removeCallbacks(it) }
        if (currentConsciousGateSession?.packageName == packageName) {
            currentConsciousGateSession = null
        }
    }

    fun onConsciousGateConfirmed(packageName: String) {
        if (CompatibilityRuntime.isPaused(context) || CompatibilityRuntime.isProtectedPackage(context, packageName)) return
        if (gateShownFor == packageName) gateShownFor = null
        currentPackage = packageName
        confirmedGatePackages.add(packageName)
        if (packageName == gatingPackage) {
            gatingPackage = null
        }
        lastLeaveTimes.remove(packageName)
        pendingGateLeaveRunnables.remove(packageName)?.let { handler.removeCallbacks(it) }

        val prefs = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)
        val reappearMinutes = prefs.getInt("conscious_gate_reappear_minutes", 0)
        val durationMillis = if (reappearMinutes > 0) reappearMinutes * 60 * 1000L else 5 * 60 * 1000L
        currentConsciousGateSession =
            ConsciousGateSession(
                packageName = packageName,
                startTimeMillis = System.currentTimeMillis(),
                durationMillis = durationMillis,
            )

        ScreenOffAccessibilityService.instance?.let { s ->
            s.islandOverlayHandler.updateConsciousGateState()
        }

        if (reappearMinutes > 0) {
            val runnable =
                Runnable {
                    pendingReappearRunnables.remove(packageName)
                    if (currentPackage == packageName) {
                        confirmedGatePackages.remove(packageName)
                        if (currentConsciousGateSession?.packageName == packageName) {
                            currentConsciousGateSession = null
                        }
                        checkConsciousGate(packageName)
                    } else {
                        confirmedGatePackages.remove(packageName)
                        if (currentConsciousGateSession?.packageName == packageName) {
                            currentConsciousGateSession = null
                        }
                    }
                }
            pendingReappearRunnables[packageName] = runnable
            handler.postDelayed(runnable, reappearMinutes * 60 * 1000L)
        }
    }

    private fun checkHighlightNightLight(packageName: String) {
        val prefs = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("dynamic_night_light_enabled", false)
        if (!isEnabled) return

        pendingNLRunnable?.let { handler.removeCallbacks(it) }

        if (ignoredSystemPackages.contains(packageName)) {
            Log.d("NightLight", "Ignoring system package $packageName")
            return
        }

        val runnable =
            Runnable {
                processNightLightChange(packageName)
            }
        pendingNLRunnable = runnable
        handler.postDelayed(runnable, nlDebounceDelay)
    }

    private fun processNightLightChange(packageName: String) {
        if (CompatibilityRuntime.isPaused(context) || CompatibilityRuntime.isProtectedPackage(context, packageName)) return
        val prefs = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)

        val json = prefs.getString("dynamic_night_light_selected_apps", null)
        val selectedApps: List<AppSelection> =
            if (json != null) {
                try {
                    Gson().fromJson(json, Array<AppSelection>::class.java).toList()
                } catch (_: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }

        val isAppSelected = selectedApps.find { it.packageName == packageName }?.isEnabled ?: false
        val isNLCurrentlyOn = isNightLightEnabled()

        if (isAppSelected) {
            if (isNLCurrentlyOn) {
                Log.d("NightLight", "Turning off night light for $packageName")
                wasNightLightOnBeforeAutoToggle = true
                isNightLightAutoToggledOff = true
                setNightLightEnabled(false)
            }
        } else {
            if (isNightLightAutoToggledOff && wasNightLightOnBeforeAutoToggle) {
                Log.d("NightLight", "Restoring night light (was turned off for previous app)")
                setNightLightEnabled(true)
                isNightLightAutoToggledOff = false
                wasNightLightOnBeforeAutoToggle = false
            } else if (isNightLightAutoToggledOff) {
                isNightLightAutoToggledOff = false
            }
        }
    }

    private fun isNightLightEnabled(): Boolean =
        try {
            Settings.Secure.getInt(context.contentResolver, "night_display_activated", 0) == 1
        } catch (_: Exception) {
            false
        }

    private fun setNightLightEnabled(enabled: Boolean) {
        try {
            Settings.Secure.putInt(
                context.contentResolver,
                "night_display_activated",
                if (enabled) 1 else 0,
            )
        } catch (e: Exception) {
            Log.w(
                "NightLight",
                "Failed to set night light: ${e.message}. Ensure WRITE_SECURE_SETTINGS is granted.",
            )
        }
    }


    fun isCameraApp(packageName: String? = currentPackage): Boolean {
        if (packageName == null) return false

        // Known camera packages
        val cameraPackages =
            listOf(
                "com.google.android.GoogleCamera",
                "com.android.camera",
                "com.sec.android.app.camera",
                "com.huawei.camera",
                "com.oneplus.camera",
                "com.oppo.camera",
                "com.miui.camera",
                "com.sonyericsson.android.camera",
                "com.sonymobile.android.camera",
            )
        if (cameraPackages.any { packageName.startsWith(it) }) return true

        if (packageName.lowercase().contains("camera")) return true

        return false
    }

    private fun checkGestureBarAutomation(packageName: String) {
        val prefs = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("hide_gesture_bar_on_launcher_enabled", false)
        if (!isEnabled) return

        if (isLauncher(packageName)) {
            StatusBarManager.requestRestore(context, "GestureBarAutomation")
        } else {
            StatusBarManager.requestDisable(
                context,
                "GestureBarAutomation",
                setOf(StatusBarManager.FLAG_HOME),
            )
        }
    }

    private fun checkClockOnLauncher(packageName: String) {
        if (!settingsRepository.getBoolean(SettingsRepository.KEY_HIDE_CLOCK_ON_LAUNCHER)) return
        if (packageName == LauncherUtils.currentLauncher(context)) {
            StatusBarManager.requestDisable(context, StatusBarManager.REQUESTER_CLOCK_ON_LAUNCHER, setOf(StatusBarManager.FLAG_CLOCK))
        } else {
            StatusBarManager.requestRestore(context, StatusBarManager.REQUESTER_CLOCK_ON_LAUNCHER)
        }
    }


    private fun isLauncher(packageName: String): Boolean {
        if (packageName == context.packageName) return false
        if (packageName == "com.android.systemui") return true

        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo =
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val defaultLauncher = resolveInfo?.activityInfo?.packageName

        if (packageName == defaultLauncher) return true

        // Secondary check for other launchers if not default
        val launchers =
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return launchers.any { it.activityInfo.packageName == packageName }
    }



    companion object {
        private const val GATE_SHOWING_GRACE_MS = 30_000L
    }
}
