/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities
 * File: ClockLauncher.kt
 * Description: Opens the preferred compatible clock app or Android resolver.
 */

package com.sameerasw.essentials.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import com.sameerasw.essentials.data.repository.SettingsRepository

object ClockLauncher {
    internal data class ClockApp(val packageName: String, val label: String)

    private fun systemIntent() = Intent(AlarmClock.ACTION_SHOW_ALARMS)

    private fun handlers(context: Context, packageName: String? = null) =
        runCatching {
            context.packageManager.queryIntentActivities(
                systemIntent().setPackage(packageName),
                PackageManager.MATCH_DEFAULT_ONLY,
            ).filter { result ->
                val info = result.activityInfo
                val requiredPermission = info?.permission
                info != null && info.exported && info.enabled && info.applicationInfo?.enabled == true &&
                    info.packageName != context.packageName &&
                    (requiredPermission.isNullOrEmpty() || context.checkSelfPermission(requiredPermission) == PackageManager.PERMISSION_GRANTED)
            }
        }.getOrDefault(emptyList())

    internal fun availableApps(context: Context): List<ClockApp> {
        val pm = context.packageManager
        return handlers(context).mapNotNull { result ->
            val info = result.activityInfo
            val pkg = info.packageName
            if (!ClockAppPreference.isValid(pkg)) return@mapNotNull null
            val label = runCatching { pm.getApplicationLabel(info.applicationInfo).toString() }
                .getOrDefault(pkg).ifBlank { pkg }
            ClockApp(pkg, label)
        }.distinctBy { it.packageName }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { app: ClockApp -> app.label }
            .thenBy { it.packageName })
    }

    internal fun isAvailable(context: Context, packageName: String): Boolean =
        packageName == ClockAppPreference.SYSTEM ||
            (ClockAppPreference.isValid(packageName) && handlers(context, packageName).any { it.activityInfo.packageName == packageName })

    /** Also used by the clock Live Update. An unavailable saved choice uses Android's resolver. */
    internal fun intent(context: Context): Intent {
        val preferred = SettingsRepository(context).getIslandClockApp()
        return systemIntent().apply {
            if (preferred != ClockAppPreference.SYSTEM && isAvailable(context, preferred)) setPackage(preferred)
        }
    }

    fun open(context: Context) {
        val selected = intent(context)
        if (!launch(context, selected) && selected.`package` != null) {
            // The chosen app may have been removed or disabled between resolution and launch.
            launch(context, systemIntent())
        }
    }

    /** Opens the verified source of a recovered system alarm without inventing its PendingIntent. */
    internal fun openAlarmSource(context: Context, packageName: String): Boolean =
        isAvailable(context, packageName) && packageName != ClockAppPreference.SYSTEM &&
            launch(context, systemIntent().setPackage(packageName))

    private fun launch(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
