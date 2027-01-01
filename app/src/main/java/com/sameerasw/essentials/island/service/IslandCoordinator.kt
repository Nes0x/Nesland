package com.sameerasw.essentials.island.service

import com.sameerasw.essentials.island.model.NotificationGestures
import com.sameerasw.essentials.island.model.NotificationEdgeStart
import com.sameerasw.essentials.data.repository.ForkNotificationSettings
import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import pl.nes0x.nesland.playground.IslandPlayground
import pl.nes0x.nesland.playground.PlaygroundItems
import pl.nes0x.nesland.playground.IslandRenderSettings
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandChips
import com.sameerasw.essentials.island.gestures.CompactGestureController
import com.sameerasw.essentials.island.gestures.CompactGestures
import com.sameerasw.essentials.island.gestures.HiddenGestureDetector
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.DisplayRule
import com.sameerasw.essentials.island.model.islandHiding
import com.sameerasw.essentials.island.model.IslandDisplayPolicy
import com.sameerasw.essentials.island.model.NotificationContent
import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.island.model.Presentation
import com.sameerasw.essentials.island.model.PluginRequest
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPlugin
import com.sameerasw.essentials.island.model.IslandPluginContext
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.IslandTapOutcome
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.model.SideBubble
import com.sameerasw.essentials.island.model.SideBubblePriority
import com.sameerasw.essentials.island.model.StackIcon
import com.sameerasw.essentials.island.model.IslandShade
import com.sameerasw.essentials.island.model.PanelAction
import com.sameerasw.essentials.island.model.edgePanelCanStayOpen
import com.sameerasw.essentials.island.model.capturePanelVisibility
import com.sameerasw.essentials.island.ui.ExpandedHost
import com.sameerasw.essentials.island.ui.QuickPanelMotion
import com.sameerasw.essentials.island.ui.IslandShadeLayer
import com.sameerasw.essentials.island.ui.IslandSurfaceBridge
import androidx.compose.runtime.Composable
import com.sameerasw.essentials.island.plugins.alarm.AlarmPlugin
import com.sameerasw.essentials.island.plugins.alarm.NextAlarm
import pl.nes0x.nesland.learning.LearnedSources
import pl.nes0x.nesland.learning.LearnedSourcesPlugin
import com.sameerasw.essentials.island.plugins.brief.BriefPlugin
import com.sameerasw.essentials.island.plugins.caffeinate.CaffeinatePlugin
import com.sameerasw.essentials.island.plugins.calendar.CalendarPlugin
import com.sameerasw.essentials.island.plugins.call.CallPlugin
import com.sameerasw.essentials.island.plugins.consciousgate.ConsciousGatePlugin
import com.sameerasw.essentials.island.plugins.devices.DevicesPlugin
import com.sameerasw.essentials.island.plugins.flashlight.FlashlightPlugin
import com.sameerasw.essentials.island.plugins.hotspot.HotspotPlugin
import com.sameerasw.essentials.island.plugins.indicators.NfcPlugin
import com.sameerasw.essentials.island.plugins.indicators.OtherProfilePlugin
import com.sameerasw.essentials.island.plugins.sports.GoogleSportsPlugin
import com.sameerasw.essentials.island.plugins.devicestate.DeviceStatePlugin
import com.sameerasw.essentials.island.plugins.media.MediaPlugin
import com.sameerasw.essentials.island.plugins.navigation.NavigationPlugin
import com.sameerasw.essentials.island.plugins.network.NetworkPlugin
import com.sameerasw.essentials.island.plugins.notifications.NotificationsPlugin
import pl.nes0x.nesland.integration.island.IslandLifecycleEvents
import pl.nes0x.nesland.integration.island.IslandLifecycleGesture
import pl.nes0x.nesland.integration.island.IslandLifecycleSource
import pl.nes0x.nesland.integration.island.IslandLifecycleTracker
import com.sameerasw.essentials.island.plugins.notifications.hideInFullscreen
import com.sameerasw.essentials.island.plugins.progress.ProgressPlugin
import com.sameerasw.essentials.island.plugins.signal.SignalPlugin
import com.sameerasw.essentials.island.plugins.soundmode.SoundModePlugin
import com.sameerasw.essentials.island.plugins.starlink.StarlinkPlugin
import com.sameerasw.essentials.island.plugins.timebattery.TimeBatteryPlugin
import com.sameerasw.essentials.island.plugins.timer.TimerPlugin
import com.sameerasw.essentials.island.plugins.travel.TravelPlugin
import com.sameerasw.essentials.island.model.PROVIDER_RULE_GROUP
import com.sameerasw.essentials.island.model.ProviderRuleItem
import com.sameerasw.essentials.island.model.ProviderSurface
import com.sameerasw.essentials.island.remote.RemoteBriefCards
import com.sameerasw.essentials.island.remote.ProviderPriorities
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import com.sameerasw.essentials.island.remote.RemoteProvidersPlugin
import com.sameerasw.essentials.island.state.CameraAnchor
import com.sameerasw.essentials.island.state.CameraGeometry
import com.sameerasw.essentials.island.state.CompactCellWidths
import com.sameerasw.essentials.island.state.CompactSideLimits
import com.sameerasw.essentials.island.state.CompactWidthFit
import com.sameerasw.essentials.island.state.delayScheduler
import com.sameerasw.essentials.island.state.IslandController
import com.sameerasw.essentials.island.state.IslandStillness
import com.sameerasw.essentials.island.state.IslandUiState
import com.sameerasw.essentials.island.state.IslandItemsState
import com.sameerasw.essentials.island.state.IslandPresence
import com.sameerasw.essentials.island.ui.IslandActions
import com.sameerasw.essentials.island.ui.IslandFontFamily
import com.sameerasw.essentials.island.ui.IslandLayoutEnvironment
import com.sameerasw.essentials.island.ui.islandLayoutSpec
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.essentials.island.ui.IslandMotion
import com.sameerasw.essentials.island.ui.IslandRoot
import com.sameerasw.essentials.island.ui.IslandStackOverlap
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.translation.TranslatableText
import pl.nes0x.nesland.integration.island.NeslandCardsPlugin
import pl.nes0x.nesland.integration.host.NeslandInProcessHostAdapter
import com.sameerasw.essentials.utils.OwnAppForeground
import com.sameerasw.essentials.services.NotificationListener
import com.sameerasw.essentials.utils.StatusBarLayoutUtil
import com.sameerasw.essentials.utils.StatusBarManager
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun quickNotificationPanelItem(content: ExpandedContent) = IslandItem(
    key = "notification_edge_quick_panel",
    priority = IslandPriority.NOTIFICATION,
    placement = CompactPlacement.Dynamic,
    // ExpandedHost only shows the panel, but every IslandItem needs a valid compact cell.
    compact = listOf(CompactCell("quick_panel.icon") {
        IslandIcon(R.drawable.rounded_notifications_unread_24, size = 18.dp)
    }),
    compactVisible = false,
    expanded = content,
)

