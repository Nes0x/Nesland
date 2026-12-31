/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Background Services & Receivers
 * File: ScreenOffAccessibilityService.kt
 * Description: Accessibility service hosting Island, Button remap, Conscious Gate and status bar icon behavior.
 */

package com.sameerasw.essentials.services.tiles

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.os.Vibrator
import android.view.Choreographer
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.os.Build
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import pl.nes0x.nesland.compatibility.CompatibilitySettings
import androidx.core.content.ContextCompat
import androidx.core.os.trace
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.HapticFeedbackType
import com.sameerasw.essentials.island.model.NotificationGestures
import com.sameerasw.essentials.island.service.IslandCoordinator
import com.sameerasw.essentials.services.InputEventListenerService
import com.sameerasw.essentials.services.LiveUpdateSnoozer
import com.sameerasw.essentials.services.handlers.AppFlowHandler
import com.sameerasw.essentials.services.handlers.ButtonRemapHandler
import com.sameerasw.essentials.services.handlers.FlashlightHandler
import com.sameerasw.essentials.services.handlers.StatusBarIconHandler
import com.sameerasw.essentials.services.handlers.StatusBarSectionsDebugHandler
import com.sameerasw.essentials.services.handlers.VolumeStepsHandler
import com.sameerasw.essentials.services.receivers.FlashlightActionReceiver
import com.sameerasw.essentials.utils.BubbleWindowDetector
import com.sameerasw.essentials.utils.CameraSession
import com.sameerasw.essentials.utils.PowerButtonGestures
import com.sameerasw.essentials.utils.StatusBarLayoutUtil
import com.sameerasw.essentials.utils.StatusBarInsetsUtils
import com.sameerasw.essentials.utils.StatusBarManager
import com.sameerasw.essentials.utils.StatusBarWakeTicket
import com.sameerasw.essentials.viewmodels.StatusBarIconViewModel
import com.sameerasw.essentials.utils.VolumePanelDetector
import com.sameerasw.essentials.utils.performHapticFeedback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import pl.nes0x.nesland.compatibility.WindowScanQueue
import rikka.shizuku.Shizuku

