package com.sameerasw.essentials.island.plugins.flashlight

import com.sameerasw.essentials.island.ui.components.islandAccent

import com.sameerasw.essentials.utils.DeviceUtils
import androidx.compose.material3.MaterialTheme
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.app.KeyguardManager
import android.database.ContentObserver
import android.os.PowerManager
import android.provider.Settings
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.island.ui.IslandHaptics
import pl.nes0x.nesland.haptics.IslandHapticTarget
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.InteractionOverrides
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.ui.components.RollingText
import com.sameerasw.essentials.island.ui.components.CameraRow
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.utils.FlashlightUtil
import com.sameerasw.essentials.domain.model.FlashlightTap
import com.sameerasw.essentials.island.model.PluginRequest
import com.sameerasw.essentials.island.islandTextContext
import android.widget.Toast
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal enum class IslandFlashlightStatus {
    Idle, BlockedByDevice, NoFlash, CannotObserve, Unavailable, Off, On, ReadOnlyOff, ReadOnlyOn, ReadOnlyUnavailable,
}

class FlashlightPlugin : BaseIslandPlugin() {
    override val id = "flashlight"

    override val settingKeys = setOf(
        SettingsRepository.KEY_ISLAND_SHOW_FLASHLIGHT,
        FlashlightTap.KEY,
        SettingsRepository.KEY_PRIVILEGED_MODE,
    )

    private val cameraManager by lazy { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    private var cameraId: String? = null
    private var observingTorch = false
    private var torchOn = false
    private var nativeStatusKnown = false
    private var readOnlyObservation = false
    private var fallbackCameraId: String? = null
    private var privilegedOffJob: Job? = null
    private var publishedReadOnlyTap: FlashlightTap? = null
    private var fallbackJob: Job? = null
    private var fallbackObserver: ContentObserver? = null
    private val fallbackRequests = Channel<Unit>(Channel.CONFLATED)
    private fun requestRefresh() {
        val owner = ctx ?: return
        owner.mainHandler.post { if (ctx === owner) refresh() }
    }
    private val binderReceived = Shizuku.OnBinderReceivedListener { requestRefresh() }
    private val binderDead = Shizuku.OnBinderDeadListener { requestRefresh() }
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { _, _ -> requestRefresh() }
    private var percent = 100
    private var fadeJob: Job? = null
    private var startJob: Job? = null

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (ctx == null || id != cameraId) return
            stopFallback()
            nativeStatusKnown = true
            torchOn = enabled
            if (!enabled) privilegedOffFailed.value = false
            status.value = if (enabled) IslandFlashlightStatus.On else IslandFlashlightStatus.Off
            refresh()
        }