class IslandCoordinator(
    private val service: AccessibilityService,
) : SharedPreferences.OnSharedPreferenceChangeListener {

    private val settings by lazy { SettingsRepository.islandRenderer(service, IslandRenderSettings::accepts) }
    private val persistentSettings by lazy { SettingsRepository(service) }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val updatePending = java.util.concurrent.atomic.AtomicBoolean(false)
    @Volatile private var destroyed = false
    private val lockPoll = Runnable { applyVisibilityRules() }
    private val wm by lazy { service.getSystemService(Context.WINDOW_SERVICE) as WindowManager }
    private val keyguardManager by lazy { service.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }
    private val windowHost by lazy { IslandWindowHost(service, wm) }
    private val notificationEdge by lazy {
        NotificationEdge(service, wm, ::canUseNotificationEdge, ::requiresLongNotificationPull)
    }
    private val shadeWindow by lazy { IslandShadeWindow(service, wm) }

    private val controller = IslandController(
        scheduler = mainHandler.delayScheduler(),
        anchorProvider = { geometry?.anchor ?: CameraAnchor.Center },
    )

    private val lifecycleTracker = IslandLifecycleTracker()
    private val latestItems = HashMap<String, List<IslandItem>>()

    private fun canEmitLifecycleEvent(): Boolean =
        running && !playgroundActive && !playgroundItemsActive && !compatibilityBlocked() && !revealing && !hiding && !isScreenOff && !isContentSuppressed &&
            keyguardManager?.isKeyguardLocked == false &&
            settings.getIslandPreviewStage() == SettingsRepository.ISLAND_PREVIEW_STAGE_AUTO
    /** Resolve only trusted publishing plugins. A remote/custom key can never become a source ID. */
    private fun builtInSource(itemKey: String?): IslandLifecycleSource? {
        if (itemKey == null || itemKey == PREVIEW_KEY || itemKey == QUEUE_PREVIEW_KEY) return null
        val owner = latestItems.entries.singleOrNull { (_, items) -> items.any { it.key == itemKey } } ?: return null
        val item = owner.value.firstOrNull { it.key == itemKey } ?: return null
        return IslandLifecycleSource.fromItem(owner.key, item.priorityGroup)
    }

    private fun canEmitBuiltInEvent(): Boolean = canEmitLifecycleEvent() &&
        !settings.isIslandPreviewRingEnabled() &&
        controller.state.value.focusedKey !in setOf(PREVIEW_KEY, QUEUE_PREVIEW_KEY)

    private fun emitBuiltInInteraction(gesture: IslandLifecycleGesture, itemKey: String?) {
        if (!canEmitBuiltInEvent()) return
        val source = builtInSource(itemKey) ?: return
        IslandLifecycleEvents.emit(service, IslandLifecycleEvents.event(gesture, source))
    }

    private fun interactionKey(itemKey: String?): String? = controller.state.value.let { current ->
        when (current.stage) {
            IslandStage.Hidden -> null
            IslandStage.Compact -> itemKey?.takeIf { it in current.items }
            else -> current.focusedKey
        }
    }

    private fun reportBuiltInPresentation(state: IslandUiState) {
        val deliver = canEmitBuiltInEvent()
        val visible = if (deliver && state.stage != IslandStage.Hidden) {
            IslandItemsState.presence.value.asSequence()
                .filter { (_, presence) -> presence == IslandPresence.Shown }
                .mapNotNull { (source, _) -> IslandLifecycleSource.fromPlugin(source) }
                .toSet()
        } else emptySet()
        val expanded = builtInSource(state.focusedKey).takeIf { state.stage == IslandStage.Expanded }
        lifecycleTracker.presentation(state.stage != IslandStage.Hidden, visible, expanded, deliver).forEach { IslandLifecycleEvents.emit(service, it) }
    }

    private var userPriorities: Map<String, Int> = emptyMap()

    private fun publishItems(pluginId: String, items: List<IslandItem>) {
        if (compatibilityBlocked()) return
        latestItems[pluginId] = items
        items.forEach { it.userPriority = userPriorities[it.priorityGroup ?: pluginId] }
        if (pluginId != learnedSources.id) controller.setItems(pluginId, items)
        // A learned presentation is only a fallback. Native source data and controls always win.
        // Re-evaluate when either publisher changes, not just when a notification is posted.
        val learned = latestItems[learnedSources.id].orEmpty()
        if (pluginId == learnedSources.id ||
            (pluginId in LearnedSources.nativeGroups && learned.any { it.priorityGroup == pluginId })
        ) {
            val nativeGroups = LearnedSources.nativeGroups.filterTo(hashSetOf()) { !latestItems[it].isNullOrEmpty() }
            controller.setItems(learnedSources.id, learned.filter { LearnedSources.fallbackAllowed(it.priorityGroup, nativeGroups) })
        }
        if (IslandLifecycleSource.fromPlugin(pluginId) != null) {
            lifecycleTracker.activity(pluginId, items.isNotEmpty(), ::canEmitLifecycleEvent)
                ?.let { IslandLifecycleEvents.emit(service, it) }
        }
    }

    private fun resolvePriorities(): Map<String, Int> =
        IslandPriorityEntries.resolve(settings.getIslandPriorityOrder(), ProviderPriorities.entries(service, settings))

    private fun reloadPriorities() {
        userPriorities = resolvePriorities()
        applyVisibilityRules()
        latestItems.toMap().forEach { (id, items) -> publishItems(id, items) }
    }

    private val notifications = NotificationsPlugin()
    private var foregroundPackage: String? = null
    private val otherProfile = OtherProfilePlugin { foregroundPackage }
    private val progress = ProgressPlugin()
    private val googleSports = GoogleSportsPlugin()
    private val learnedSources = LearnedSourcesPlugin()
    private val remoteProviders = RemoteProvidersPlugin().also { plugin ->
        plugin.canOpenForRule = { providerArrivalRequest(it) != null }
    }
    private val flashlight = FlashlightPlugin()
    private val plugins: List<IslandPlugin> = listOf(
        CallPlugin(),
        TimeBatteryPlugin(),
        notifications,
        progress,
        MediaPlugin(),
        CalendarPlugin(),
        ConsciousGatePlugin(),
        flashlight,
        TimerPlugin(),
        SoundModePlugin(),
        AlarmPlugin(),
        remoteProviders,
        CaffeinatePlugin(),
        TravelPlugin(),
        NavigationPlugin(),
        NetworkPlugin(),
        SignalPlugin(),
        HotspotPlugin(),
        NfcPlugin(),
        otherProfile,
        googleSports,
        learnedSources,
        DeviceStatePlugin(),
        StarlinkPlugin(),
        DevicesPlugin(),
        NeslandCardsPlugin(),
        BriefPlugin(),
    )

    private var scope: CoroutineScope? = null
    private var geometry: CameraGeometry? = null
    private val spec = MutableStateFlow(IslandLayoutSpec())
    private val showRing = MutableStateFlow(false)

    private var isScreenOff = service.getSystemService(PowerManager::class.java)?.isInteractive == false
    private var isLandscape = false
    private var colorRevision by mutableIntStateOf(0)
    private var isFullscreenApp = false
    private var isShadeExpanded = false
    private var running = false
    private var compatibilityPaused = true
    private fun compatibilityBlocked() = compatibilityPaused || CompatibilityRuntime.isPaused(service)
    private fun readPolicy() = IslandDisplayPolicy(DisplayRule.read(settings.getString(SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1)))
    private var policy = readPolicy()

    private var defaults = persistentSettings.islandHiding()
    private var heldNotificationSource: String? = null

    private fun ActiveNotificationAlert.ruleContent(): NotificationContent {
        // Expanded conversation text may include older messages, not just this update.
        val currentMessage = text.takeIf { isConversation && it.isNotBlank() }
        return NotificationContent(title, currentMessage ?: expandedText?.takeIf { it.isNotBlank() } ?: text,
            notificationChannelId, notificationCategory)
    }

    private fun presentation(
        group: String, source: String?, notification: NotificationContent? = null, providerItem: ProviderRuleItem? = null,
    ): Presentation {
        // A held message may outlast a fullscreen setting change. Other sources stay filtered.
        val held = notifications.touchPaused && group == notifications.id && source != null && source == heldNotificationSource
        val hiding = if (held && defaults.fullscreen) defaults.copy(fullscreen = false) else defaults
        return policy.resolve(group, source, foregroundPackage, isLandscape, isFullscreenApp, hiding, notification, providerItem)
    }

    private fun IslandItem.providerRuleItem(source: String): ProviderRuleItem? {
        val prefix = "$source:"
        val rawId = key.takeIf { it.startsWith(prefix) }?.removePrefix(prefix)?.takeIf { it.isNotEmpty() } ?: return null
        return ProviderRuleItem(rawId, buildSet {
            if (compactVisible && compact.isNotEmpty()) add(ProviderSurface.PILL)
            if (line != null) add(ProviderSurface.LINE)
            if (expanded != null) add(ProviderSurface.EXPANDED)
        })
    }

    private fun providerArrivalRequest(item: IslandItem): PluginRequest? {
        if (!running || revealing || isContentSuppressed || isShadeExpanded || IslandShade.isOpen || isScreenOff || controller.isDismissed ||
            keyguardManager?.isKeyguardLocked == true || controller.state.value.stage in setOf(IslandStage.Expanded, IslandStage.Line)
        ) return null
        val source = item.priorityGroup?.takeIf(IslandPriorityEntries::isProvider)
            ?.let(IslandPriorityEntries::providerPackage) ?: return null
        val providerItem = item.providerRuleItem(source) ?: return null
        return when (policy.providerArrival(source, foregroundPackage, isLandscape, isFullscreenApp, defaults, providerItem)) {
            Presentation.EXPANDED -> PluginRequest.Expand(item.key)
            Presentation.LINE -> PluginRequest.Peek(item.key, settings.getIslandPeekDurationMs())
            else -> null
        }
    }

    private fun refreshBriefVisibility() {
        RemoteBriefCards.setVisibility { card ->
            policy.showsProviderBriefCard(card.packageName, foregroundPackage, isLandscape, isFullscreenApp, card.payload.key)
        }
    }

    private fun refreshRules() {
        refreshNotificationView()
        if (running) progress.refresh()
        controller.refreshPresentation()
        refreshBriefVisibility()
    }
    private var textInputActive = false

    private val isWindowSuppressed: Boolean
        get() {
            if (compatibilityBlocked()) return true
            if (settings.isFoldableDevice() && settings.isIslandHiddenInCurrentOrientation()) return true
            if (notifications.reading && manualPanelAvailable()) return false
            val screenHiding = defaults.copy(
                fullscreen = hideInFullscreen(isFullscreenApp, !defaults.fullscreen, notifications.touchPaused),
            )
            return screenHiding.hidesScreen(isLandscape, isFullscreenApp) &&
                !policy.canShowException(foregroundPackage, isLandscape, isFullscreenApp, screenHiding)
        }

    private fun closeUnavailablePanel() {
        if (!manualPanelAvailable()) {
            notifications.endReading()
            closePanelOnContextChange()
        }
    }

    private fun closePanelOnContextChange() {
        // Remove a Quick panel even if an ordinary close is already animating out.
        if (shadeWindow.isQuickPanel) shadeWindow.dismiss()
        IslandShade.close()
    }

    private fun quickPanelMotionEnabled() =
        Settings.Global.getFloat(service.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

    private fun manualPanelAvailable() = !playgroundActive && edgePanelCanStayOpen(
        enabled = !compatibilityBlocked() && settings.isIslandEnabled() && settings.isIslandShowNotificationsEnabled() &&
            !isShadeExpanded && !(settings.isFoldableDevice() && settings.isIslandHiddenInCurrentOrientation()),
        screenOff = isScreenOff,
        locked = keyguardManager?.isKeyguardLocked == true,
    )

    private val isContentSuppressed: Boolean
        get() = isWindowSuppressed ||
            when (settings.getIslandShowWhen()) {
                SettingsRepository.ISLAND_SHOW_WHEN_ALWAYS -> false
                SettingsRepository.ISLAND_SHOW_WHEN_SCREEN_ON -> isScreenOff
                else -> isScreenOff || keyguardManager?.isKeyguardLocked == true
            } ||
            (settings.isIslandHideOnShadeEnabled() && isShadeExpanded)

    private val compactGestures = CompactGestureController(
        context = service,
        settings = settings,
        scope = { scope },
        openBrief = { openBrief() },
    )

    private val hiddenGestures = HiddenGestureDetector(
        context = service,
        gestures = { if (!playgroundActive && alwaysGesturesActive()) compactGestures else CompactGestures.None },
        onTap = { showDismissed() },
        onFeedback = { controller.setFeedbackActive(it) },
    )

    private fun alwaysGesturesActive() =
        settings.isIslandAlwaysGesturesEnabled() && !(settings.isIslandAlwaysGesturesPortraitOnlyEnabled() && isLandscape)

    private fun gesturesBlockedByOrientation() =
        settings.isIslandAlwaysGesturesEnabled() && settings.isIslandAlwaysGesturesPortraitOnlyEnabled() && isLandscape

    private fun edgeEnabled(gestures: NotificationGestures) = !playgroundActive && gestures.interceptsEdge(
        fullscreen = isFullscreenApp,
        disableInFullscreen = settings.isIslandDisableInteractionsInFullscreenEnabled(),
    ) && settings.isIslandShowNotificationsEnabled() &&
        !(settings.isFoldableDevice() && settings.isIslandHiddenInCurrentOrientation())

    private var statusBarWindowVisible = false

    internal fun watchesNotificationStatusBar(): Boolean = running &&
        IslandShade.gestures.edge > 0 && IslandShade.gestures.panel != PanelAction.SYSTEM &&
        (isLandscape || IslandShade.gestures.edgeStart != NotificationEdgeStart.BELOW) &&
        settings.isIslandShowNotificationsEnabled()

    internal fun onStatusBarWindowVisibility(visible: Boolean) {
        if (statusBarWindowVisible == visible) return
        statusBarWindowVisible = visible
        onStatusBarChanged()
    }

    private fun barVisible() = statusBarAllowsNotificationEdge(windowHost.statusBarVisible(), statusBarWindowVisible)

    private fun onStatusBarChanged() {
        // Arm input before refreshing content. The next DOWN can arrive during the reveal animation.
        syncNotificationEdge()
        if (running && (isFullscreenApp || pendingFullscreen) && barVisible()) {
            mainHandler.removeCallbacks(applyFullscreen)
            pendingFullscreen = false
            applyFullscreen.run()
        }
    }

    private fun currentNotificationEdgeMode() = notificationEdgeMode(
        enabled = running && edgeEnabled(IslandShade.gestures) &&
            manualPanelAvailable() && !IslandShade.isOpen && !textInputActive,
        insetsVisible = windowHost.statusBarVisible(),
        systemBarVisible = statusBarWindowVisible,
        belowStatusBar = IslandShade.gestures.startsBelowStatusBar(isLandscape),
        landscape = isLandscape,
    )

    private fun requiresLongNotificationPull() = isLandscape && !barVisible()

    private fun canUseNotificationEdge() = currentNotificationEdgeMode() == NotificationEdgeMode.ARMED

    private fun syncNotificationEdge() {
        val gestures = IslandShade.gestures
        val mode = currentNotificationEdgeMode()
        val startsBelow = gestures.startsBelowStatusBar(isLandscape)
        val zone = notificationEdge.zone(gestures, enabled = mode != NotificationEdgeMode.OFF, belowStatusBar = startsBelow)
            ?.withLandscapeAutoTop(gestures.edgeStart, isLandscape)
        windowHost.setNotificationEdgeZone(zone)
        notificationEdge.update(zone, windowHost.interactiveBounds, mode)
    }

    private fun syncGestureHitbox() {
        syncNotificationEdge()
        val duoTakesTap = settings.isDuoOnlyWhenIslandDismissed() &&
            !(settings.isFoldableDevice() && settings.isDuoHiddenInCurrentOrientation())
        val wanted = alwaysGesturesActive() || (controller.isDismissed && !duoTakesTap && !gesturesBlockedByOrientation())
        windowHost.setAlwaysGestures(running && !playgroundActive && wanted && !isContentSuppressed)
    }

    fun showDismissed() {
        mainHandler.post {
            if (isContentSuppressed) return@post
            if (!controller.restoreIsland()) openBriefIfEnabled()
        }
    }

    private fun onSurfaceTouch(down: Boolean) {
        if (playgroundActive && down) return
        val state = controller.state.value
        val pause = down && state.focusedKey == NotificationsPlugin.ITEM_KEY &&
            (state.stage == IslandStage.Line || state.stage == IslandStage.Expanded) &&
            settings.getBoolean(SettingsRepository.KEY_ISLAND_NOTIF_TOUCH_PAUSE, ForkNotificationSettings.DEFAULT_TOUCH_PAUSE)
        if (pause == notifications.touchPaused) return
        heldNotificationSource = state.focused?.sourcePackage.takeIf { pause }
        notifications.onTouchPauseChanged(pause)
        controller.setUserHold(pause)
        if (!pause && running && isFullscreenApp) {
            refreshRules()
            updateState()
        }
    }
    private val rejections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private fun actionsFor(session: Long?) = object : IslandActions {
        override val isolatedPreview = session != null
        private fun current() = running && session == renderedSession && session == IslandPlayground.sessionId &&
            !compatibilityBlocked()
        override val centerIsolatedPreview: Boolean get() = false
        override val rejections: Flow<Unit> get() = this@IslandCoordinator.rejections
        override val compactGestures: CompactGestures
            get() = if (isolatedPreview || !current()) CompactGestures.None else this@IslandCoordinator.compactGestures
        override fun onTap(itemKey: String?): IslandTapOutcome {
            if (!current()) return IslandTapOutcome.Rejected
            val actualKey = interactionKey(itemKey)
            emitBuiltInInteraction(IslandLifecycleGesture.BUILTIN_TAP, actualKey)
            return controller.onTapOutcome(itemKey)
        }
        override fun onLongPress(itemKey: String?) {
            if (current() && !notifications.touchPaused) {
                emitBuiltInInteraction(IslandLifecycleGesture.BUILTIN_LONG_PRESS, interactionKey(itemKey))
                controller.onLongPress(itemKey)
            }
        }
        override fun onCollapse() { if (current()) controller.collapse() }
        override fun onDismiss(): Boolean {
            if (!current()) return false
            // Capture the eligible source before dismissal changes focus or removes the item.
            val source = builtInSource(controller.state.value.focusedKey).takeIf { canEmitBuiltInEvent() }
            val accepted = controller.dismissFocused()
            if (accepted && source != null) IslandLifecycleEvents.emit(
                service, IslandLifecycleEvents.event(IslandLifecycleGesture.BUILTIN_DISMISS, source),
            )
            return accepted
        }
        override fun onDismissIsland() { if (current()) controller.dismissIsland() }
        override fun onInteraction() {
            if (!current()) return
            pokeStillness()
            val focused = controller.state.value.focusedKey
            if (!playgroundActive) plugins.forEach { it.onUserInteraction(focused) }
            controller.onUserInteraction()
        }

        override fun onHold(held: Boolean) {
            if (!current()) return
            mainHandler.removeCallbacks(holdTick)
            controller.setUserHold(held)
            onInteraction()
            if (held && !isolatedPreview) mainHandler.postDelayed(holdTick, HOLD_TICK_MS)
        }

        override fun onTextInputChanged(active: Boolean) {
            if (current() && !isolatedPreview) setTextInput(active)
        }

        override fun onAdvance(): Boolean {
            if (!current()) return false
            val source = builtInSource(controller.state.value.focusedKey).takeIf { canEmitBuiltInEvent() }
            val accepted = controller.advanceFocused()
            if (accepted && source != null) IslandLifecycleEvents.emit(
                service, IslandLifecycleEvents.event(IslandLifecycleGesture.BUILTIN_ADVANCE, source),
            )
            return accepted
        }

        override fun onExpandItem(itemKey: String) {
            if (!current()) return
            emitBuiltInInteraction(IslandLifecycleGesture.BUILTIN_TAP, itemKey)
            controller.expand(itemKey, manual = true)
        }

        override fun onItemOpenRequested(itemKey: String) {
            if (!current()) return
            onItemTapped(itemKey)
            emitBuiltInInteraction(IslandLifecycleGesture.BUILTIN_OPEN, itemKey)
        }

        override fun onItemTapped(itemKey: String) {
            if (current()) emitBuiltInInteraction(IslandLifecycleGesture.BUILTIN_TAP, itemKey)
        }

        override fun onItemHeld(itemKey: String) {
            if (current()) emitBuiltInInteraction(IslandLifecycleGesture.BUILTIN_LONG_PRESS, itemKey)
        }

        override fun onOpenFocused() {
            if (!current()) return
            controller.state.value.focused?.let(controller::requestOpen)
            controller.collapse()
        }
    }

    private var thermalReduction = false
    private var stopThermalMonitor: (() -> Unit)? = null

    private fun refreshThermalMonitor() {
        stopThermalMonitor?.invoke()
        stopThermalMonitor = null
        thermalReduction = false
        if (settings.isAdaptiveVisualQualityEnabled()) {
            stopThermalMonitor = com.sameerasw.essentials.ui.theme.ThermalVisualMonitor.observe(service) { reduced ->
                if (thermalReduction != reduced) {
                    thermalReduction = reduced
                    if (running) applyConfig()
                }
            }
        }
    }

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            pokeStillness()
            applyConfig()
        }
    }

    private fun setTextInput(active: Boolean) {
        textInputActive = active
        windowHost.setTextInput(active)
        syncNotificationEdge()
        val state = controller.state.value
        val replying = active && state.stage == IslandStage.Expanded && state.focusedKey == NotificationsPlugin.ITEM_KEY
        if (notifications.replying != replying) {
            notifications.setReplyActive(replying)
            if (state.focusedKey == NotificationsPlugin.ITEM_KEY) controller.onUserInteraction()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> isScreenOff = true
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> isScreenOff = false
                Intent.ACTION_TIME_CHANGED -> {
                    if (running) {
                        NeslandInProcessHostAdapter.refreshExpiry(service)
                        googleSports.onTimeChanged()
                    }
                    return
                }
                else -> return
            }
            if (!running) {
                if (!isScreenOff) updateState()
                return
            }
            applySuppression()
            applyVisibilityRules()
            if (!isScreenOff && !hiding && settings.isIslandEnabled() && !compatibilityBlocked()) {
                windowHost.revalidate(resetAttempts = true)
            }
            plugins.forEach { it.onScreenStateChanged() }
        }
    }

    // All inputs are read when this runs. Coalesce queued refreshes rather than reapplying
    // configuration and refreshing every plugin once for each preference in a batch.
    private val refreshState = Runnable {
        updatePending.set(false)
        if (!destroyed) {
            if (compatibilityBlocked()) { stop(); return@Runnable }
            if (!settings.isIslandEnabled()) controller.restoreIsland()
            closeUnavailablePanel()
            val shouldRun = settings.isIslandEnabled() && (!isWindowSuppressed || IslandShade.isOpen ||
                edgeEnabled(if (running) IslandShade.gestures else NotificationGestures.load(settings)))
            if (!shouldRun) {
                stop(animate = true)
                return@Runnable
            }
            val wasRunning = running
            start()
            if (!running) return@Runnable
            // start() installs the layout and BaseIslandPlugin.start already refreshes each source.
            if (wasRunning) applyConfig()
            applySuppression()
            if (!hiding) windowHost.revalidate()
            if (wasRunning) plugins.forEach { it.refresh() }
        }
    }

    init {
        progress.visibleByRule = { presentation("live_updates", it.packageName) != Presentation.HIDDEN }
        controller.presentation = { plugin, item ->
            val id = item.priorityGroup ?: plugin
            val provider = IslandPriorityEntries.isProvider(id)
            val group = when {
                provider -> PROVIDER_RULE_GROUP
                id == "call" -> CALLS_ENTRY
                else -> IslandPriorityEntries.all.firstOrNull { id in it.pluginIds }?.id ?: id
            }
            val source = item.sourcePackage ?: if (provider) IslandPriorityEntries.providerPackage(id) else null
            when {
                plugin == learnedSources.id -> {
                    val content = learnedSources.notificationContent(item.key)
                    if (content == null || isContentSuppressed || isScreenOff || keyguardManager?.isKeyguardLocked != false) {
                        Presentation.HIDDEN
                    } else {
                        val visibility = policy.resolve(notifications.id, source, foregroundPackage, isLandscape,
                            isFullscreenApp, defaults, content)
                        if (visibility == Presentation.HIDDEN || group == notifications.id) visibility
                        else presentation(group, source, content)
                    }
                }
                plugin == notifications.id && item.key == NotificationsPlugin.ITEM_KEY ->
                    notifications.presentationForPublished(source) ?: presentation(group, source)
                else -> presentation(group, source, providerItem = source?.takeIf { provider }?.let { item.providerRuleItem(it) })
            }
        }
        controller.replacementPopup = { source, _ ->
            if (source == notifications.id) notifications.replacementPopup() else null
        }
        notifications.automaticPresentation = { alert ->
            presentation(notifications.id, alert.packageName, alert.ruleContent())
        }
        notifications.capturePresentation = {
            capturePanelVisibility(isFullscreenApp) { alert: ActiveNotificationAlert, fullscreen ->
                policy.manualNotification(alert.packageName, foregroundPackage, isLandscape,
                    fullscreen, defaults, alert.ruleContent())
            }
        }
        notifications.optionsFor = { alert ->
            policy.notificationOptions(alert.packageName, foregroundPackage, isLandscape, isFullscreenApp, alert.ruleContent())
        }
        notifications.captureOptions = {
            capturePanelVisibility(isFullscreenApp) { alert: ActiveNotificationAlert, fullscreen ->
                policy.notificationOptions(alert.packageName, foregroundPackage, isLandscape, fullscreen, alert.ruleContent())
            }
        }
        notifications.captureGrouping = {
            capturePanelVisibility(isFullscreenApp) { alert: ActiveNotificationAlert, fullscreen ->
                policy.notificationGrouping(alert.packageName, foregroundPackage, isLandscape, fullscreen, alert.ruleContent())
            }
        }
        notifications.onReadingEnded = { if (running && isFullscreenApp) updateState() }
        notifications.manualPanelAvailable = ::manualPanelAvailable
        notifications.groupingFor = { alert ->
            policy.notificationGrouping(alert.packageName, foregroundPackage, isLandscape, isFullscreenApp, alert.ruleContent())
        }
        notifications.deferFor = { alert ->
            policy.defersOwnerNotification(alert.packageName, foregroundPackage, isLandscape, isFullscreenApp, defaults, alert.ruleContent())
        }
        settings.registerOnSharedPreferenceChangeListener(this)
        refreshThermalMonitor()
        isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        refreshBriefVisibility()
        service.registerReceiver(
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_USER_PRESENT)
            },
        )
        service.registerReceiver(powerSaveReceiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        controller.fallbackTapKey = {
            if (playgroundActive) BriefPlugin.ITEM_KEY.takeIf { it in controller.state.value.items }
            else BriefPlugin.ITEM_KEY.takeIf { settings.isIslandBriefEnabled() }
        }
        controller.opensOnExpandedTap = { it.key != BriefPlugin.ITEM_KEY && settings.isIslandTapToOpenExpandedEnabled() }
        controller.onOpenRequested = { key -> emitBuiltInInteraction(IslandLifecycleGesture.BUILTIN_OPEN, key) }
        controller.onStageChanged = { stage ->
            val focused = controller.state.value.focusedKey
            lifecycleTracker.stage(
                stage,
                canEmitLifecycleEvent() && focused != PREVIEW_KEY && focused != QUEUE_PREVIEW_KEY,
            )?.let { IslandLifecycleEvents.emit(service, it) }
            if (stage != IslandStage.Expanded && textInputActive) setTextInput(false)
            windowHost.onStageChanged(stage)
            syncStatusBar()
        }
        controller.onStateChanged = { state ->
            if (!playgroundActive && !playgroundItemsActive) reportLiveState(state)
        }
        settings.setIslandPreviewRingEnabled(false)
        settings.setIslandPreviewStage(SettingsRepository.ISLAND_PREVIEW_STAGE_AUTO)
        updateState()
    }

    private fun reportLiveState(state: IslandUiState) {
        reportBuiltInPresentation(state)
        val visible = state.stage != IslandStage.Hidden
        reportVisibility(visible)
        reportCameraOccupied(visible && !(state.stage == IslandStage.Compact && state.arrangement.visibleItems.isEmpty()))
        reportDismissed(controller.isDismissed && !visible)
        publishSideLimits()
        val expanded = state.stage == IslandStage.Expanded
        if (expanded != lastExpanded) {
            lastExpanded = expanded
            onExpandedChanged?.invoke(expanded)
        }
    }

    // Fires with true while the island has anything on screen
    var onVisibilityChanged: ((Boolean) -> Unit)? = null
    private var lastVisible = false

    var onExpandedChanged: ((Boolean) -> Unit)? = null
    private var lastExpanded = false

    var onCameraOccupiedChanged: ((Boolean) -> Unit)? = null
    private var lastCameraOccupied = false

    private fun reportCameraOccupied(occupied: Boolean) {
        if (occupied == lastCameraOccupied) return
        lastCameraOccupied = occupied
        onCameraOccupiedChanged?.invoke(occupied)
    }

    var onDismissedChanged: ((Boolean) -> Unit)? = null
    private var lastDismissed = false

    private fun reportDismissed(dismissed: Boolean) {
        if (dismissed == lastDismissed) return
        lastDismissed = dismissed
        syncGestureHitbox()
        onDismissedChanged?.invoke(dismissed)
    }

    private fun reportVisibility(visible: Boolean) {
        if (visible == lastVisible) return
        lastVisible = visible
        onVisibilityChanged?.invoke(visible)
    }

    fun openBrief() {
        mainHandler.post { expandBrief() }
    }

    private fun expandBrief() {
        if (compatibilityBlocked()) return
        if (controller.canExpand(BriefPlugin.ITEM_KEY)) controller.expand(BriefPlugin.ITEM_KEY) else rejections.tryEmit(Unit)
    }

    fun openBriefIfEnabled() {
        if (settings.isIslandBriefEnabled()) openBrief()
    }

    fun openHub() {
        mainHandler.post {
            if (compatibilityBlocked()) return@post
            val state = controller.state.value
            val hub = state.items[NotificationsPlugin.ITEM_KEY]?.takeIf { it.expanded != null }
            when {
                hub != null -> controller.expand(hub.key, manual = true)
                settings.isIslandBriefEnabled() -> expandBrief()
            }
        }
    }

    fun updateState() {
        if (destroyed || !updatePending.compareAndSet(false, true)) return
        if (!mainHandler.post(refreshState)) updatePending.set(false)
    }

    private var autoExpandedAt = 0L

    private val stillRunnable = Runnable {
        val stage = controller.state.value.stage
        if (running && preferStill() && (stage == IslandStage.Compact || stage == IslandStage.Hidden)) {
            setStill(true)
        }
    }

    private fun preferStill(): Boolean =
        settings.isIslandPreferStillEnabled() || service.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true

    private fun pokeStillness() {
        mainHandler.removeCallbacks(stillRunnable)
        setStill(false)
        if (running && preferStill()) mainHandler.postDelayed(stillRunnable, IslandStillness.IDLE_MS)
    }

    private fun setStill(still: Boolean) {
        if (IslandStillness.set(still) && running) {
            // Only these sources read isStill while building their items or scheduling ticks.
            // Composables observing the stillness flow already update independently.
            plugins.forEach { plugin ->
                when (plugin) {
                    is TimeBatteryPlugin, is TimerPlugin, is CallPlugin, is CaffeinatePlugin,
                    is MediaPlugin, is StarlinkPlugin -> plugin.refresh()
                }
            }
        }
    }

    private val holdTick: Runnable = object : Runnable {
        override fun run() {
            val focused = controller.state.value.focusedKey
            if (!playgroundActive) plugins.forEach { it.onUserInteraction(focused) }
            mainHandler.postDelayed(this, HOLD_TICK_MS)
        }
    }

    private fun onOutsideTouch() {
        if (!running || !settings.isIslandDismissOnOutsideEnabled()) return
        if (textInputActive) return
        if (settings.getIslandPreviewStage() == SettingsRepository.ISLAND_PREVIEW_STAGE_EXPANDED) return
        if (controller.state.value.stage != IslandStage.Expanded) return
        if (controller.state.value.focusedKey?.let(controller.keepExpanded) == true) return
        if (SystemClock.uptimeMillis() - autoExpandedAt < OUTSIDE_DISMISS_GRACE_MS) return
        mainHandler.post { controller.collapse() }
    }

    private var pendingPackage: String? = null
    private val applyForegroundPackage = Runnable {
        val packageName = pendingPackage ?: return@Runnable
        pendingPackage = null
        if (foregroundPackage == packageName || isTransientPackage(packageName)) return@Runnable
        val wasSuppressed = isWindowSuppressed
        notifications.endReading()
        closePanelOnContextChange()
        if (running) NextAlarm.onForegroundChanged(packageName)
        foregroundPackage = packageName
        if (running) otherProfile.refresh()
        refreshRules()
        if (wasSuppressed != isWindowSuppressed) updateState()
        onLauncher = packageName in launcherPackages
        applyVisibilityRules()
    }

    fun onForegroundPackage(packageName: String) {
        if (compatibilityBlocked()) return
        if (pendingPackage == packageName || (pendingPackage == null && foregroundPackage == packageName)) return
        if (isTransientPackage(packageName)) return
        pendingPackage = packageName
        mainHandler.removeCallbacks(applyForegroundPackage)
        mainHandler.postDelayed(applyForegroundPackage, SETTLE_MS)
    }

    private var onLauncher = true

    private val launcherPackages: Set<String> by lazy {
        try {
            service.packageManager
                .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
                .map { it.activityInfo.packageName }
                .filter { it != service.packageName }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun isTransientPackage(packageName: String): Boolean =
        packageName == "android" ||
            packageName == "com.android.systemui" ||
            (packageName == service.packageName && !OwnAppForeground.isVisible) ||
            packageName == Settings.Secure.getString(service.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')

    private fun applyVisibilityRules() {
        closeUnavailablePanel()
        val entries = IslandPriorityEntries.entries(ProviderPriorities.entries(service, settings)).map { it.id to it.pluginIds } +
            (CALLS_ENTRY to setOf("call")) +
            (BriefPlugin.ITEM_KEY to setOf(BriefPlugin.ITEM_KEY))
        val launcherModes = HashMap<String, String>()
        val rotationModes = HashMap<String, String>()
        val lockModes = HashMap<String, String>()
        val chipOverrides = HashMap<String, Boolean>()
        entries.forEach { (entryId, groups) ->
            val launcher = settings.getIslandLauncherMode(entryId)
            val rotation = settings.getIslandRotationMode(entryId)
            val lock = settings.getIslandLockMode(entryId)
            val chip = settings.getIslandChipOverride(entryId) ?: if (entryId == CALLS_ENTRY) settings.getIslandChipOverride("call") else null
            groups.forEach { group ->
                if (launcher != SettingsRepository.ISLAND_LAUNCHER_DEFAULT) launcherModes[group] = launcher
                if (rotation != SettingsRepository.ISLAND_ROTATION_DEFAULT) rotationModes[group] = rotation
                if (lock != SettingsRepository.ISLAND_LOCK_ALWAYS) lockModes[group] = lock
                if (chip != null) chipOverrides[group] = chip
            }
        }
        val bubbledGroups = entries.filter { (entryId, _) ->
            settings.isIslandShowInBubble(if (entryId == CALLS_ENTRY) "call" else entryId)
        }
            .flatMapTo(HashSet()) { (_, groups) ->
                groups.filter { it in IslandChips.bubbleable || IslandPriorityEntries.isProvider(it) }
            }
        controller.setBubbledSources(playgroundSnapshot?.bubbles ?: bubbledGroups)
        val briefOnly = if (settings.isIslandBriefEnabled()) {
            entries.filter { (entryId, _) -> settings.isIslandBriefOnly(entryId) }.flatMapTo(HashSet()) { it.second }
        } else {
            HashSet()
        }
        controller.setBriefOnlySources(briefOnly)
        val keyguardLocked = keyguardManager?.isKeyguardLocked == true
        syncNotificationEdge()
        controller.setVisibilityRules(
            onLauncher, isLandscape, launcherModes, rotationModes, chipOverrides,
            locked = isScreenOff || keyguardLocked,
            lockModes = lockModes,
            deviceLocked = keyguardLocked && keyguardManager?.isDeviceLocked != false,
        )
        mainHandler.removeCallbacks(lockPoll)
        if (running && keyguardLocked && !isScreenOff && SettingsRepository.ISLAND_LOCK_UNLOCKED_KEYGUARD in lockModes.values) {
            mainHandler.postDelayed(lockPoll, LOCK_POLL_MS)
        }
    }


    private fun applyUpdateOnly() {
        controller.setUpdateOnly(emptySet(), ProviderTrustStore(settings).showOnUpdate(), settings.getIslandPeekDurationMs())
    }

    private fun refreshNotificationView() {
        if (!running) return
        val focused = controller.state.value.focused
        val source = focused?.sourcePackage
        val wasHidden = focused?.key == NotificationsPlugin.ITEM_KEY && source != null &&
            (notifications.presentationForPublished(source) ?: presentation(notifications.id, source)) == Presentation.HIDDEN
        notifications.onDisplayContextChanged()
        if (wasHidden) {
            controller.collapseImmediately()
        }
        // The flow collector runs later. Publish the replacement before recalculating other sources.
        val items = notifications.items.value
        if (latestItems[notifications.id] !== items) publishItems(notifications.id, items)
    }

    fun updateConsciousGateState() {
        mainHandler.post { plugins.filterIsInstance<ConsciousGatePlugin>().forEach { it.refresh() } }
    }

    private var pendingFullscreen = false
    private val applyFullscreen = Runnable {
        // Edge-to-edge apps can fill the display even with a visible status bar.
        if (pendingFullscreen && barVisible()) pendingFullscreen = false
        if (isFullscreenApp == pendingFullscreen) return@Runnable
        isFullscreenApp = pendingFullscreen
        refreshRules()
        // The listener already owns the notification snapshot. Unhide it in this frame
        // without rebuilding geometry or requesting fresh data from every plugin.
        if (!isFullscreenApp && running && !hiding && settings.isIslandEnabled()) {
            applySuppression()
        } else {
            updateState()
        }
    }

    fun setFullscreen(fullscreen: Boolean) {
        mainHandler.post {
            if (pendingFullscreen == fullscreen) return@post
            pendingFullscreen = fullscreen
            mainHandler.removeCallbacks(applyFullscreen)
            when {
                isFullscreenApp == fullscreen -> Unit
                !fullscreen -> applyFullscreen.run()
                else -> mainHandler.postDelayed(applyFullscreen, SETTLE_MS)
            }
        }
    }

    private var pendingShadeExpanded = false
    private val applyShadeExpanded = Runnable {
        if (isShadeExpanded == pendingShadeExpanded) return@Runnable
        isShadeExpanded = pendingShadeExpanded
        if (running) applySuppression()
    }

    fun setShadeExpanded(expanded: Boolean) {
        mainHandler.post {
            if (pendingShadeExpanded == expanded) return@post
            pendingShadeExpanded = expanded
            mainHandler.removeCallbacks(applyShadeExpanded)
            when {
                isShadeExpanded == expanded -> Unit
                expanded -> applyShadeExpanded.run()
                else -> mainHandler.postDelayed(applyShadeExpanded, SETTLE_MS)
            }
        }
    }

    fun onConfigurationChanged() {
        notificationEdge.invalidateDisplayGeometry()
        colorRevision++
        defaults = persistentSettings.islandHiding()
        val landscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (landscape != isLandscape) {
            notifications.endReading()
            closePanelOnContextChange()
            isLandscape = landscape
            statusBarWindowVisible = false
            refreshRules()
            applyVisibilityRules()
            updateState()
            syncGestureHitbox()
        } else if (running) {
            applyConfig()
            syncNotificationEdge()
        }
        if (running && !hiding && !isWindowSuppressed && !compatibilityBlocked()) {
            windowHost.revalidate(resetAttempts = true)
        }
    }

    /** Compatibility is a hard detach, not an ordinary animated hide. */
    fun setCompatibilityPaused(paused: Boolean) {
        if (compatibilityPaused == paused) return
        compatibilityPaused = paused
        if (paused) {
            pendingStop?.let(mainHandler::removeCallbacks)
            pendingStop = null
            hiding = false
            mainHandler.removeCallbacks(attachRetry)
            mainHandler.removeCallbacks(refreshState)
            updatePending.set(false)
            IslandShade.onOpenChanged = null
            IslandShade.close()
            shadeWindow.dismiss()
            notificationEdge.remove()
            windowHost.detach()
            stop()
            controller.collapseImmediately()
        } else {
            // Recreate from each plugin's current state, not queued requests or a prior popup.
            updateState()
        }
    }

    fun restart() {
        mainHandler.post {
            stop()
            updateState()
        }
    }

    fun onDestroy() {
        destroyed = true
        mainHandler.removeCallbacks(refreshState)
        updatePending.set(false)
        mainHandler.removeCallbacks(attachRetry)
        mainHandler.removeCallbacks(applyFullscreen)
        mainHandler.removeCallbacks(applyShadeExpanded)
        mainHandler.removeCallbacks(lockPoll)
        settings.unregisterOnSharedPreferenceChangeListener(this)
        stopThermalMonitor?.invoke()
        stopThermalMonitor = null
        try {
            service.unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
        }
        try {
            service.unregisterReceiver(powerSaveReceiver)
        } catch (_: Exception) {
        }
        stop()
        RemoteBriefCards.setVisibility { true }
    }

    private var attachRetries = 0
    private val attachRetry = Runnable {
        if (!running && settings.isIslandEnabled()) updateState()
    }

    private fun scheduleAttachRetry() {
        if (attachRetries >= MAX_ATTACH_RETRIES) {
            attachRetries = 0
            return
        }
        attachRetries++
        mainHandler.removeCallbacks(attachRetry)
        mainHandler.postDelayed(attachRetry, ATTACH_RETRY_BASE_MS * attachRetries)
    }

    private val animationScaleObserver = object : android.database.ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = syncSystemAnimationScale()
    }

    private fun syncSystemAnimationScale() {
        IslandMotion.systemScale = Settings.Global.getFloat(service.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f).coerceIn(0.1f, 10f)
    }

    private fun start() {
        if (compatibilityBlocked()) return
        pendingStop?.let {
            mainHandler.removeCallbacks(it)
            pendingStop = null
            hiding = false
            applySuppression()
        }
        if (running) return
        running = true
        lifecycleTracker.reset()
        IslandShade.gestures = NotificationGestures.load(settings)
        service.contentResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, animationScaleObserver)
        revealing = true
        controller.setSuppressed(true)
        applyVisibilityRules()
        applyUpdateOnly()
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = newScope
        newScope.launch {
            controller.state
                .map { Triple(it.stage, it.focusedKey, it.arrangement.visibleItems) }
                .distinctUntilChanged()
                .collect { pokeStillness() }
        }
        applyConfig()
        val geo = geometry ?: return
        windowHost.onSurfaceTouch = ::onSurfaceTouch
        windowHost.onOutsideTouch = ::onOutsideTouch
        windowHost.onInteractiveBoundsChanged = ::syncNotificationEdge
        windowHost.onStatusBarInsetsChanged = ::onStatusBarChanged
        windowHost.canOpenNotificationEdge = ::canUseNotificationEdge
        windowHost.requiresLongNotificationPull = ::requiresLongNotificationPull
        windowHost.hiddenTouch = hiddenGestures::onTouch
        IslandShade.onOpenChanged = { open ->
            if (!open) {
                if (!manualPanelAvailable() || IslandShade.quick && !quickPanelMotionEnabled()) {
                    shadeWindow.dismiss()
                } else {
                    shadeWindow.setInteractive(false)
                }
            }
            syncNotificationEdge()
            if (open) showShade() else if (isWindowSuppressed) updateState()
        }
        val attached = windowHost.attach(geo) {
            val state by controller.state.collectAsState()
            // Real and sample items intentionally share keys. Never reuse their gestures,
            // retained exit layers or expansion callbacks across a session boundary.
            key(state.playgroundSession) {
                val actions = remember { actionsFor(state.playgroundSession) }
                IslandThemed { layoutSpec ->
                    val ring by showRing.collectAsState()
                    IslandRoot(
                        state, layoutSpec, actions, windowHost::onTargetBoundsChanged,
                        registerCollapseAnimator = { controller.collapseAnimator = it },
                        showCameraRing = ring,
                        cameraGeometry = geometry,
                    )
                }
            }
        }
        // Fails until the accessibility service is connected; onServiceConnected calls updateState() again.
        if (!attached) {
            running = false
            mainHandler.removeCallbacks(lockPoll)
            clearWidthTracking()
            IslandShade.onOpenChanged = null
            notificationEdge.remove()
            revealing = false
            runCatching { service.contentResolver.unregisterContentObserver(animationScaleObserver) }
            newScope.cancel()
            scope = null
            scheduleAttachRetry()
            return
        }
        attachRetries = 0
        mainHandler.postDelayed(endReveal, REVEAL_DELAY_MS)
        latestItems.clear()
        userPriorities = resolvePriorities()
        NextAlarm.onForegroundChanged(foregroundPackage)
        newScope.launch {
            com.sameerasw.essentials.utils.ShizukuServiceDump.accessChanges.collect {
                NextAlarm.requestRefresh()
                flashlight.refresh()
            }
        }
        plugins.forEach { plugin ->
            fun syncItems(items: List<IslandItem>) {
                if (latestItems[plugin.id] !== items) publishItems(plugin.id, items)
            }
            val context = IslandPluginContext(
                service = service,
                settings = persistentSettings,
                scope = newScope,
                mainHandler = mainHandler,
                request = request@ { request ->
                    if (playgroundActive || playgroundItemsActive) return@request
                    val generation = IslandPlayground.generation
                    val notificationSource = if (plugin === notifications) plugin.items.value.firstOrNull()?.sourcePackage else null
                    val currentItem = (plugin as? NeslandCardsPlugin)?.guardFor(request)
                    mainHandler.post {
                        if (notificationSource != null && request !is PluginRequest.Collapse &&
                            plugin.items.value.firstOrNull()?.sourcePackage != notificationSource
                        ) return@post
                        if (scope !== newScope || !running || compatibilityBlocked() || playgroundActive) return@post
                        if (IslandPlayground.generation != generation || currentItem?.invoke() == false) return@post
                        // A request can arrive before the item flow collector has run.
                        syncItems(plugin.items.value)
                        if (request is PluginRequest.ProviderArrival) {
                            if (plugin === remoteProviders && plugin.items.value.any { it === request.item }) {
                                providerArrivalRequest(request.item)?.let(controller::handle)
                            }
                        } else controller.handle(request)
                    }
                },
                isContentSuppressed = { playgroundActive || playgroundItemsActive || isContentSuppressed },
                currentStage = { if (playgroundItemsActive) IslandStage.Hidden else controller.state.value.stage },
                focusedKey = { if (playgroundItemsActive) null else controller.state.value.focusedKey },
                isRevealing = { revealing },
                keepAlive = {
                    val generation = IslandPlayground.generation
                    if (!playgroundActive && !playgroundItemsActive) mainHandler.post {
                        if (generation != IslandPlayground.generation) return@post
                        if (scope === newScope && running && !compatibilityBlocked() && !playgroundActive) controller.onUserInteraction()
                    }
                },
                presentationCommand = { command ->
                    if (android.os.Looper.myLooper() != mainHandler.looper || scope !== newScope ||
                        !running || playgroundActive || revealing || hiding || isScreenOff || isContentSuppressed ||
                        isShadeExpanded || IslandShade.isOpen || keyguardManager?.isKeyguardLocked != false ||
                        settings.getIslandPreviewStage() != SettingsRepository.ISLAND_PREVIEW_STAGE_AUTO
                    ) com.sameerasw.essentials.island.model.IslandPresentationResult.BLOCKED
                    else controller.applyPresentationCommand(command)
                },
            )
            plugin.start(context)
            newScope.launch { plugin.items.collect { syncItems(it) } }
        }
        newScope.launch {
            controller.state
                .map { it.stage to complicationCount(it) }
                .distinctUntilChanged()
                .collect { syncStatusBar() }
        }
        newScope.launch {
            controller.state
                .map { it.stage to it.focusedKey }
                .distinctUntilChanged()
                .collect { (stage, key) ->
                    if (notifications.touchPaused && (key != NotificationsPlugin.ITEM_KEY ||
                            (stage != IslandStage.Line && stage != IslandStage.Expanded))) {
                        onSurfaceTouch(false)
                    }
                    if (!playgroundActive) plugins.forEach { it.onFocusChanged(stage, key) }
                }
        }
        controller.onAutoExpand = { autoExpandedAt = SystemClock.uptimeMillis() }
        controller.onManualExpand = { key -> if (!playgroundActive && key == NotificationsPlugin.ITEM_KEY) notifications.beginManualExpansion() }
        newScope.launch {
            IslandPlayground.revision.collect { refreshPlayground() }
        }
        newScope.launch { IslandPreviewRequests.queue.collect { showQueuePreview() } }
        newScope.launch { IslandPreviewRequests.notificationEdge.collect { if (!playgroundActive) notificationEdge.showPreview() } }
        if (settings.isIslandSuppressSystemHeadsUpEnabled()) settings.applyHeadsUpSuppression(true)
        applyPreviewStage()
    }

    // A renderer notification may represent a draft, an applied selection or an
    // external edit hidden by that draft. Reconcile only the affected live owners on exit.
    private val deferredRenderKeys = mutableSetOf<String>()
    private var renderedSession: Long? = null
    private val playgroundItemsActive get() = renderedSession != null
    private var playgroundSnapshot: PlaygroundItems.Snapshot? = null
    private var playgroundSession: PlaygroundItems.Session? = null
    private var playgroundTicker: Job? = null

    private val sampleChange = Runnable { updatePlaygroundSamples() }
    private val draftLayoutChange = Runnable {
        if (running && renderedSession != null && renderedSession == IslandPlayground.sessionId && !compatibilityBlocked()) {
            applyConfig()
        }
    }

    private fun closePlaygroundSamples() {
        mainHandler.removeCallbacks(draftLayoutChange)
        mainHandler.removeCallbacks(sampleChange)
        playgroundTicker?.cancel()
        playgroundTicker = null
        playgroundSession?.close()
        playgroundSession = null
        playgroundSnapshot = null
    }

    private fun updatePlaygroundSamples() {
        val token = renderedSession ?: return
        if (IslandPlayground.sessionId != token || compatibilityBlocked()) return
        val session = playgroundSession ?: return
        val snapshot = playgroundSnapshot ?: return
        controller.setPlaygroundItems(token, session.items(snapshot))
        playgroundTicker?.cancel()
        if (isContentSuppressed || isScreenOff) return
        val firstDelay = session.nextTickDelay(snapshot) ?: return
        playgroundTicker = scope?.launch {
            var next = firstDelay
            while (isActive) {
                delay(next)
                if (playgroundSession !== session || IslandPlayground.sessionId != token || compatibilityBlocked() ||
                    isContentSuppressed || isScreenOff
                ) break
                controller.setPlaygroundItems(token, session.items(snapshot))
                next = session.nextTickDelay(snapshot) ?: break
            }
        }
    }

    private val playgroundActive: Boolean get() = IslandPlayground.active.value

    private fun refreshPlayground() {
        if (!running || compatibilityBlocked()) return
        val token = IslandPlayground.sessionId
        if (token != renderedSession) {
            closePlaygroundSamples()
            mainHandler.removeCallbacks(holdTick)
            mainHandler.removeCallbacks(endQueuePreview)
            if (token == null) {
                // Restore configuration first. Publish the current live set once, with
                // lifecycle delivery still muted until the baseline is complete.
                defaults = persistentSettings.islandHiding()
                applyConfig()
                applyVisibilityRules()
                applyUpdateOnly()
                controller.setPlayground(null)
                if (!settings.isIslandDismissibleEnabled()) controller.restoreIsland()
                renderedSession = null
                applySuppression()
                if (SettingsRepository.KEY_ISLAND_EXPANDED_TIMEOUT_MS in deferredRenderKeys) notifications.onTimingChanged()
                plugins.forEach { plugin ->
                    if (plugin.settingKeys.any(deferredRenderKeys::contains)) plugin.refresh()
                }
                deferredRenderKeys.clear()
                // Seed the real stage and unchanged owners silently. Otherwise the first
                // real expansion or activity stop would be consumed as the initial value.
                lifecycleTracker.reset()
                latestItems.forEach { (id, items) -> lifecycleTracker.activity(id, items.isNotEmpty()) { false } }
                val state = controller.state.value
                lifecycleTracker.stage(state.stage, canEmitLifecycleEvent())
                reportLiveState(state)
                syncStatusBar()
                if (settings.getIslandPreviewStage() != SettingsRepository.ISLAND_PREVIEW_STAGE_AUTO) applyPreviewStage()
                syncNotificationEdge()
                return
            }
            renderedSession = token
            lifecycleTracker.reset()
            onSurfaceTouch(false)
            closePanelOnContextChange()
            controller.setPlayground(token)
            controller.setItems(PREVIEW_SOURCE, emptyList())
            controller.setItems(QUEUE_PREVIEW_SOURCE, emptyList())
            applySuppression()
            applyConfig()
            syncNotificationEdge()
            playgroundSession = PlaygroundItems.Session(
                service, SettingsRepository.islandEditor(service),
                allowedInBrief = controller::allowedInSampleBrief,
                onChange = {
                    mainHandler.removeCallbacks(sampleChange)
                    mainHandler.post(sampleChange)
                },
                onExpand = { key ->
                    if (IslandPlayground.sessionId == token && renderedSession == token) controller.expand(key, manual = true)
                },
            )
        }
        if (token == null) return
        val playgroundSettings = playgroundSession?.settings ?: return
        val snapshot = PlaygroundItems.snapshot(playgroundSettings)
        val reveal = IslandPlayground.takeReveal()
        if (reveal != null) {
            controller.restoreIsland()
            playgroundSession?.restart(reveal)
        }
        if (playgroundSnapshot != snapshot || reveal != null) {
            playgroundSnapshot = snapshot
            updatePlaygroundSamples()
            controller.setBubbledSources(snapshot.bubbles)
        }
        if (reveal != null) {
            val group = com.sameerasw.essentials.island.model.islandSourceGroup(reveal)
            val requested = PlaygroundItems.itemKey(reveal)
            val key = requested.takeIf { it in controller.state.value.items }
                ?: controller.state.value.items.values.firstOrNull { it.priorityGroup == group }?.key
            if (key != null) {
                val item = controller.state.value.items[key]
                controller.collapseImmediately()
                val callMode = if (reveal == "calls") playgroundSettings.getString(
                    SettingsRepository.KEY_ISLAND_CALL_SHOW_MODE, SettingsRepository.ISLAND_CALL_SHOW_PEEK,
                ) else null
                val sticky = reveal == "calls" && playgroundSettings.getBoolean(SettingsRepository.KEY_ISLAND_CALL_STICKY, false)
                when {
                    callMode == SettingsRepository.ISLAND_CALL_SHOW_COMPACT -> Unit
                    callMode == SettingsRepository.ISLAND_CALL_SHOW_EXPANDED -> controller.expand(key, sticky = sticky, manual = true)
                    playgroundSettings.isIslandLineStageEnabled() && item?.line != null ->
                        controller.peek(key, playgroundSettings.getIslandPeekDurationMs(), sticky = sticky, force = true)
                    item?.expanded != null -> controller.expand(key, sticky = sticky, manual = true)
                }
            }
        }
        val preview = playgroundSettings.getIslandPreviewStage()
        controller.holdFocus = preview != SettingsRepository.ISLAND_PREVIEW_STAGE_AUTO
        val target = controller.state.value.items.values.firstOrNull { it.expanded != null }
        if (target != null && controller.state.value.focusedKey == null) {
            when (preview) {
                SettingsRepository.ISLAND_PREVIEW_STAGE_PEEK -> controller.peek(target.key, 0L, force = true)
                SettingsRepository.ISLAND_PREVIEW_STAGE_EXPANDED -> controller.expand(target.key)
            }
        }
    }

    private val endQueuePreview = Runnable {
        controller.holdFocus = settings.getIslandPreviewStage() != SettingsRepository.ISLAND_PREVIEW_STAGE_AUTO
        controller.setItems(QUEUE_PREVIEW_SOURCE, emptyList())
    }

    private fun showQueuePreview() {
        if (compatibilityBlocked() || playgroundActive) return
        mainHandler.post {
            if (!running || playgroundActive || playgroundItemsActive || compatibilityBlocked()) return@post
            mainHandler.removeCallbacks(endQueuePreview)
            val minimal = settings.isIslandLineStageEnabled() &&
                settings.getIslandNotifPeekStyle() == SettingsRepository.ISLAND_NOTIF_PEEK_STYLE_MINIMAL
            val layout = when {
                !minimal -> QueuePreviewLayout.Peek
                !settings.isIslandSecondaryBubbleEnabled() -> QueuePreviewLayout.MinimalInline
                else -> QueuePreviewLayout.MinimalStack
            }
            controller.holdFocus = layout == QueuePreviewLayout.Peek
            controller.setItems(
                QUEUE_PREVIEW_SOURCE,
                listOf(
                    queuePreviewItem(
                        service.getString(R.string.island_preview_sample_title),
                        service.getString(R.string.island_preview_sample_text),
                        layout,
                    ),
                ),
            )
            val state = controller.state.value
            if (layout == QueuePreviewLayout.Peek) {
                if (state.focusedKey != QUEUE_PREVIEW_KEY || state.stage != IslandStage.Line) {
                    controller.collapseImmediately()
                    controller.peek(QUEUE_PREVIEW_KEY, 0L, force = true)
                }
            } else if (state.focusedKey == QUEUE_PREVIEW_KEY) {
                controller.collapseImmediately()
            }
            mainHandler.postDelayed(endQueuePreview, QUEUE_PREVIEW_HOLD_MS)
        }
    }

    private fun applyPreviewRing() {
        showRing.value = settings.isIslandPreviewRingEnabled()
    }

    private fun applyPreviewStage() {
        if (compatibilityBlocked()) return
        if (playgroundActive) {
            controller.collapseImmediately()
            refreshPlayground()
            return
        }
        if (settings.getIslandPreviewStage() != SettingsRepository.ISLAND_PREVIEW_STAGE_AUTO) controller.restoreIsland()
        mainHandler.post {
            if (!running || compatibilityBlocked() || playgroundActive || playgroundItemsActive) return@post
            val stage = settings.getIslandPreviewStage()
            val locked = stage != SettingsRepository.ISLAND_PREVIEW_STAGE_AUTO
            controller.holdFocus = locked
            controller.setItems(PREVIEW_SOURCE, if (locked) listOf(previewItem()) else emptyList())
            controller.collapseImmediately()
            when (stage) {
                SettingsRepository.ISLAND_PREVIEW_STAGE_PEEK -> controller.peek(PREVIEW_KEY, 0L, force = true)
                SettingsRepository.ISLAND_PREVIEW_STAGE_EXPANDED -> {
                    val hasBrief = controller.state.value.items[BriefPlugin.ITEM_KEY]?.expanded != null
                    controller.expand(if (hasBrief) BriefPlugin.ITEM_KEY else PREVIEW_KEY)
                }
            }
        }
    }

    private fun previewItem() = IslandItem(
        key = PREVIEW_KEY,
        priority = IslandPriority.NOTIFICATION,
        placement = CompactPlacement.Dynamic,
        compact = listOf(CompactCell("preview.icon") { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 18.dp) }),
        line = LineContent(
            icon = { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 24.dp) },
            start = service.getString(R.string.island_preview_sample_title),
            end = service.getString(R.string.island_preview_sample_text),
        ),
        expanded = ExpandedContent { scope ->
            Column(
                Modifier
                    .padding(scope.spec.expandedOutset)
                    .padding(horizontal = 20.dp)
                    .padding(top = scope.spec.expandedTopPadding + scope.spec.compactHeight, bottom = scope.spec.expandedBottomPadding),
            ) {
                TranslatableText(R.string.island_preview_sample_title, style = MaterialTheme.typography.titleMedium)
                TranslatableText(R.string.island_preview_sample_text, style = MaterialTheme.typography.bodyMedium)
            }
        },
        compactVisible = false,
    )

    private enum class QueuePreviewLayout { Peek, MinimalInline, MinimalStack }

    private fun queuePreviewItem(title: String, text: String, layout: QueuePreviewLayout): IslandItem {
        fun icon(key: String, current: Boolean = false) = StackIcon(key, current = current) { size ->
            IslandIcon(R.drawable.rounded_notifications_unread_24, size = size * 0.7f)
        }
        val waiting = listOf(icon("$QUEUE_PREVIEW_KEY.1"), icon("$QUEUE_PREVIEW_KEY.2"))
        val iconCell = CompactCell("preview.queue.icon") { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 18.dp) }
        val queueCell = CompactCell("preview.queue.stack") {
            IslandStackOverlap(waiting, 22.dp)
        }
        return IslandItem(
            key = QUEUE_PREVIEW_KEY,
            priority = IslandPriority.NOTIFICATION,
            placement = CompactPlacement.Dynamic,
            compact = if (layout == QueuePreviewLayout.MinimalInline) listOf(queueCell, iconCell) else listOf(iconCell),
            line = LineContent(
                icon = { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 24.dp) },
                start = title,
                end = text,
            ),
            compactVisible = layout != QueuePreviewLayout.Peek,
            sideBubble = if (layout == QueuePreviewLayout.MinimalStack) {
                SideBubble(priority = SideBubblePriority.NOTIFICATION, onOpen = {}, icons = waiting)
            } else {
                null
            },
            stack = listOf(icon(QUEUE_PREVIEW_KEY, current = true)) + waiting,
            queued = waiting,
        )
    }

    private var revealing = false
    private var hiding = false
    private var pendingStop: Runnable? = null
    private val endReveal = Runnable {
        revealing = false
        applySuppression()
        if (!isContentSuppressed && !hiding && !playgroundActive && !playgroundItemsActive) {
            notifications.onSuppressionChanged(false)
        }
    }

    private fun stop(animate: Boolean = false) {
        if (playgroundActive) IslandPlayground.stop()
        deferredRenderKeys.clear()
        if (playgroundItemsActive) {
            closePlaygroundSamples()
            controller.setSuppressed(true)
            controller.setPlayground(null)
            renderedSession = null
        }
        mainHandler.removeCallbacks(applyForegroundPackage)
        pendingPackage = null
        if (!running) return
        if (animate) {
            if (pendingStop != null) return
            hiding = true
            applySuppression()
            val task = Runnable {
                pendingStop = null
                hiding = false
                stop()
            }
            pendingStop = task
            mainHandler.postDelayed(task, IslandMotion.HIDE_BUBBLE_MS + IslandMotion.SQUASH_MS + HIDE_SETTLE_MS)
            return
        }
        mainHandler.removeCallbacks(endReveal)
        mainHandler.removeCallbacks(stillRunnable)
        IslandStillness.set(false)
        revealing = false
        runCatching { service.contentResolver.unregisterContentObserver(animationScaleObserver) }
        running = false
        mainHandler.removeCallbacks(lockPoll)
        mainHandler.removeCallbacks(holdTick)
        lastContentSuppressed = false
        lifecycleTracker.reset()
        notificationEdge.remove()
        if (notifications.touchPaused) controller.setUserHold(false)
        controller.holdFocus = false
        controller.setItems(PREVIEW_SOURCE, emptyList())
        mainHandler.removeCallbacks(endQueuePreview)
        controller.setItems(QUEUE_PREVIEW_SOURCE, emptyList())
        plugins.forEach {
            it.stop()
            controller.setItems(it.id, emptyList())
        }
        scope?.cancel()
        scope = null
        latestItems.clear()
        controller.setUserHold(false)
        clearWidthTracking()
        windowHost.detach()
        IslandShade.onOpenChanged = null
        shadeWindow.dismiss()
        reportVisibility(false)
        reportCameraOccupied(false)
        IslandStatusBarHider.restore(service)
        if (settings.isIslandSuppressSystemHeadsUpEnabled()) settings.applyHeadsUpSuppression(false)
    }

    @Composable
    private fun IslandThemed(darkTheme: Boolean = true, content: @Composable (IslandLayoutSpec) -> Unit) {
        val layoutSpec by spec.collectAsState()
        val revision = colorRevision
        val colors =
            remember(revision, darkTheme) {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                        if (darkTheme) dynamicDarkColorScheme(service) else dynamicLightColorScheme(service)
                    darkTheme -> darkColorScheme()
                    else -> lightColorScheme()
                }
            }
        MaterialTheme(colorScheme = colors, typography = islandTypography()) {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, base.fontScale * layoutSpec.fontScale),
            ) {
                content(layoutSpec)
            }
        }
    }

    private val quickPanelItem = quickNotificationPanelItem(ExpandedContent { notifications.QuickPanel(it) })

    private fun showShade() {
        if (compatibilityBlocked()) { IslandShade.close(); shadeWindow.dismiss(); return }
        val layout = spec.value
        val windowTop = layout.surfaceTop
        val topPx = (windowTop.value * service.resources.displayMetrics.density).roundToInt()
        val darkTheme = when (settings.getIslandShadeTheme()) {
            SettingsRepository.ISLAND_SHADE_THEME_LIGHT -> false
            SettingsRepository.ISLAND_SHADE_THEME_AUTO ->
                (service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            else -> true
        }
        // An exiting shade still owns its old composition and gesture state.
        shadeWindow.dismiss()
        if (IslandShade.quick) {
            val panelSpec = layout.copy(cameraAnchor = CameraAnchor.Center, cameraPresence = 0f)
            val compactWidth = shadeAnchor().width.roundToInt()
            shadeWindow.show(topPx, quick = true) {
                IslandThemed {
                    val scrim: @Composable (() -> Float) -> Unit = { opacity ->
                        Box(
                            Modifier.fillMaxSize().drawBehind { drawRect(Color.Black, alpha = 0.32f * opacity()) }
                                .clickable(
                                    interactionSource = null,
                                    indication = null,
                                    enabled = IslandShade.isOpen,
                                    onClickLabel = stringResource(R.string.action_collapse),
                                    onClick = IslandShade::close,
                                ),
                        )
                    }
                    val panel: @Composable () -> Unit = {
                        ExpandedHost(
                            quickPanelItem, panelSpec,
                            onCollapse = IslandShade::close,
                            onDismiss = IslandShade::close,
                            onOpen = {},
                        )
                    }
                    if (quickPanelMotionEnabled()) {
                        QuickPanelMotion(IslandShade.isOpen, panelSpec, compactWidth, shadeWindow::dismissWhenClosed, scrim, panel)
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            scrim { 1f }
                            Box(
                                Modifier.padding(horizontal = 8.dp)
                                    .clip(RoundedCornerShape(panelSpec.expandedCorner)).background(Color.Black),
                            ) { panel() }
                        }
                    }
                }
            }
        } else {
            shadeWindow.show(topPx) {
                IslandThemed(darkTheme = darkTheme) { layoutSpec ->
                    IslandShadeLayer(layoutSpec, windowTop, ::shadeAnchor, onExited = shadeWindow::dismissWhenClosed)
                }
            }
        }
    }

    private fun shadeAnchor(): androidx.compose.ui.geometry.Rect {
        val geo = geometry ?: return androidx.compose.ui.geometry.Rect.Zero
        val state = controller.state.value
        val shown = state.stage != IslandStage.Hidden && !(state.stage == IslandStage.Compact && state.arrangement.visibleItems.isEmpty())
        val surface = IslandSurfaceBridge.bounds
        if (shown && surface != null && surface.width() > 0f) {
            val offsetX = islandDrawViewport(geo).left
            return androidx.compose.ui.geometry.Rect(surface.left + offsetX, surface.top, surface.right + offsetX, surface.bottom)
        }
        val radius = geo.diameter / 2f
        val centerY = geo.surfaceTop + geo.compactHeight / 2f
        return androidx.compose.ui.geometry.Rect(geo.centerX - radius, centerY - radius, geo.centerX + radius, centerY + radius)
    }

    private fun applyConfig() {
        val powerSaving = service.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        val geo = CameraGeometryResolver.resolve(service, wm, settings)
        geometry = geo
        val density = service.resources.displayMetrics.density
        syncSystemAnimationScale()
        val layout = settings.islandLayoutSpec(IslandLayoutEnvironment(geo, density, isLandscape, powerSaving, thermalReduction))
        spec.value = layout
        val lineWidth = layout.lineWidth.value
        windowHost.maxWidthPx = (maxOf(lineWidth, layout.expandedWidth.value * layout.expandedScale) * density).toInt()
        windowHost.updateGeometry(geo)
        controller.lineStageEnabled = settings.isIslandLineStageEnabled()
        controller.inlinePeekEnabled = settings.isIslandInlinePeekEnabled()
        controller.maxCells = settings.getIslandMaxItems() * 2
        compactMaxWidthPx = (lineWidth * density).toInt()
        applyStatusBarAwareWidth()
        controller.balanceCompact = settings.isIslandBalanceCompactEnabled()
        controller.persistentOrder = settings.isIslandPersistentOrderEnabled()
        controller.chipsEnabled = settings.getBoolean(SettingsRepository.KEY_ISLAND_CHIPS, false)
        controller.secondaryBubbleEnabled = settings.isIslandSecondaryBubbleEnabled()
        controller.secondaryBubbleMax = settings.getIslandNotifHubIcons()
        controller.wideMediaBubble = settings.isIslandMediaBubbleWideEnabled()
        controller.expandedBubbles = settings.isIslandLiveUpdatesExpandedEnabled()
        controller.bubbleOnRight = settings.getIslandSecondaryBubbleSide() == SettingsRepository.ISLAND_CAMERA_POSITION_RIGHT
        controller.splitBubbles = settings.isIslandSecondaryBubbleSplitEnabled()
        controller.liveByPriority = settings.getIslandLiveOrder() == SettingsRepository.ISLAND_LIVE_ORDER_PRIORITY
        controller.swipeSwitch = settings.isIslandSwipeSwitchBubblesEnabled()
        controller.relayout()
        controller.expandedTimeoutMs = settings.getIslandExpandedTimeoutMs()
        controller.managesOwnTimeout = { !playgroundActive && it == NotificationsPlugin.ITEM_KEY && notifications.ownsExpandedTimeout }
        controller.keepExpanded = {
            (it == MediaPlugin.ITEM_KEY && settings.isIslandMediaKeepExpandedEnabled()) ||
                (it == BriefPlugin.ITEM_KEY && settings.getBoolean(SettingsRepository.KEY_ISLAND_BRIEF_KEEP_EXPANDED, false)) ||
                controller.holdsExpanded(it)
        }
        applyPreviewRing()
    }

    private var statusBarEdges: StatusBarLayoutUtil.Edges? = null
    private var pendingStatusBarEdges: StatusBarLayoutUtil.Edges? = null

    private fun StatusBarLayoutUtil.Edges?.closeTo(other: StatusBarLayoutUtil.Edges?): Boolean {
        if (this == null || other == null) return this == other
        val tolerance = (STATUS_BAR_TOLERANCE_DP * service.resources.displayMetrics.density).toInt()
        fun near(a: Int?, b: Int?) = if (a == null || b == null) a == b else abs(a - b) <= tolerance
        return near(startContentEnd, other.startContentEnd) && near(endContentStart, other.endContentStart)
    }

    private var statusBarPollJob: Job? = null

    private fun clearWidthTracking() {
        mainHandler.removeCallbacks(widthRelayout)
        CompactCellWidths.onChange = null
        controller.compactCellWidth = { 1f }
        controller.compactBubbleWidth = { cells, _ -> cells.toFloat() }
        CompactSideLimits.set(Int.MAX_VALUE, Int.MAX_VALUE)
        statusBarPollJob?.cancel()
        statusBarPollJob = null
        pendingStatusBarEdges = null
        statusBarEdges = null
    }

    private fun syncStatusBarPoll(suppressed: Boolean) {
        if (!running || isScreenOff || hiding || suppressed || !settings.isIslandStatusBarAwareWidthEnabled()) {
            statusBarPollJob?.cancel()
            statusBarPollJob = null
            pendingStatusBarEdges = null
            return
        }
        if (statusBarPollJob?.isActive == true) return
        StatusBarLayoutUtil.ensureFlags(service)
        statusBarPollJob = scope?.launch {
            while (isActive) {
                pollStatusBar()
                delay(STATUS_BAR_POLL_MS)
            }
        }
    }

    private suspend fun pollStatusBar() {
        if (compatibilityBlocked()) return
        val stage = controller.state.value.stage
        if (stage != IslandStage.Compact && stage != IslandStage.Hidden) return
        val ignoreNotifications = settings.isIslandStatusBarIgnoreNotificationsEnabled()
        val edges = withContext(Dispatchers.IO) { StatusBarLayoutUtil.edges(service, ignoreNotifications) }
        if (compatibilityBlocked()) return
        val stable = edges.closeTo(pendingStatusBarEdges)
        pendingStatusBarEdges = edges
        if (stable && !edges.closeTo(statusBarEdges)) {
            statusBarEdges = edges
            controller.relayout()
            publishSideLimits()
        }
    }

    private fun applyStatusBarAwareWidth() {
        syncStatusBarPoll(isContentSuppressed)
        controller.compactFits = ::fitsCompactWidth
        controller.compactCellWidth = ::compactCellUnits
        controller.compactBubbleWidth = { cells, split ->
            val extent = if (split) CompactCellWidths.splitBubbleExtent else CompactCellWidths.bubbleExtent
            maxOf(cells.toFloat(), ((extent / compactCellUnitPx().coerceAtLeast(1f)) * 4f).roundToInt() / 4f)
        }
        CompactCellWidths.onChange = {
            mainHandler.removeCallbacks(widthRelayout)
            mainHandler.post(widthRelayout)
        }
        if (!settings.isIslandStatusBarAwareWidthEnabled()) {
            statusBarEdges = null
        }
        publishSideLimits()
    }

    private var compactMaxWidthPx = Int.MAX_VALUE

    private fun sideRooms(): Pair<Int, Int> {
        val geo = geometry ?: return Int.MAX_VALUE to Int.MAX_VALUE
        val slot = geo.cameraSlotWidth.toInt()
        val maxSide = if (compactMaxWidthPx == Int.MAX_VALUE) Int.MAX_VALUE else when (geo.anchor) {
            CameraAnchor.Center -> (compactMaxWidthPx - slot) / 2
            else -> compactMaxWidthPx - slot
        }.coerceAtLeast(0)
        var left = maxSide
        var right = maxSide
        statusBarEdges?.let { edges ->
            val margin = (STATUS_BAR_MARGIN_DP * service.resources.displayMetrics.density).toInt()
            val half = geo.cameraSlotWidth / 2f
            edges.startContentEnd?.let { left = minOf(left, ((geo.centerX - half).toInt() - it - margin).coerceAtLeast(0)) }
            edges.endContentStart?.let { right = minOf(right, (it - (geo.centerX + half).toInt() - margin).coerceAtLeast(0)) }
        }
        return left to right
    }

    private fun publishSideLimits() {
        val (left, right) = sideRooms()
        val mirrored = geometry?.anchor == CameraAnchor.Center && controller.state.value.sideBubble == null && controller.state.value.splitBubble == null && settings.isIslandBalanceCompactEnabled()
        if (mirrored) {
            val both = minOf(left, right)
            CompactSideLimits.set(both, both)
        } else {
            CompactSideLimits.set(left, right)
        }
    }

    private val widthRelayout = Runnable { controller.relayout() }

    private fun compactCellUnitPx(): Float = geometry?.let { it.contentSize + it.contentGap } ?: 0f

    private fun compactCellUnits(key: String): Float {
        val px = CompactCellWidths.get(key) ?: return 1f
        if (px == 0) return 0f
        val unit = compactCellUnitPx().takeIf { it > 0f } ?: return 1f
        return (((px + (geometry?.contentGap ?: 0f)) / unit) * 4f).roundToInt() / 4f
    }

    private fun fitsCompactWidth(before: List<String>, after: List<String>, leftHub: Float, rightHub: Float, growing: Boolean): Int? {
        val geo = geometry ?: return 0
        val density = service.resources.displayMetrics.density
        val slack = if (growing) (GROW_SLACK_DP * density).toInt() else 0
        val (leftRoom, rightRoom) = sideRooms()
        return CompactWidthFit(
            leftRoom = if (leftRoom == Int.MAX_VALUE) leftRoom else (leftRoom - slack).coerceAtLeast(0),
            rightRoom = if (rightRoom == Int.MAX_VALUE) rightRoom else (rightRoom - slack).coerceAtLeast(0),
            cell = geo.contentSize.toInt(),
            spacing = geo.contentGap.toInt(),
            inset = geo.edgeInset.toInt(),
            bubbleHeight = geo.compactHeight,
            mirrored = geo.anchor == CameraAnchor.Center && settings.isIslandBalanceCompactEnabled(),
        ).measure(before, after, leftHub, rightHub, CompactCellWidths::get)
    }

    private var lastContentSuppressed = false

    private fun applySuppression() {
        closeUnavailablePanel()
        val contentSuppressed = isContentSuppressed
        syncStatusBarPoll(contentSuppressed)
        if (playgroundItemsActive) {
            if (contentSuppressed || isScreenOff) playgroundTicker?.cancel()
            else if (playgroundTicker?.isActive != true) updatePlaygroundSamples()
        }
        val suppressPlugins = contentSuppressed || playgroundActive
        if (suppressPlugins != lastContentSuppressed) {
            lastContentSuppressed = suppressPlugins
            plugins.forEach { it.onSuppressionChanged(suppressPlugins) }
        }
        controller.setSuppressed(contentSuppressed || revealing || hiding)
        windowHost.setInteractionsDisabled(
            !notifications.touchPaused && isFullscreenApp && settings.isIslandDisableInteractionsInFullscreenEnabled(),
        )
        syncGestureHitbox()
    }

    private fun complicationCount(state: IslandUiState): Int =
        state.arrangement.visibleItems.count { state.items[it]?.placement == CompactPlacement.Dynamic } +
            listOfNotNull(state.sideBubble, state.splitBubble).size

    private fun syncStatusBar() {
        if (playgroundActive || playgroundItemsActive) return
        if (compatibilityBlocked()) return
        val dynamic = settings.getBoolean(SettingsRepository.KEY_ISLAND_DYNAMIC_HIDE_STATUS_BAR, false)
        val compact = settings.getBoolean(SettingsRepository.KEY_ISLAND_COMPACT_HIDE_STATUS_BAR, false)
        val selective = settings.getBoolean(SettingsRepository.KEY_ISLAND_HIDE_ICONS_ENABLED, false)
        if (!dynamic && !compact && !selective) {
            IslandStatusBarHider.restore(service)
            return
        }
        val state = controller.state.value
        val peekOrExpanded = dynamic && (state.stage == IslandStage.Line || state.stage == IslandStage.Expanded)
        val crowdedCompact = compact && state.stage == IslandStage.Compact && complicationCount(state) >= 2
        val flags = mutableSetOf<String>()
        if (peekOrExpanded || crowdedCompact) {
            flags += StatusBarManager.FLAG_SYSTEM_ICONS
            flags += StatusBarManager.FLAG_NOTIFICATION_ICONS
            flags += StatusBarManager.FLAG_CLOCK
        }
        if (selective && state.stage != IslandStage.Hidden) {
            settings.getIslandHideIcons().forEach {
                when (it) {
                    SettingsRepository.ISLAND_HIDE_ICON_SYSTEM -> flags += StatusBarManager.FLAG_SYSTEM_ICONS
                    SettingsRepository.ISLAND_HIDE_ICON_NOTIFICATIONS -> flags += StatusBarManager.FLAG_NOTIFICATION_ICONS
                    SettingsRepository.ISLAND_HIDE_ICON_CLOCK -> flags += StatusBarManager.FLAG_CLOCK
                }
            }
        }
        IslandStatusBarHider.applyFlags(service, flags)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        key ?: return
        if (key == NotificationGestures.KEY) {
            IslandShade.gestures = NotificationGestures.load(settings)
            updateState()
            return
        }
        val baseKey = key.substringBefore('@')
        if (IslandRenderSettings.accepts(key) && (playgroundActive || playgroundItemsActive)) {
            if (running) deferredRenderKeys.add(baseKey)
            if (playgroundActive && running) {
                when (baseKey) {
                    SettingsRepository.KEY_ISLAND_PREVIEW_STAGE -> applyPreviewStage()
                    SettingsRepository.KEY_ISLAND_PREVIEW_RING -> applyPreviewRing()
                    else -> if (baseKey in CONFIG_KEYS) {
                        mainHandler.removeCallbacks(draftLayoutChange)
                        mainHandler.post(draftLayoutChange)
                    }
                }
            }
            return
        }
        if (baseKey == SettingsRepository.KEY_ADAPTIVE_VISUAL_QUALITY) {
            refreshThermalMonitor()
            if (running) applyConfig()
            return
        }
        if (VISIBILITY_PREFIXES.any { baseKey.startsWith(it) }) applyVisibilityRules()
        if (baseKey == SettingsRepository.KEY_ISLAND_BUBBLE_PREFIX + "notifications" ||
            baseKey == SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE
        ) {
            defaults = persistentSettings.islandHiding()
            refreshRules()
            updateState()
        }
        when (baseKey) {
            SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1 -> {
                policy = readPolicy()
                com.sameerasw.essentials.services.LiveUpdateSnoozer.onSettingChanged()
                NotificationListener.instance?.refreshProgressNow()
                NotificationListener.notifyAlertsInvalidated()
                refreshRules()
                updateState()
            }
            SettingsRepository.KEY_ISLAND_KEEP_ON_LANDSCAPE, SettingsRepository.KEY_ISLAND_KEEP_IN_FULLSCREEN,
            SettingsRepository.KEY_ISLAND_HIDE_IN_OWNER_APP, SettingsRepository.KEY_ISLAND_HIDE_MEDIA_IN_OWNER_APP,
            SettingsRepository.KEY_ISLAND_NAVIGATION_HIDE_IN_APP -> {
                defaults = persistentSettings.islandHiding()
                refreshRules()
                updateState()
            }
            SettingsRepository.KEY_ISLAND_ENABLED,
            SettingsRepository.KEY_ISLAND_DISABLE_INTERACTIONS_IN_FULLSCREEN -> updateState()
            SettingsRepository.KEY_ISLAND_HIDE_PORTRAIT,
            SettingsRepository.KEY_ISLAND_HIDE_LANDSCAPE -> updateState()
            SettingsRepository.KEY_ISLAND_ALWAYS_GESTURES, SettingsRepository.KEY_ISLAND_ALWAYS_GESTURES_PORTRAIT_ONLY, SettingsRepository.KEY_DUO_ENABLED,
            SettingsRepository.KEY_DUO_SHOW_WHEN_ISLAND_DISMISSED, SettingsRepository.KEY_DUO_ISLAND_COMBINED -> syncGestureHitbox()
            SettingsRepository.KEY_ISLAND_DISMISSIBLE -> {
                if (!settings.isIslandDismissibleEnabled()) controller.restoreIsland()
                if (running) applyConfig()
                syncGestureHitbox()
            }
            SettingsRepository.KEY_ISLAND_PREFER_STILL -> pokeStillness()
            SettingsRepository.KEY_ISLAND_PRIORITY_ORDER, SettingsRepository.KEY_ISLAND_PROVIDERS -> if (running) reloadPriorities()
            SettingsRepository.KEY_ISLAND_DYNAMIC_HIDE_STATUS_BAR, SettingsRepository.KEY_ISLAND_COMPACT_HIDE_STATUS_BAR,
            SettingsRepository.KEY_ISLAND_HIDE_ICONS_ENABLED, SettingsRepository.KEY_ISLAND_HIDE_ICONS -> syncStatusBar()
            SettingsRepository.KEY_ISLAND_HIDE_WHEN_SCREEN_OFF, SettingsRepository.KEY_ISLAND_SHOW_WHEN -> applySuppression()
            in LAUNCHER_ONLY_KEYS, SettingsRepository.KEY_ISLAND_PROVIDERS_LAUNCHER_ONLY -> applyVisibilityRules()
            SettingsRepository.KEY_ISLAND_PROVIDERS_ON_UPDATE, SettingsRepository.KEY_ISLAND_PEEK_DURATION_MS -> applyUpdateOnly()
            SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS -> updateState()
            SettingsRepository.KEY_ISLAND_HIDE_ON_SHADE -> applySuppression()
            SettingsRepository.KEY_ISLAND_PREVIEW_RING -> if (running) applyPreviewRing()
            SettingsRepository.KEY_ISLAND_PREVIEW_STAGE -> applyPreviewStage()
            SettingsRepository.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP ->
                if (running) settings.applyHeadsUpSuppression(settings.isIslandSuppressSystemHeadsUpEnabled())
            in CONFIG_KEYS -> if (running) applyConfig()
        }
        if (running) {
            if (key == SettingsRepository.KEY_PRIVILEGED_MODE) NextAlarm.requestRefresh()
            if (key == SettingsRepository.KEY_ISLAND_EXPANDED_TIMEOUT_MS ||
                key == SettingsRepository.KEY_ISLAND_TIMEOUT_MS ||
                key == ForkNotificationSettings.DURATIONS || key == SettingsRepository.KEY_ISLAND_OTP_TIMEOUT_MS
            ) notifications.onTimingChanged()
            plugins.forEach { if (key in it.settingKeys) it.refresh() }
            if (baseKey in PROGRESS_INPUTS) NotificationListener.instance?.refreshProgressNow()
        }
    }

    private companion object {
        // Presentation-only changes reuse the last snapshot. A rules edit refreshes it above.
        val PROGRESS_INPUTS = setOf(
            SettingsRepository.KEY_ISLAND_ENABLED,
            SettingsRepository.KEY_ISLAND_SHOW_NAVIGATION,
            SettingsRepository.KEY_ISLAND_SHOW_GOOGLE_SPORTS,
            SettingsRepository.KEY_ISLAND_NOTIF_KEEP_PROGRESS,
            SettingsRepository.KEY_ISLAND_THEMED_APP_ICONS,
            SettingsRepository.KEY_ISLAND_HIDE_LIVE_UPDATES,
        )
        const val REVEAL_DELAY_MS = 160L
        const val OUTSIDE_DISMISS_GRACE_MS = 1000L
        const val HIDE_SETTLE_MS = 700L
        const val SETTLE_MS = 300L
        const val MAX_ATTACH_RETRIES = 4
        const val ATTACH_RETRY_BASE_MS = 60L
        const val HOLD_TICK_MS = 1000L
        private const val LOCK_POLL_MS = 300L
        const val PREVIEW_SOURCE = "preview"
        const val PREVIEW_KEY = "preview.sample"
        const val QUEUE_PREVIEW_SOURCE = "preview.queue"
        const val QUEUE_PREVIEW_KEY = "preview.queue.sample"
        const val QUEUE_PREVIEW_HOLD_MS = 5000L
        const val CALLS_ENTRY = "calls"
        val LAUNCHER_ONLY_KEYS = setOf(
            SettingsRepository.KEY_ISLAND_TIME_BATTERY_LAUNCHER_ONLY,
            SettingsRepository.KEY_ISLAND_CALENDAR_LAUNCHER_ONLY,
            SettingsRepository.KEY_ISLAND_ALARM_LAUNCHER_ONLY,
        )
        val VISIBILITY_PREFIXES = listOf(
            SettingsRepository.KEY_ISLAND_LAUNCHER_MODE_PREFIX,
            SettingsRepository.KEY_ISLAND_ROTATION_MODE_PREFIX,
            SettingsRepository.KEY_ISLAND_LOCK_MODE_PREFIX,
            SettingsRepository.KEY_ISLAND_CHIP_PREFIX,
            SettingsRepository.KEY_ISLAND_BRIEF_ONLY_PREFIX,
            SettingsRepository.KEY_ISLAND_BRIEF_ENABLED,
            SettingsRepository.KEY_ISLAND_BUBBLE_PREFIX,
        )
        val CONFIG_KEYS = IslandRenderSettings.configKeys
        private const val STATUS_BAR_POLL_MS = 1000L
        private const val STATUS_BAR_MARGIN_DP = 10f
        private const val STATUS_BAR_TOLERANCE_DP = 2f
        private const val GROW_SLACK_DP = 12f
    }
}

private fun islandTypography() = Typography().run {
    copy(
        bodyLarge = bodyLarge.copy(fontFamily = IslandFontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = IslandFontFamily),
        bodySmall = bodySmall.copy(fontFamily = IslandFontFamily),
        labelLarge = labelLarge.copy(fontFamily = IslandFontFamily),
        labelMedium = labelMedium.copy(fontFamily = IslandFontFamily),
        labelSmall = labelSmall.copy(fontFamily = IslandFontFamily),
        titleMedium = titleMedium.copy(fontFamily = IslandFontFamily),
        titleSmall = titleSmall.copy(fontFamily = IslandFontFamily),
    )
}
