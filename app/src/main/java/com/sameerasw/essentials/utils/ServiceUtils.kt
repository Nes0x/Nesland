/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities - General
 * File: ServiceUtils.kt
 * Description: Starts the background services required by enabled features.
 */

package com.sameerasw.essentials.utils

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.services.AppDetectionService
import com.sameerasw.essentials.services.AppUpdateWorker
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object ServiceUtils {
    /**
     * Executes the start required services operation.
     *
     * @param context [Context] Target context.
     */
    fun startRequiredServices(context: Context) {
        val settingsRepository = SettingsRepository(context)

        CoroutineScope(Dispatchers.IO).launch {
            startAppDetectionServiceIfNeeded(context, settingsRepository)
            schedulePeriodicAppUpdateCheck(context, settingsRepository)
        }
        applyPostRebootSettings(context, settingsRepository)
    }

    fun applyPostRebootSettings(
        context: Context,
        settingsRepository: SettingsRepository,
    ) {
        CoroutineScope(Dispatchers.IO).launch { StatusBarManager.update(context) }
        if (!ShizukuUtils.isShizukuAvailable() || !ShizukuUtils.hasPermission()) {
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            if (settingsRepository.isSimNamesApplyOnBootEnabled()) {
                SimCarrierUtil.applySavedCarrierNames(context)
            }

            if (settingsRepository.isPowerSavingApplyOnBootEnabled()) {
                val triggerLevel =
                    android.provider.Settings.Global.getInt(
                        context.contentResolver,
                        "low_power_trigger_level",
                        0,
                    )
                if (triggerLevel > 0) {
                    ShellUtils.runCommandWithOutput(
                        context,
                        "settings put global low_power_trigger_level $triggerLevel",
                    )
                }

                val constants =
                    android.provider.Settings.Global.getString(
                        context.contentResolver,
                        "battery_saver_constants",
                    )
                if (!constants.isNullOrBlank()) {
                    ShellUtils.runCommandWithOutput(
                        context,
                        "settings put global battery_saver_constants \"$constants\"",
                    )
                }
            }
        }
    }

    fun refreshAppDetection(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            startDetectionService(context, SettingsRepository(context))
        }
    }

    private fun startDetectionService(
        context: Context,
        settingsRepository: SettingsRepository,
    ) {
        val shouldRun =
            settingsRepository.getBoolean(SettingsRepository.KEY_USE_USAGE_ACCESS) &&
                settingsRepository.getBoolean(SettingsRepository.KEY_CONSCIOUS_GATE_ENABLED)

        val intent = Intent(context, AppDetectionService::class.java)
        if (shouldRun) {
            try {
                context.startForegroundService(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else if (AppDetectionService.isRunning) {
            context.stopService(intent)
        }
    }

    @Synchronized
    private fun startAppDetectionServiceIfNeeded(
        context: Context,
        settingsRepository: SettingsRepository,
    ) = startDetectionService(context, settingsRepository)

    fun schedulePeriodicAppUpdateCheck(
        context: Context,
        settingsRepository: SettingsRepository,
    ) {
        val isAutoUpdateEnabled =
            settingsRepository.getBoolean(
                SettingsRepository.KEY_AUTO_UPDATE_ENABLED,
                true,
            )
        if (isAutoUpdateEnabled) {
            val constraints =
                Constraints
                    .Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()

            val workRequest =
                PeriodicWorkRequestBuilder<AppUpdateWorker>(
                    12,
                    TimeUnit.HOURS,
                ).setConstraints(constraints).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "app_update_check_work",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest,
            )
        }
    }
}