        override fun onTorchModeUnavailable(id: String) {
            if (ctx == null || id != cameraId) return
            nativeStatusKnown = false
            torchOn = false
            status.value = IslandFlashlightStatus.Unavailable
            startFallback()
            render()
        }

        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        override fun onTorchStrengthLevelChanged(id: String, level: Int) {
            if (ctx == null || id != cameraId || !nativeStatusKnown || readOnlyObservation) return
            percent = toPercent(level)
            render()
        }
    }

    override fun onStart() {
        runCatching { Shizuku.addBinderReceivedListenerSticky(binderReceived) }
        runCatching { Shizuku.addBinderDeadListener(binderDead) }
        runCatching { Shizuku.addRequestPermissionResultListener(permissionResult) }
        startJob = ctx?.scope?.launch {
            // The restricted hardware path must never initialize our CameraManager.
            if (settings.isIslandShowFlashlightEnabled() && !DeviceUtils.isTorchRestrictedDevice()) {
                FlashlightUtil.warmUp(context)
            }
        }
    }

    override fun onStop() {
        startJob?.cancel()
        privilegedOffJob?.cancel()
        privilegedOffFailed.value = false
        runCatching { Shizuku.removeBinderReceivedListener(binderReceived) }
        runCatching { Shizuku.removeBinderDeadListener(binderDead) }
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionResult) }
        stopFallback()
        stopObservingTorch()
        status.value = IslandFlashlightStatus.Idle
        publishedReadOnlyTap = null
    }

    private fun stopObservingTorch() {
        fadeJob?.cancel()
        if (observingTorch) runCatching { cameraManager.unregisterTorchCallback(callback) }
        observingTorch = false
        nativeStatusKnown = false
        cameraId = null
        torchOn = false
    }

    private fun stopFallback() {
        fallbackJob?.cancel()
        fallbackJob = null
        fallbackObserver?.let { runCatching { context.contentResolver.unregisterContentObserver(it) } }
        fallbackObserver = null
        if (readOnlyObservation) torchOn = false
        readOnlyObservation = false
        fallbackCameraId = null
    }

    private fun startFallback() {
        val owner = ctx ?: return
        if (!PrivilegedTorchReader.hasAccess(context)) {
            stopFallback()
            return
        }
        if (fallbackJob?.isActive == true) {
            fallbackRequests.trySend(Unit)
            return
        }
        stopFallback()
        // AOSP SystemUI writes these keys from torch callbacks. They are only
        // invalidation signals; the values may be stale or missing on vendor OSes.
        val observer = object : ContentObserver(owner.mainHandler) {
            override fun onChange(selfChange: Boolean) { fallbackRequests.trySend(Unit) }
        }
        fallbackObserver = observer
        for (key in listOf("flashlight_enabled", "flashlight_available")) {
            runCatching { context.contentResolver.registerContentObserver(Settings.Secure.getUriFor(key), false, observer) }
        }
        fallbackJob = owner.scope.launch {
            var failures = 0
            try {
                while (isActive && ctx === owner && settings.isIslandShowFlashlightRequested() && !nativeStatusKnown) {
                    if (!PrivilegedTorchReader.hasAccess(context)) {
                        readOnlyObservation = false
                        fallbackCameraId = null
                        torchOn = false
                        status.value = if (DeviceUtils.isTorchRestrictedDevice()) IslandFlashlightStatus.BlockedByDevice
                            else IslandFlashlightStatus.CannotObserve
                        render()
                        break
                    }
                    val interactive = context.getSystemService(PowerManager::class.java)?.isInteractive ?: false
                    if (!interactive || owner.isContentSuppressed()) {
                        readOnlyObservation = false
                        fallbackCameraId = null
                        torchOn = false
                        status.value = IslandFlashlightStatus.Idle
                        render()
                        // Suspend without periodic work while the screen is off or
                        // content is suppressed. A screen/visibility event wakes us.
                        fallbackRequests.receive()
                        continue
                    }
                    val snapshot = PrivilegedTorchReader.snapshot(context)
                    val state = snapshot?.enabled
                    if (ctx !== owner || nativeStatusKnown || !isActive) break
                    if (owner.isContentSuppressed() ||
                        context.getSystemService(PowerManager::class.java)?.isInteractive != true) continue
                    if (!PrivilegedTorchReader.hasAccess(context)) {
                        readOnlyObservation = false
                        fallbackCameraId = null
                        torchOn = false
                        status.value = if (DeviceUtils.isTorchRestrictedDevice()) IslandFlashlightStatus.BlockedByDevice
                            else IslandFlashlightStatus.CannotObserve
                        render()
                        break
                    }
                    val previous = status.value
                    val wasOn = torchOn
                    val previousCamera = fallbackCameraId
                    fallbackCameraId = snapshot?.cameraId
                    readOnlyObservation = state != null
                    torchOn = state == true
                    if (state == false) privilegedOffFailed.value = false
                    status.value = when (state) {
                        true -> IslandFlashlightStatus.ReadOnlyOn
                        false -> IslandFlashlightStatus.ReadOnlyOff
                        null -> IslandFlashlightStatus.ReadOnlyUnavailable
                    }
                    if (status.value != previous || wasOn != torchOn || previousCamera != fallbackCameraId) render()
                    failures = if (state == null) (failures + 1).coerceAtMost(3) else 0
                    // A vendor can omit both secure-setting callbacks: bounded
                    // rechecks only while visible, with backoff when unsupported.
                    val nextPoll = if (failures == 0) 5_000L else 10_000L * (1 shl (failures - 1))
                    withTimeoutOrNull(nextPoll) { fallbackRequests.receive() }
                    delay(150L)
                    while (fallbackRequests.tryReceive().isSuccess) { /* coalesce callbacks */ }
                }
            } finally {
                if (fallbackObserver === observer) {
                    runCatching { owner.service.contentResolver.unregisterContentObserver(observer) }
                    fallbackObserver = null
                    fallbackJob = null
                }
            }
        }
    }

    override fun onSuppressionChanged(suppressed: Boolean) {
        if (fallbackJob?.isActive == true) {
            if (suppressed) {
                readOnlyObservation = false
                fallbackCameraId = null
                torchOn = false
                status.value = IslandFlashlightStatus.Idle
                publish(null)
            }
            fallbackRequests.trySend(Unit)
        } else if (!suppressed) {
            refresh()
        }
    }

    private fun updateTorchObserver() {
        val c = ctx ?: return
        val restricted = DeviceUtils.isTorchRestrictedDevice()
        val hasFlash = runCatching { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH) }.getOrDefault(true)
        when {
            !settings.isIslandShowFlashlightRequested() -> {
                stopFallback()
                stopObservingTorch()
                status.value = IslandFlashlightStatus.Idle
            }
            !hasFlash -> {
                stopFallback()
                stopObservingTorch()
                status.value = IslandFlashlightStatus.NoFlash
            }
            restricted && !PrivilegedTorchReader.hasAccess(context) -> {
                stopFallback()
                stopObservingTorch()
                status.value = IslandFlashlightStatus.BlockedByDevice
            }
            restricted -> {
                if (observingTorch) stopObservingTorch()
                startFallback()
            }
            !observingTorch && fallbackJob?.isActive != true -> {
                cameraId = FlashlightUtil.getCameraId(context)
                if (cameraId == null) {
                    status.value = IslandFlashlightStatus.CannotObserve
                    startFallback()
                    return
                }
                observingTorch = runCatching {
                    cameraManager.registerTorchCallback(callback, c.mainHandler)
                }.isSuccess
                if (!observingTorch) {
                    cameraId = null
                    status.value = IslandFlashlightStatus.CannotObserve
                    startFallback()
                }
            }
            !nativeStatusKnown -> {
                if (!PrivilegedTorchReader.hasAccess(context)) {
                    stopFallback()
                    status.value = IslandFlashlightStatus.Unavailable
                } else startFallback()
            }
        }
    }

    override fun onScreenStateChanged() {
        if (fallbackJob?.isActive == true && context.getSystemService(PowerManager::class.java)?.isInteractive != true) {
            readOnlyObservation = false
            fallbackCameraId = null
            torchOn = false
            status.value = IslandFlashlightStatus.Idle
            publish(null)
        }
        refresh()
    }

    override fun refresh() {
        if (!settings.isIslandShowFlashlightEnabled() || settings.flashlightTap() != FlashlightTap.PRIVILEGED_TURN_OFF) {
            privilegedOffFailed.value = false
            privilegedOffJob?.cancel()
        }
        updateTorchObserver()
        val id = cameraId
        if (ctx != null && id != null && torchOn && nativeStatusKnown && !readOnlyObservation)
            percent = toPercent(FlashlightUtil.getCurrentLevel(context, id))
        if (readOnlyObservation && status.value == IslandFlashlightStatus.ReadOnlyOn && torchOn &&
            publishedReadOnlyTap == settings.flashlightTap().effective(false, canPrivilegedOff())) return
        render()
    }

    private fun maxLevel(): Int = cameraId?.let { FlashlightUtil.getMaxLevel(context, it) } ?: 1

    private fun toPercent(level: Int): Int = (level * 100f / maxLevel().coerceAtLeast(1)).toInt().coerceIn(1, 100)

    private fun render() {
        if (ctx == null || !torchOn || !settings.isIslandShowFlashlightEnabled()) {
            publishedReadOnlyTap = null
            publish(null)
            return
        }
        if (readOnlyObservation) {
            if (!PrivilegedTorchReader.hasAccess(context)) {
                publish(null)
                return
            }
            // No strength value, camera session, or implicit controls. Only an
            // explicitly opted-in, directly tapped OFF attempt is available.
            publishedReadOnlyTap = settings.flashlightTap().effective(false, canPrivilegedOff())
            publish(IslandItem(
                key = ITEM_KEY,
                priority = IslandPriority.FLASHLIGHT,
                placement = CompactPlacement.Dynamic,
                compact = listOf(CompactCell("flash.icon") {
                    IslandIcon(R.drawable.rounded_flashlight_on_24, size = 18.dp, tint = islandAccent())
                }),
                line = LineContent(icon = { IslandIcon(R.drawable.rounded_flashlight_on_24, tint = islandAccent()) },
                    start = context.getString(R.string.feat_flashlight_title), end = context.getString(R.string.island_flashlight_read_only_short)),
                interactions = tapInteractions(canControl = false),
            ))
            return
        }
        if (cameraId == null || !nativeStatusKnown || DeviceUtils.isTorchRestrictedDevice()) {
            publish(null)
            return
        }
        publishedReadOnlyTap = null
        val levels = maxLevel() > 1
        val value = percent
        val percentText = "$value%"
        publish(
            IslandItem(
                key = ITEM_KEY,
                chipLabel = percentText.takeIf { levels },
                chipProgress = (value / 100f).takeIf { levels },
                priority = IslandPriority.FLASHLIGHT,
                placement = CompactPlacement.Dynamic,
                compact = if (levels) {
                    listOf(
                        CompactCell("flash.icon") { IslandIcon(R.drawable.rounded_flashlight_on_24, size = 18.dp, tint = islandAccent()) },
                        CompactCell("flash.level") { RollingText(percentText) },
                    )
                } else {
                    listOf(CompactCell("flash.icon") { IslandIcon(R.drawable.rounded_flashlight_on_24, size = 18.dp, tint = islandAccent()) })
                },
                line = LineContent(icon = { IslandIcon(R.drawable.rounded_flashlight_on_24, tint = islandAccent()) }, start = "", end = percentText),
                expanded = ExpandedContent { scope ->
                    Column(Modifier.padding(scope.spec.expandedOutset).padding(top = scope.spec.expandedTopPadding, bottom = scope.spec.expandedBottomPadding)) {
                        scope.CameraRow(
                            start = {},
                            end = { RollingText(percentText) },
                        )
                        TorchBeam(
                            level = if (levels) value / 100f else 1f,
                            adjustable = levels,
                            color = islandAccent(),
                            onChange = ::setFraction,
                            onLampTap = {
                                turnOff()
                                scope.collapse()
                            },
                            onInteraction = scope::keepAlive,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                },
                dismissible = true,
                onDismiss = { turnOff() },
                interactions = tapInteractions(canControl = true),
            ),
        )
    }

    private fun tapInteractions(canControl: Boolean): InteractionOverrides {
        val owner = ctx ?: return InteractionOverrides()
        val tap = settings.flashlightTap().effective(canControl, canPrivilegedOff())
        val expectedCamera = fallbackCameraId.takeIf { tap == FlashlightTap.PRIVILEGED_TURN_OFF }
        val onTap: (() -> Boolean)? = if (tap == FlashlightTap.EXPAND) null else {
            {
                // A previously rendered action must not survive disabling a source,
                // changing its preference, suppression, or switching to read-only observation.
                val controlsAvailable = nativeStatusKnown && !readOnlyObservation && cameraId != null &&
                    !DeviceUtils.isTorchRestrictedDevice()
                if (ctx !== owner || !torchOn || !settings.isIslandShowFlashlightEnabled() ||
                    owner.isContentSuppressed() || settings.flashlightTap().effective(controlsAvailable, canPrivilegedOff()) != tap ||
                    context.getSystemService(PowerManager::class.java)?.isInteractive != true
                ) false
                else when (tap) {
                    FlashlightTap.TURN_OFF -> {
                        if (!turnOff()) Toast.makeText(context, context.islandTextContext().getString(R.string.island_flashlight_tap_failed), Toast.LENGTH_SHORT).show()
                        true
                    }
                    FlashlightTap.PRIVILEGED_TURN_OFF -> {
                        if (expectedCamera == null || fallbackCameraId != expectedCamera || !attemptPrivilegedOff(expectedCamera))
                            Toast.makeText(context, context.islandTextContext().getString(R.string.island_flashlight_tap_failed), Toast.LENGTH_SHORT).show()
                        true
                    }
                    FlashlightTap.QUICK_SETTINGS -> {
                        val opened = runCatching { owner.service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS) }
                            .getOrDefault(false)
                        if (opened) owner.request(PluginRequest.Collapse(id))
                        else Toast.makeText(context, context.islandTextContext().getString(R.string.island_flashlight_quick_settings_failed), Toast.LENGTH_SHORT).show()
                        true
                    }
                    FlashlightTap.EXPAND -> false
                }
            }
        }
        return InteractionOverrides(
            onTap = onTap,
            onLineTap = onTap,
            onLongPress = if (canControl) ({ turnOff(); Unit }) else null,
            directTapOnly = true,
        )
    }

    private fun canPrivilegedOff(): Boolean =
        readOnlyObservation && !nativeStatusKnown && fallbackCameraId != null && PrivilegedTorchReader.hasAccess(context)

    private fun attemptPrivilegedOff(expectedCamera: String): Boolean {
        val owner = ctx ?: return false
        fun mayContinue(): Boolean =
            ctx === owner && settings.isIslandShowFlashlightEnabled() &&
                settings.flashlightTap() == FlashlightTap.PRIVILEGED_TURN_OFF &&
                !nativeStatusKnown && !owner.isContentSuppressed() &&
                context.getSystemService(PowerManager::class.java)?.isInteractive == true &&
                context.getSystemService(KeyguardManager::class.java)?.isDeviceLocked == false &&
                context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false &&
                PrivilegedTorchReader.hasAccess(context)
        if (!torchOn || fallbackCameraId != expectedCamera || !canPrivilegedOff() || !mayContinue()) return false
        if (privilegedOffJob?.isCompleted == false) return true
        privilegedOffFailed.value = false
        privilegedOffJob = owner.scope.launch {
            val result = PrivilegedTorchOffController.disable(context, expectedCamera, ::mayContinue)
            if (ctx === owner) {
                if (result == TorchOffResult.Disabled) privilegedOffFailed.value = false
                if (result == TorchOffResult.Failed && mayContinue()) {
                    privilegedOffFailed.value = true
                    Toast.makeText(context, context.islandTextContext().getString(R.string.island_flashlight_privileged_off_failed),
                        Toast.LENGTH_SHORT).show()
                }
                // Do not guess OFF or hide the current item; the normal SystemUI
                // observer reads again and publishes only a confirmed state.
                fallbackRequests.trySend(Unit)
            }
        }
        return true
    }

    private fun setFraction(fraction: Float) {
        if (ctx == null || readOnlyObservation || !nativeStatusKnown || DeviceUtils.isTorchRestrictedDevice()) return
        val id = cameraId ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        fadeJob?.cancel()
        val max = maxLevel()
        try {
            cameraManager.turnOnTorchWithStrengthLevel(id, (fraction * max).toInt().coerceIn(1, max))
        } catch (_: Exception) {
        }
    }

    private fun turnOff(): Boolean {
        if (ctx == null || readOnlyObservation || !nativeStatusKnown || DeviceUtils.isTorchRestrictedDevice()) return false
        val id = cameraId ?: return false
        val fade = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE).getBoolean("flashlight_fade_enabled", false)
        if (fade && FlashlightUtil.isIntensitySupported(context, id)) {
            fadeJob?.cancel()
            fadeJob = ctx?.scope?.launch { FlashlightUtil.fadeFlashlight(context, id, targetOn = false) }
            return fadeJob != null
        }
        return try {
            cameraManager.setTorchMode(id, false)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val ITEM_KEY = "flashlight"
        private val status = MutableStateFlow(IslandFlashlightStatus.Idle)
        internal val observation = status.asStateFlow()
        private val privilegedOffFailed = MutableStateFlow(false)
        internal val lastPrivilegedOffFailed = privilegedOffFailed.asStateFlow()
    }
}

