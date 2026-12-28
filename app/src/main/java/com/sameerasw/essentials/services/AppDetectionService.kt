/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Background Services & Receivers
 * File: AppDetectionService.kt
 * Description: Background service component for AppDetectionService.kt.
 */

package com.sameerasw.essentials.services

import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import androidx.core.content.ContextCompat
import androidx.core.app.ServiceCompat
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import pl.nes0x.nesland.R
import com.sameerasw.essentials.services.handlers.AppFlowHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppDetectionService : Service() {
    private lateinit var appFlowHandler: AppFlowHandler
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var pollJob: Job? = null
    private var lastPackageName: String? = null
    private var started = false
    private val compatibilityListener: (Boolean) -> Unit = { paused ->
        if (paused) {
            pollJob?.cancel()
            pollJob = null
            lastPackageName = null
            appFlowHandler.pauseCompatibility()
        } else if (started && pollJob == null) startPolling()
    }

    companion object {
        private const val CHANNEL_ID = "app_detection_service_channel"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL = 500L
        var isRunning = false
    }

    private val authReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                if (CompatibilityRuntime.isPaused(this@AppDetectionService)) return
                when (intent?.action) {
                    "APP_AUTHENTICATED" -> {
                        val packageName = intent.getStringExtra("package_name")
                        if (packageName != null) {
                            appFlowHandler.onAuthenticated(packageName)
                        }
                    }

                    "APP_AUTHENTICATION_FAILED" -> {
                        goHome()
                    }

                    "CONSCIOUS_GATE_CONFIRMED" -> {
                        val packageName = intent.getStringExtra("package_name")
                        if (packageName != null) {
                            appFlowHandler.onConsciousGateConfirmed(packageName)
                        }
                    }

                    "CONSCIOUS_GATE_CLOSED" -> {
                        val packageName = intent.getStringExtra("package_name")
                        if (packageName != null) {
                            appFlowHandler.onConsciousGateClosed(packageName)
                        }
                        goHome()
                    }

                    Intent.ACTION_SCREEN_OFF -> {
                        appFlowHandler.clearAuthenticated()
                        appFlowHandler.clearConsciousGate()
                    }
                }
            }
        }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        appFlowHandler = AppFlowHandler(this)
        CompatibilityRuntime.isPaused(this)
        CompatibilityRuntime.addListener(compatibilityListener)
        createNotificationChannel()

        val filter =
            IntentFilter().apply {
                addAction("APP_AUTHENTICATED")
                addAction("APP_AUTHENTICATION_FAILED")
                addAction("CONSCIOUS_GATE_CONFIRMED")
                addAction("CONSCIOUS_GATE_CLOSED")
                addAction(Intent.ACTION_SCREEN_OFF)
            }
        ContextCompat.registerReceiver(this, authReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                createNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
            )
        } catch (e: Exception) {
            Log.e("AppDetectionService", "Failed to start foreground", e)
            stopSelf()
            return START_NOT_STICKY
        }

        started = true
        if (pollJob == null && !CompatibilityRuntime.isPaused(this)) startPolling()

        return START_STICKY
    }

    private fun startPolling() {
        pollJob =
            scope.launch {
                while (isActive) {
                    delay(POLL_INTERVAL)
                    if (CompatibilityRuntime.isPaused(this@AppDetectionService)) continue
                    val epoch = CompatibilityRuntime.epoch
                    val currentPackage = withContext(Dispatchers.IO) { getForegroundPackage() }
                    if (CompatibilityRuntime.isPaused(this@AppDetectionService) || epoch != CompatibilityRuntime.epoch) continue
                    if (currentPackage != null && currentPackage != lastPackageName) {
                        lastPackageName = currentPackage
                        appFlowHandler.onPackageChanged(currentPackage, isFromUsageStats = true)
                    }
                }
            }
    }

    private fun getForegroundPackage(): String? {
        val usageStatsManager = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        val time = System.currentTimeMillis()
        val stats =
            usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                time - 1000 * 10,
                time,
            )

        if (stats == null || stats.isEmpty()) return null

        var recentStats: UsageStats? = null
        for (usageStats in stats) {
            if (recentStats == null || usageStats.lastTimeUsed > recentStats.lastTimeUsed) {
                recentStats = usageStats
            }
        }

        return recentStats?.packageName
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN)
        homeIntent.addCategory(Intent.CATEGORY_HOME)
        homeIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(homeIntent)
    }

    override fun onDestroy() {
        isRunning = false
        started = false
        CompatibilityRuntime.removeListener(compatibilityListener)
        appFlowHandler.pauseCompatibility()
        scope.cancel()
        try {
            unregisterReceiver(authReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.app_detection_service_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.app_detection_service_running_desc)
                }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification =
        NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_detection_service_running_title))
            .setContentText(getString(R.string.app_detection_service_running_desc))
            .setSmallIcon(R.drawable.rounded_shield_lock_24)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
}