class ScreenOffAccessibilityService :
    AccessibilityService(),
    SensorEventListener {
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val sensorManager by lazy { getSystemService(SENSOR_SERVICE) as SensorManager }
    private var proximitySensor: Sensor? = null

    lateinit var flashlightHandler: FlashlightHandler
    private lateinit var buttonRemapHandler: ButtonRemapHandler
    private lateinit var volumeStepsHandler: VolumeStepsHandler
    private lateinit var appFlowHandler: AppFlowHandler
    private var statusBarIconHandler: StatusBarIconHandler? = null
    lateinit var islandOverlayHandler: IslandCoordinator
    private lateinit var statusBarSectionsDebugHandler: StatusBarSectionsDebugHandler

    private val keyguardManager by lazy { getSystemService(KEYGUARD_SERVICE) as KeyguardManager }

    @Volatile private var isScreenOn = true
    @Volatile private var useFastStatusBarEvents = false
    private var standardAccessibilityDelay: Long? = null
    private var eventPolicy: Pair<Long, Boolean>? = null
    @Volatile private var isA11yConnected = false
    @Volatile internal var bindingIdentity: Any? = null
        private set
    fun isOwnAccessibilityConnected(): Boolean = isA11yConnected
    private val scans = WindowScanQueue()
    private var appliedPause: Boolean? = null
    private var isProximityRegistered = false
    private var isCameraCallbackRegistered = false

    private val remapReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                if (!::buttonRemapHandler.isInitialized || CompatibilityRuntime.isPaused(this@ScreenOffAccessibilityService)) return
                when (intent?.action) {
                    InputEventListenerService.ACTION_VOLUME_LONG_PRESSED -> buttonRemapHandler.handleExternalVolumeLongPress(intent)
                    InputEventListenerService.ACTION_POWER_GESTURE -> buttonRemapHandler.handlePowerGesture(intent)
                }
            }
        }

    @Volatile private var cameraSessions: List<CameraSession> = emptyList()
    private val cameraIdToLens = mutableMapOf<String, Int>()

    private val cameraAvailabilityCallback =
        object : CameraManager.AvailabilityCallback() {
            override fun onCameraUnavailable(cameraId: String) {
                val facing =
                    try {
                        getSystemService(CameraManager::class.java)
                            ?.getCameraCharacteristics(cameraId)
                            ?.get(CameraCharacteristics.LENS_FACING)
                    } catch (_: Exception) {
                        null
                    }
                if (facing != null) {
                    cameraIdToLens[cameraId] = facing
                    val session = CameraSession(lens = facing, openedAt = SystemClock.elapsedRealtime())
                    cameraSessions = (cameraSessions + session).takeLast(3)
                }
            }

            override fun onCameraAvailable(cameraId: String) {
                val facing = cameraIdToLens[cameraId] ?: return
                val now = SystemClock.elapsedRealtime()
                val index = cameraSessions.indexOfLast { it.lens == facing && it.closedAt == null }
                if (index != -1) {
                    val updated = cameraSessions.toMutableList()
                    updated[index] = updated[index].copy(closedAt = now)
                    cameraSessions = updated.toList()
                }
            }
        }

    private fun updateCameraLensTracking() {
        val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
        val shouldTrack = prefs.getBoolean(SettingsRepository.KEY_BUTTON_REMAP_POWER_CAMERA_FLIP, false)
        val cameraManager = getSystemService(CameraManager::class.java) ?: return
        if (shouldTrack && !isCameraCallbackRegistered) {
            try {
                cameraManager.registerAvailabilityCallback(cameraAvailabilityCallback, uiHandler)
                isCameraCallbackRegistered = true
            } catch (_: Exception) {
            }
        } else if (!shouldTrack && isCameraCallbackRegistered) {
            try {
                cameraManager.unregisterAvailabilityCallback(cameraAvailabilityCallback)
            } catch (_: Exception) {
            }
            isCameraCallbackRegistered = false
            cameraSessions = emptyList()
            cameraIdToLens.clear()
        }
    }

    // Pocket flashlight turn-off remains part of Button remap flashlight options.
    private val pocketFlashlightHandler = Handler(Looper.getMainLooper())
    private val pocketFlashlightRunnable =
        Runnable {
            val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
            val pocketTurnOffEnabled = prefs.getBoolean("flashlight_pocket_turn_off_enabled", false)
            if (pocketTurnOffEnabled && flashlightHandler.isProximityBlocked && flashlightHandler.isTorchOn) {
                flashlightHandler.toggleFlashlight()
            }
        }

    private fun schedulePocketFlashlightTurnOff() {
        pocketFlashlightHandler.removeCallbacks(pocketFlashlightRunnable)
        pocketFlashlightHandler.postDelayed(pocketFlashlightRunnable, 1500L)
    }

    private fun cancelPocketFlashlightTurnOff() {
        pocketFlashlightHandler.removeCallbacks(pocketFlashlightRunnable)
    }

    fun updateFlashlightProximityRegistration(enabled: Boolean) {
        updateProximitySensorRegistration()
    }

    private fun updateProximitySensorRegistration() {
        val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
        val pocketTurnOffEnabled = prefs.getBoolean("flashlight_pocket_turn_off_enabled", false)
        val shouldRegister = pocketTurnOffEnabled && flashlightHandler.isTorchOn
        if (shouldRegister && !isProximityRegistered) {
            if (proximitySensor == null) proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            proximitySensor?.let {
                isProximityRegistered = sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        } else if (!shouldRegister && isProximityRegistered) {
            proximitySensor?.let { sensorManager.unregisterListener(this, it) }
            isProximityRegistered = false
            flashlightHandler.isProximityBlocked = false
            cancelPocketFlashlightTurnOff()
        }
    }

    private var screenReceiver: BroadcastReceiver? = null

    private val preferenceChangeListener =
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key in STATUS_BAR_EVENT_SETTINGS || key in KEY_FILTER_SETTINGS) updateNotificationEdgeEventDelay()
            when {
                key == SettingsRepository.KEY_DEBUG_UI_MARGIN_OVERLAY -> if (!CompatibilityRuntime.isPaused(this)) statusBarSectionsDebugHandler.start()
                key == SettingsRepository.KEY_ISLAND_HIDE_LIVE_UPDATES -> LiveUpdateSnoozer.onSettingChanged()
                key == SettingsRepository.KEY_STATUS_BAR_ICON_CONTROL_ENABLED || key == null -> refreshOptionalHandlers()
                key == "smart_wifi_enabled" || key == "smart_data_enabled" ||
                    key == "battery_percent_mode" || key == StatusBarIconViewModel.PREF_SELECTED_NETWORK_TYPES || key?.startsWith("icon_") == true ->
                    statusBarIconHandler?.updateAll()
                key == "button_remap_enabled" || key == "button_remap_use_shizuku" ||
                    key == SettingsRepository.KEY_BUTTON_REMAP_POWER_HOLD_CHOICE_OFF ||
                    key == SettingsRepository.KEY_BUTTON_REMAP_POWER_HOLD_CHOICE_ON ||
                    key == SettingsRepository.KEY_BUTTON_REMAP_POWER_CAMERA_FLIP -> {
                    updateCameraLensTracking()
                    updateInputEventListener()
                }
                key == "flashlight_pocket_turn_off_enabled" -> updateProximitySensorRegistration()
                key == SettingsRepository.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP ->
                    if (!CompatibilityRuntime.isPaused(this)) SettingsRepository(this).applyHeadsUpSuppression()
            }
        }

    override fun onCreate() {
        super.onCreate()
        instance = this

        flashlightHandler = FlashlightHandler(this, serviceScope)
        volumeStepsHandler = VolumeStepsHandler(this)
        buttonRemapHandler =
            ButtonRemapHandler(
                this,
                flashlightHandler,
                volumeStepsHandler,
                cameraSessions = { cameraSessions },
            )
        appFlowHandler = AppFlowHandler(this, this)
        islandOverlayHandler = IslandCoordinator(this)
        islandOverlayHandler.onVisibilityChanged = { LiveUpdateSnoozer.onIslandVisibility(this, it) }
        statusBarSectionsDebugHandler = StatusBarSectionsDebugHandler(this, windowHandler)
        CompatibilityRuntime.isPaused(this)

        flashlightHandler.register()
        refreshOptionalHandlers()
        setupReceivers()
    }

    fun getActiveConsciousGateSession(): AppFlowHandler.ConsciousGateSession? =
        if (::appFlowHandler.isInitialized) appFlowHandler.getActiveConsciousGateSession() else null

    private fun setupReceivers() {
        screenReceiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context?,
                    intent: Intent?,
                ) {
                    when (intent?.action) {
                        Intent.ACTION_SCREEN_ON -> {
                            isScreenOn = true
                            invalidateWindows()
                            updateNotificationEdgeEventDelay()
                            islandOverlayHandler.updateState()
                            updateInputEventListener()
                            updateProximitySensorRegistration()
                            scheduleStatusBarRefresh()
                        }

                        Intent.ACTION_SCREEN_OFF -> {
                            isScreenOn = false
                            cancelStatusBarRefresh()
                            invalidateWindows()
                            updateNotificationEdgeEventDelay()
                            volumeStepsHandler.stop()
                            islandOverlayHandler.setShadeExpanded(false)
                            islandOverlayHandler.onStatusBarWindowVisibility(false)
                            shadeExpandedNow = false
                            appFlowHandler.clearAuthenticated()
                            appFlowHandler.clearConsciousGate()
                            updateInputEventListener()
                        }

                        Intent.ACTION_USER_PRESENT -> {
                            lastUnlockAt = SystemClock.elapsedRealtime()
                            invalidateWindows()
                            uiHandler.removeCallbacks(shadeRecheckRunnable)
                            uiHandler.postDelayed(shadeRecheckRunnable, UNLOCK_SHADE_GRACE_MS + 100)
                            islandOverlayHandler.updateState()
                            scheduleStatusBarRefresh()
                        }

                        "CONSCIOUS_GATE_CONFIRMED" -> {
                            intent.getStringExtra("package_name")?.let { appFlowHandler.onConsciousGateConfirmed(it) }
                            islandOverlayHandler.updateConsciousGateState()
                        }

                        "CONSCIOUS_GATE_CLOSED" -> {
                            intent.getStringExtra("package_name")?.let { appFlowHandler.onConsciousGateClosed(it) }
                            islandOverlayHandler.updateConsciousGateState()
                        }

                        FlashlightActionReceiver.ACTION_TOGGLE,
                        FlashlightActionReceiver.ACTION_OFF,
                        FlashlightActionReceiver.ACTION_SET_INTENSITY,
                        FlashlightActionReceiver.ACTION_INCREASE,
                        FlashlightActionReceiver.ACTION_DECREASE,
                        -> flashlightHandler.handleIntent(intent)
                    }
                }
            }
        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction("CONSCIOUS_GATE_CONFIRMED")
                addAction("CONSCIOUS_GATE_CLOSED")
                addAction(FlashlightActionReceiver.ACTION_TOGGLE)
                addAction(FlashlightActionReceiver.ACTION_OFF)
                addAction(FlashlightActionReceiver.ACTION_SET_INTENSITY)
                addAction(FlashlightActionReceiver.ACTION_INCREASE)
                addAction(FlashlightActionReceiver.ACTION_DECREASE)
            }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_EXPORTED,
        )
        registerReceiver(
            remapReceiver,
            IntentFilter().apply {
                addAction(InputEventListenerService.ACTION_VOLUME_LONG_PRESSED)
                addAction(InputEventListenerService.ACTION_POWER_GESTURE)
            },
            RECEIVER_NOT_EXPORTED,
        )

        getSharedPreferences("essentials_prefs", MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(preferenceChangeListener)

        val powerManager = getSystemService(POWER_SERVICE) as? android.os.PowerManager
        isScreenOn = powerManager?.isInteractive ?: true

        updateInputEventListener()
        updateCameraLensTracking()
        updateProximitySensorRegistration()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (isA11yConnected) return
        bindingIdentity = Any()
        isA11yConnected = true
        connected.value = true
        appliedPause = null
        eventPolicy = null
        CompatibilitySettings.onOwnAccessibilityConnected(this)
        CompatibilityRuntime.connect(this, this, ::onCompatibilityChanged)
        invalidateWindows()
        Shizuku.addBinderReceivedListenerSticky(shizukuBinderListener)
    }

    private val shizukuBinderListener =
        Shizuku.OnBinderReceivedListener { if (isA11yConnected) restartInputEventListenerIfScreenOff() }

    private fun restartInputEventListenerIfScreenOff() {
        val interactive =
            try {
                (getSystemService(POWER_SERVICE) as android.os.PowerManager).isInteractive
            } catch (_: Exception) {
                true
            }
        if (!interactive) startInputEventListenerIfEnabled() else updateInputEventListener()
    }

    private fun updateNotificationEdgeEventDelay() {
        if (!isA11yConnected) return
        val normalDelay = standardAccessibilityDelay ?: (serviceInfo ?: return).notificationTimeout.also { standardAccessibilityDelay = it }
        val settings = SettingsRepository(this)
        val enabled = !CompatibilityRuntime.isPaused(this) && isScreenOn && settings.isIslandEnabled() && settings.isIslandShowNotificationsEnabled() &&
            NotificationGestures.load(settings).interceptsEdge(
                fullscreen = true,
                disableInFullscreen = settings.isIslandDisableInteractionsInFullscreenEnabled(),
            )
        val changed = enabled != useFastStatusBarEvents
        useFastStatusBarEvents = enabled
        val delay = if (enabled) minOf(normalDelay, FAST_STATUS_BAR_EVENT_DELAY_MS) else normalDelay
        val preferences = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
        val wantKeys = !CompatibilityRuntime.isPaused(this) && KEY_FILTER_SETTINGS.any { preferences.getBoolean(it, false) }
        val policy = delay to wantKeys
        if (policy != eventPolicy) {
            val info = serviceInfo ?: return
            val filter = AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            val flags = if (wantKeys) info.flags or filter else info.flags and filter.inv()
            if (info.notificationTimeout != delay || info.flags != flags) {
                info.flags = flags
                info.notificationTimeout = delay
                serviceInfo = info
            }
            eventPolicy = policy
        }
        if (changed) {
            if (enabled) requestWindowScan() else islandOverlayHandler.onStatusBarWindowVisibility(false)
        }
    }

    override fun onDestroy() {
        disconnectAccessibility()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
        }
        try {
            unregisterReceiver(remapReceiver)
        } catch (_: Exception) {
        }
        LiveUpdateSnoozer.release()
        volumeStepsHandler.stop()
        flashlightHandler.unregister()
        buttonRemapHandler.isVolumeDialogVisible = false
        islandOverlayHandler.onDestroy()
        statusBarSectionsDebugHandler.destroy()
        statusBarIconHandler?.unregister()
        statusBarIconHandler = null
        stopInputEventListener()
        cancelPocketFlashlightTurnOff()
        if (isProximityRegistered) {
            proximitySensor?.let { sensorManager.unregisterListener(this, it) }
            isProximityRegistered = false
        }
        if (isCameraCallbackRegistered) {
            try {
                getSystemService(CameraManager::class.java)?.unregisterAvailabilityCallback(cameraAvailabilityCallback)
            } catch (_: Exception) {
            }
            isCameraCallbackRegistered = false
            cameraSessions = emptyList()
            cameraIdToLens.clear()
        }
        windowHandler.removeCallbacksAndMessages(null)
        windowThread.quitSafely()
        serviceScope.cancel()
        getSharedPreferences("essentials_prefs", MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(preferenceChangeListener)
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !isA11yConnected || !isScreenOn) return
        val hint = event.packageName?.toString()?.takeIf(String::isNotBlank)
        val stateChanged = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        val windowsChanged = event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        if (stateChanged) CompatibilityRuntime.onAppChanged(this, hint)
        if (CompatibilityRuntime.isPaused) return

        // Continue ordinary Island window observation independently of compatibility.
        if (stateChanged || windowsChanged) {
            if (stateChanged && hint != null && hint != "android") applyDetectedPackage(hint)
            val changes = if (windowsChanged && Build.VERSION.SDK_INT >= 28) event.windowChanges else 0
            if (stateChanged || changes == 0 || changes and IDENTITY_CHANGES != 0) requestForegroundScan()
            else requestWindowScan()
            uiHandler.removeCallbacks(shadeRecheckRunnable)
            uiHandler.postDelayed(shadeRecheckRunnable, 300)
            statusBarSectionsDebugHandler.onWindowsChanged()
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            if (hint == "com.android.systemui" && useFastStatusBarEvents && islandOverlayHandler.watchesNotificationStatusBar()) {
                requestWindowScan()
            }
        } else if (hint == null || hint == "android") {
            requestWindowScan()
        } else {
            applyDetectedPackage(hint)
        }
    }

    private fun onCompatibilityChanged(paused: Boolean) {
        if (appliedPause == paused) return
        appliedPause = paused
        if (paused || !isA11yConnected) {
            cancelStatusBarRefresh()
            statusBarSectionsDebugHandler.destroy()
            islandOverlayHandler.setCompatibilityPaused(true)
            appFlowHandler.pauseCompatibility()
            buttonRemapHandler.pauseCompatibility()
            volumeStepsHandler.stop()
            stopInputEventListener()
        } else {
            islandOverlayHandler.setCompatibilityPaused(false)
            statusBarSectionsDebugHandler.start()
            updateInputEventListener()
            islandOverlayHandler.updateState()
            requestWindowScan()
            scheduleStatusBarRefresh()
        }
        updateNotificationEdgeEventDelay()
    }

    private fun applyDetectedPackage(detectedPackage: String) {
        if (!isA11yConnected || CompatibilityRuntime.isPaused(this)) return
        appFlowHandler.onPackageChanged(detectedPackage)
        islandOverlayHandler.updateConsciousGateState()
    }

    private val windowThread = HandlerThread("essentials-windows").apply { start() }
    private val windowHandler = Handler(windowThread.looper)
    private val uiHandler = Handler(Looper.getMainLooper())
    private val shadeRecheckRunnable = Runnable { requestWindowScan() }

    private fun canRefreshStatusBar(): Boolean =
        isA11yConnected && isScreenOn && !CompatibilityRuntime.isPaused

    @Volatile private var statusBarRefreshGeneration = 0L

    private val statusBarRefresh = Runnable {
        if (canRefreshStatusBar()) {
            val ticket = StatusBarWakeTicket(statusBarRefreshGeneration, CompatibilityRuntime.epoch)
            val stillEligible = {
                ticket.isCurrent(statusBarRefreshGeneration, CompatibilityRuntime.epoch, canRefreshStatusBar())
            }
            statusBarIconHandler?.updateAll(stillEligible)
            windowHandler.post {
                if (!stillEligible()) return@post
                // Read only known SystemUI icon bounds, once per wake. Never guess a missing node.
                val visible = if (!keyguardManager.isKeyguardLocked && StatusBarManager.hasIconHidingRequests(this)) {
                    runCatching { StatusBarLayoutUtil.visibleIconFlags(this) }.getOrDefault(emptySet())
                } else emptySet()
                if (stillEligible()) StatusBarManager.reassertFlags(this, visible, stillEligible)
            }
            serviceScope.launch(Dispatchers.IO) {
                StatusBarInsetsUtils.reassertHidden(this@ScreenOffAccessibilityService, stillEligible)
            }
        }
    }

    private fun cancelStatusBarRefresh() {
        statusBarRefreshGeneration++
        uiHandler.removeCallbacks(statusBarRefresh)
    }

    private fun scheduleStatusBarRefresh() {
        cancelStatusBarRefresh()
        // The keyguard dismissal and Island visibility update complete before the one-shot refresh.
        if (canRefreshStatusBar()) uiHandler.postDelayed(statusBarRefresh, STATUS_BAR_REFRESH_DELAY_MS)
    }

    @Volatile
    private var lastUnlockAt = 0L
    private var shadeExpandedNow = false

    private fun invalidateWindows() {
        scans.reset()
        requestForegroundScan()
    }

    private fun requestWindowScan() = enqueueScan(invalidate = false)
    private fun requestForegroundScan() = enqueueScan(invalidate = true)

    private fun enqueueScan(invalidate: Boolean) {
        if (!isA11yConnected || !isScreenOn || CompatibilityRuntime.isPaused) return
        if (scans.request(invalidate)) scheduleScan()
    }

    private fun scheduleScan() {
        // Batch bursts of ordinary window events without scheduling extra compatibility reads.
        Choreographer.getInstance().postFrameCallback { dispatchScan() }
    }

    private fun dispatchScan() {
        val ticket = scans.begin() ?: return
        if (isA11yConnected && isScreenOn && !CompatibilityRuntime.isPaused) startScan(ticket) else finishScan()
    }

    private data class WindowSnapshot(val main: List<AccessibilityWindowInfo>, val focused: String?)

    @Suppress("DEPRECATION")
    private fun focusedPackage(window: AccessibilityWindowInfo?): String? = runCatching {
        val root = if (Build.VERSION.SDK_INT >= 33) {
            if (window == null) getRootInActiveWindow(0) else window.getRoot(0)
        } else if (window == null) rootInActiveWindow else window.root
        root?.let {
            try { it.packageName?.toString()?.takeIf(String::isNotBlank) }
            finally { if (Build.VERSION.SDK_INT < 33) it.recycle() }
        }
    }.getOrNull()

    private fun readWindows(ticket: Long): WindowSnapshot? {
        if (!scans.current(ticket)) return null
        val main = windows.orEmpty()
        if (!scans.current(ticket)) return null
        val focused = main.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused }
        val pkg = focusedPackage(focused)
        return if (scans.current(ticket)) WindowSnapshot(main, pkg) else null
    }

    private fun startScan(ticket: Long) {
        windowHandler.post {
            val result = runCatching { trace("Nesland.windowIdentity") { readWindows(ticket) } }.getOrNull()
            uiHandler.post complete@{
                if (result != null && scans.current(ticket) && isA11yConnected && !CompatibilityRuntime.isPaused) {
                    result.focused?.let {
                        CompatibilityRuntime.onAppChanged(this, it)
                        if (it != appFlowHandler.currentPackage) applyDetectedPackage(it)
                        islandOverlayHandler.onForegroundPackage(it)
                    }
                    val epoch = CompatibilityRuntime.epoch
                    val watchBar = islandOverlayHandler.watchesNotificationStatusBar()
                    windowHandler.post { trace("Nesland.windowGeometry") { readGeometry(ticket, epoch, result.main, watchBar) } }
                    return@complete
                }
                finishScan()
            }
        }
    }

    private fun finishScan() {
        if (scans.finish()) scheduleScan()
    }

    private fun readGeometry(ticket: Long, epoch: Long, snapshot: List<AccessibilityWindowInfo>, watchBar: Boolean) {
        fun valid() = scans.current(ticket) && !CompatibilityRuntime.isPaused && epoch == CompatibilityRuntime.epoch
        try {
            if (!valid()) return
            val fullscreen = fullscreenOf(snapshot)
            val statusBarVisible = watchBar && isScreenOn && runCatching { StatusBarLayoutUtil.hasVisibleStatusBar(snapshot) }.getOrDefault(false)
            if (!valid()) return
            val shadeExpanded = isScreenOn && !keyguardManager.isKeyguardLocked &&
                SystemClock.elapsedRealtime() - lastUnlockAt > UNLOCK_SHADE_GRACE_MS && isShadeWindowVisible(snapshot)
            if (!valid()) return
            val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
            val volume = prefs.getBoolean("button_remap_pause_on_volume_dialog", true) &&
                KEY_FILTER_SETTINGS.any { prefs.getBoolean(it, false) } &&
                snapshot.any { valid() && VolumePanelDetector.isVolumePanel(it) }
            uiHandler.post {
                if (!valid()) return@post
                fullscreen?.let { islandOverlayHandler.setFullscreen(it) }
                islandOverlayHandler.setShadeExpanded(shadeExpanded)
                islandOverlayHandler.onStatusBarWindowVisibility(statusBarVisible && isScreenOn)
                shadeExpandedNow = shadeExpanded
                buttonRemapHandler.isVolumeDialogVisible = volume
            }
        } catch (_: Exception) {
            // A disappearing SystemUI window must not strand the next foreground request.
        } finally {
            uiHandler.post(::finishScan)
        }
    }

    private fun isShadeWindowVisible(currentWindows: List<android.view.accessibility.AccessibilityWindowInfo>?): Boolean {
        if (currentWindows.isNullOrEmpty()) return false
        val display = resources.displayMetrics
        val bounds = android.graphics.Rect()
        return currentWindows.any { window ->
            if (window.type != android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM) return@any false
            val title = window.title?.toString().orEmpty()
            val titled = SHADE_WINDOW_TITLES.any { title.contains(it, ignoreCase = true) }
            window.getBoundsInScreen(bounds)
            if (bounds.width() < display.widthPixels * 0.4f ||
                bounds.height() < display.heightPixels * (if (titled) 0.2f else 0.4f)
            ) return@any false
            titled || (!VolumePanelDetector.isVolumePanel(window) && !BubbleWindowDetector.isBubbleWindow(window))
        }
    }

    private fun fullscreenOf(currentWindows: List<android.view.accessibility.AccessibilityWindowInfo>?): Boolean? {
        if (currentWindows.isNullOrEmpty()) return null
        return try {
            val hasStatusBar = currentWindows.any { it.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM }
            val appWindow = currentWindows.firstOrNull { it.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused }
                ?: currentWindows.firstOrNull { it.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION }
                ?: return null
            val outBounds = android.graphics.Rect()
            appWindow.getBoundsInScreen(outBounds)
            val displayMetrics = resources.displayMetrics
            outBounds.width() >= displayMetrics.widthPixels && outBounds.height() >= displayMetrics.heightPixels && !hasStatusBar
        } catch (_: Exception) {
            null
        }
    }

    override fun onInterrupt() {
        if (::volumeStepsHandler.isInitialized) volumeStepsHandler.stop()
    }

    val statusListenersActive get() = statusBarIconHandler != null

    fun refreshOptionalHandlers() {
        val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
        val icons = prefs.getBoolean(SettingsRepository.KEY_STATUS_BAR_ICON_CONTROL_ENABLED, false)
        if (icons && statusBarIconHandler == null) {
            statusBarIconHandler = StatusBarIconHandler(this).also { it.register() }
        } else if (!icons) {
            statusBarIconHandler?.unregister()
            statusBarIconHandler = null
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_PROXIMITY) return
        val distance = event.values[0]
        val maxRange = event.sensor.maximumRange
        val isBlocked = distance < maxRange && distance < 5f
        flashlightHandler.isProximityBlocked = isBlocked
        val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
        val pocketTurnOffEnabled = prefs.getBoolean("flashlight_pocket_turn_off_enabled", false)
        if (pocketTurnOffEnabled && isBlocked && flashlightHandler.isTorchOn) {
            schedulePocketFlashlightTurnOff()
        } else {
            cancelPocketFlashlightTurnOff()
        }
    }

    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int,
    ) {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        islandOverlayHandler.onConfigurationChanged()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!isA11yConnected || CompatibilityRuntime.isPaused(this)) return false
        val keyCode = event.keyCode
        val isVolumeKey =
            keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN

        if (isVolumeKey) {
            val foregroundPackage = appFlowHandler.currentPackage
            if (appFlowHandler.isCameraApp(foregroundPackage)) return false
        }

        if (buttonRemapHandler.onKeyEvent(event)) return true

        if (isVolumeKey && volumeStepsHandler.onKeyEvent(event)) return true
        return super.onKeyEvent(event)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val action = intent?.action
        if (CompatibilityRuntime.isPaused(this) || intent?.getLongExtra(FlashlightActionReceiver.EXTRA_COMPATIBILITY_EPOCH, CompatibilityRuntime.epoch)?.let { it != CompatibilityRuntime.epoch } == true) {
            if (!isA11yConnected) stopSelf(startId)
            return START_NOT_STICKY
        }
        if (action == null) {
            if (!isA11yConnected) stopSelf(startId)
            return START_NOT_STICKY
        }

        when (action) {
            "LOCK_SCREEN" -> {
                val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
                val hapticTypeStr = prefs.getString("haptic_feedback_type", HapticFeedbackType.NONE.name)
                val hapticType =
                    try {
                        HapticFeedbackType.valueOf(hapticTypeStr ?: HapticFeedbackType.NONE.name)
                    } catch (_: Exception) {
                        HapticFeedbackType.NONE
                    }
                if (hapticType != HapticFeedbackType.NONE) {
                    ContextCompat.getSystemService(this, Vibrator::class.java)?.let {
                        performHapticFeedback(it, hapticType)
                    }
                }
                performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            }

            "APP_AUTHENTICATED" ->
                intent.getStringExtra("package_name")?.let { appFlowHandler.onAuthenticated(it) }

            "APP_AUTHENTICATION_FAILED" -> performGlobalAction(GLOBAL_ACTION_HOME)

            "CONSCIOUS_GATE_CONFIRMED" -> {
                intent.getStringExtra("package_name")?.let { appFlowHandler.onConsciousGateConfirmed(it) }
                islandOverlayHandler.updateConsciousGateState()
            }

            "CONSCIOUS_GATE_CLOSED" -> {
                intent.getStringExtra("package_name")?.let { appFlowHandler.onConsciousGateClosed(it) }
                islandOverlayHandler.updateConsciousGateState()
                performGlobalAction(GLOBAL_ACTION_HOME)
            }

            FlashlightActionReceiver.ACTION_INCREASE,
            FlashlightActionReceiver.ACTION_DECREASE,
            FlashlightActionReceiver.ACTION_OFF,
            FlashlightActionReceiver.ACTION_TOGGLE,
            FlashlightActionReceiver.ACTION_SET_INTENSITY,
            FlashlightActionReceiver.ACTION_START_SOS,
            FlashlightActionReceiver.ACTION_START_STROBE,
            FlashlightActionReceiver.ACTION_STOP_SPECIAL_MODES,
            FlashlightActionReceiver.ACTION_PULSE_NOTIFICATION,
            -> flashlightHandler.handleIntent(intent)
        }
        if (!isA11yConnected) stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun disconnectAccessibility() {
        if (!isA11yConnected) return
        bindingIdentity = null
        isA11yConnected = false
        if (instance === this) connected.value = false
        Shizuku.removeBinderReceivedListener(shizukuBinderListener)
        uiHandler.removeCallbacks(shadeRecheckRunnable)
        cancelStatusBarRefresh()
        CompatibilityRuntime.disconnect(this)
        pl.nes0x.nesland.compatibility.CompatibilityRecoveryService.disconnected()
        invalidateWindows()
        onCompatibilityChanged(true)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        disconnectAccessibility()
        stopSelf()
        return super.onUnbind(intent)
    }

    private var isInputEventListenerRequested: Boolean? = null

    private fun updateInputEventListener() {
        if (!isA11yConnected || CompatibilityRuntime.isPaused(this)) { stopInputEventListener(); return }
        val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("button_remap_enabled", false)
        val useShizuku = prefs.getBoolean("button_remap_use_shizuku", false)
        val needed =
            isEnabled &&
                ((useShizuku && !isScreenOn) || PowerButtonGestures.isListenerNeeded(SettingsRepository(this)))
        if (needed) startInputEventListenerIfEnabled() else stopInputEventListener()
    }

    private fun startInputEventListenerIfEnabled() {
        if (!isA11yConnected || CompatibilityRuntime.isPaused(this)) return
        val prefs = getSharedPreferences("essentials_prefs", MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("button_remap_enabled", false)
        val useShizuku = prefs.getBoolean("button_remap_use_shizuku", false)

        if (isEnabled && (useShizuku || PowerButtonGestures.isListenerNeeded(SettingsRepository(this)))) {
            try {
                val intent = Intent(this, InputEventListenerService::class.java)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
                isInputEventListenerRequested = true
            } catch (_: Exception) {
            }
        }
    }

    private fun stopInputEventListener() {
        if (isInputEventListenerRequested == false) return
        // Stopping a listener must never create a foreground service to deliver a stop action.
        runCatching { stopService(Intent(this, InputEventListenerService::class.java)) }
            .onSuccess { isInputEventListenerRequested = false }
    }

    companion object {
        private const val WINDOW_LIFETIME_CHANGES = AccessibilityEvent.WINDOWS_CHANGE_ADDED or
            AccessibilityEvent.WINDOWS_CHANGE_REMOVED
        private const val WINDOW_ENTRY_CHANGES = AccessibilityEvent.WINDOWS_CHANGE_ADDED or
            AccessibilityEvent.WINDOWS_CHANGE_ACTIVE or AccessibilityEvent.WINDOWS_CHANGE_FOCUSED
        private const val IDENTITY_CHANGES = WINDOW_LIFETIME_CHANGES or WINDOW_ENTRY_CHANGES or
            AccessibilityEvent.WINDOWS_CHANGE_PIP or
            AccessibilityEvent.WINDOWS_CHANGE_PARENT or AccessibilityEvent.WINDOWS_CHANGE_CHILDREN
        private val SHADE_WINDOW_TITLES = listOf("NotificationShade", "Notification shade", "Quick settings", "QuickSettings")
        private const val UNLOCK_SHADE_GRACE_MS = 1500L
        private const val STATUS_BAR_REFRESH_DELAY_MS = 400L
        private const val FAST_STATUS_BAR_EVENT_DELAY_MS = 16L
        private val KEY_FILTER_SETTINGS = setOf(
            "button_remap_enabled", SettingsRepository.KEY_VOLUME_STEPS_ENABLED,
            "flashlight_adjust_intensity_enabled", "flashlight_global_enabled",
        )
        private val STATUS_BAR_EVENT_SETTINGS = setOf(
            SettingsRepository.KEY_ISLAND_ENABLED,
            SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS,
            SettingsRepository.KEY_ISLAND_NOTIFICATION_GESTURES_V1,
            SettingsRepository.KEY_ISLAND_DISABLE_INTERACTIONS_IN_FULLSCREEN,
        )

        private val connected = kotlinx.coroutines.flow.MutableStateFlow(false)
        internal val connectionState: kotlinx.coroutines.flow.StateFlow<Boolean> = connected
        @Volatile var instance: ScreenOffAccessibilityService? = null

        fun duoCameraCenterX(): Float? = null
    }
}