@Composable
private fun TorchBeam(
    level: Float,
    adjustable: Boolean,
    color: Color,
    onChange: (Float) -> Unit,
    onLampTap: () -> Unit,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var current by remember { mutableFloatStateOf(level.coerceIn(MIN_LEVEL, 1f)) }
    var dragging by remember { mutableStateOf(false) }
    var lastStep by remember { mutableIntStateOf((current * 10).toInt()) }
    var lastInteraction by remember { mutableStateOf(0L) }
    LaunchedEffect(level) {
        if (!dragging) current = level.coerceIn(MIN_LEVEL, 1f)
    }
    val shown by animateFloatAsState(current, label = "torchBeam")

    fun set(value: Float) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastInteraction >= INTERACTION_THROTTLE_MS) {
            lastInteraction = now
            onInteraction()
        }
        val previous = current
        current = value.coerceIn(MIN_LEVEL, 1f)
        onChange(current)
        val hitMilestone =
            current != previous &&
                (current == 1f || current == MIN_LEVEL || (previous - MILESTONE_LEVEL) * (current - MILESTONE_LEVEL) <= 0f)
        val step = (current * 10).toInt()
        if (hitMilestone) {
            lastStep = step
            IslandHaptics.tap(context, target = IslandHapticTarget.CARD)
        } else if (step != lastStep) {
            lastStep = step
            IslandHaptics.dragStep(context)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BEAM_HEIGHT),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(BEAM_HEIGHT)
                .blur {
                    edgeTreatment = BlurredEdgeTreatment.Unbounded
                    blurRadiusSpec =
                        BlurRadiusSpec.verticalGradient(
                            listOf(
                                BlurStop(0f, 40.dp),
                                BlurStop(0.5f, 18.dp),
                                BlurStop(0.85f, 4.dp),
                                BlurStop(1f, 0.dp),
                            ),
                        )
                },
        ) {
            val lampTop = size.height - LAMP_SIZE.toPx() * 0.82f
            val cx = size.width / 2f
            val baseHalf = LAMP_SIZE.toPx() * 0.28f
            val length = (lampTop - BEAM_TOP_CLEARANCE.toPx()) * (0.35f + 0.65f * shown)
            val topY = lampTop - length
            val topHalf = baseHalf + length * 0.5f
            val softness = length * 0.2f
            val alpha = 0.15f + 0.65f * shown
            for (layer in 0 until BEAM_LAYERS) {
                val t = layer / (BEAM_LAYERS - 1f)
                val beam = Path().apply {
                    moveTo(cx - baseHalf - t * softness * 0.15f, lampTop)
                    lineTo(cx - topHalf - t * softness, topY - t * softness * 0.5f)
                    lineTo(cx + topHalf + t * softness, topY - t * softness * 0.5f)
                    lineTo(cx + baseHalf + t * softness * 0.15f, lampTop)
                    close()
                }
                drawPath(
                    beam,
                    Brush.verticalGradient(
                        0f to color.copy(alpha = 0f),
                        1f to color.copy(alpha = alpha / BEAM_LAYERS * 1.6f),
                        startY = topY - softness * 0.5f,
                        endY = lampTop,
                    ),
                )
            }
        }
        IslandIcon(R.drawable.round_flashlight_on_24, size = LAMP_SIZE, tint = color)
        Box(
            Modifier
                .width(CONTROL_WIDTH)
                .fillMaxHeight()
            .pointerInput(adjustable) {
                detectTapGestures { offset ->
                    val lamp = LAMP_SIZE.toPx()
                    val onLamp = offset.y >= size.height - lamp &&
                        kotlin.math.abs(offset.x - size.width / 2f) <= lamp
                    if (onLamp) {
                        IslandHaptics.commit(context, target = IslandHapticTarget.CARD)
                        onLampTap()
                    } else if (adjustable) {
                        IslandHaptics.touchDown(context)
                        set(1f - offset.y / (size.height - lamp))
                    }
                }
            }
            .then(
                if (adjustable) {
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                dragging = true
                                onInteraction()
                                IslandHaptics.touchDown(context)
                            },
                            onDragEnd = {
                                dragging = false
                                onInteraction()
                                IslandHaptics.commit(context)
                            },
                            onDragCancel = { dragging = false },
                        ) { change, dragAmount ->
                            change.consume()
                            set(current - dragAmount / (size.height - LAMP_SIZE.toPx()))
                        }
                    }
                } else {
                    Modifier
                },
            ),
        )
    }
}

private const val MIN_LEVEL = 0.01f
private const val MILESTONE_LEVEL = 0.8f
private const val INTERACTION_THROTTLE_MS = 500L
private const val BEAM_LAYERS = 8
private val BEAM_HEIGHT = 200.dp
private val LAMP_SIZE = 72.dp
private val CONTROL_WIDTH = 220.dp
private val BEAM_TOP_CLEARANCE = 40.dp
