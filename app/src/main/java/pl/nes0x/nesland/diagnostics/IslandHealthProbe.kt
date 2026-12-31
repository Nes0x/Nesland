package pl.nes0x.nesland.diagnostics

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.controller.CaffeinateController
import com.sameerasw.essentials.domain.model.NfcTap
import com.sameerasw.essentials.island.model.IslandHardwareSupport
import com.sameerasw.essentials.island.plugins.alarm.NextAlarm
import com.sameerasw.essentials.island.plugins.flashlight.FlashlightPlugin
import com.sameerasw.essentials.island.plugins.indicators.NfcDisableController
import com.sameerasw.essentials.island.plugins.indicators.NfcPlugin
import com.sameerasw.essentials.island.plugins.navigation.NavigationPlugin
import com.sameerasw.essentials.island.plugins.timer.TimerPlugin
import com.sameerasw.essentials.island.remote.ProviderDiscovery
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import com.sameerasw.essentials.island.ui.IslandBackdropBlurSupport
import com.sameerasw.essentials.services.NotificationListener
import com.sameerasw.essentials.services.tiles.ScreenOffAccessibilityService
import com.sameerasw.essentials.ui.features.display.IslandSourceAvailability
import com.sameerasw.essentials.utils.LogManager
import com.sameerasw.essentials.utils.PermissionUtils
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.viewmodels.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.compatibility.CompatibilitySettings
import pl.nes0x.nesland.compatibility.CompatibilityRecoveryStatus
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.IslandHapticCapabilitiesReader
import pl.nes0x.nesland.haptics.IslandHapticSettingsStore
import pl.nes0x.nesland.haptics.islandHapticUnavailableReason
import pl.nes0x.nesland.integration.diagnostics.CardDiagnosticsProbe
import pl.nes0x.nesland.learning.LearnedSources

internal data class IslandHealthSnapshot(
    val facts: IslandHealthFacts,
    val eligibleSources: Set<String>,
    val crashReports: Int,
    val blurStatus: IslandBackdropBlurSupport.Status,
) {
    val report by lazy { IslandHealthEvaluator.evaluate(facts) }
    val activeSources by lazy { IslandHealthEvaluator.available(facts, eligibleSources) }
}

/**
 * The same probe feeds the root card and detail page. It never requests permission,
 * starts a service, executes a shell command, or collects message content.
 */
internal object IslandHealthProbe {
    fun read(context: Context, settings: SettingsRepository, privilegedAccess: Boolean, caffeinateRunning: Boolean): IslandHealthSnapshot {
        val prerequisites = IslandSourceAvailability.prerequisites(context, settings, caffeinateRunning)
        val configured = IslandSourceAvailability.configured(settings) - prerequisites.disabledTools
        val hardware = IslandHardwareSupport.detect(context)
        val requestedHardware = mapOf(
            "flashlight" to SettingsRepository.KEY_ISLAND_SHOW_FLASHLIGHT,
            "nfc" to SettingsRepository.KEY_ISLAND_SHOW_NFC,
            "devices" to SettingsRepository.KEY_ISLAND_SHOW_DEVICES,
        ).filterValues { settings.contains(it) && settings.getBoolean(it, false) }
        val blocked = requestedHardware.keys.mapNotNull { source -> hardware.block(source)?.let { source to it } }.toMap()
        val explicitPermissionSources = mapOf(
            "calls" to SettingsRepository.KEY_ISLAND_SHOW_CALLS,
            "calendar" to SettingsRepository.KEY_ISLAND_SHOW_CALENDAR,
            "devices" to SettingsRepository.KEY_ISLAND_SHOW_DEVICES,
        ).filter { (source, key) -> source in configured && settings.contains(key) && !prerequisites.permits(source) }.keys
        val compatibility = CompatibilitySettings.read(context)
        val trust = ProviderTrustStore(settings)
        val paired = trust.trusted().keys.filterNot(trust::isHiddenFromIsland)
        val discovered = if (paired.isEmpty()) emptySet() else runCatching { ProviderDiscovery.query(context).mapTo(hashSetOf()) { it.packageName } }.getOrNull()
        val unverified = paired.count { (discovered != null && it !in discovered) || !trust.isVerified(context, it) }
        // Only aggregate counts leave the existing card diagnostics engine.
        val cardReport = runCatching { CardDiagnosticsProbe.report(context) }.getOrNull()
        val blurStatus = IslandBackdropBlurSupport.status(context)
        val hapticStatus = islandHapticUnavailableReason(IslandHapticCapabilitiesReader.read(context))
        val headsUpState = runCatching { Settings.Global.getString(context.contentResolver, "heads_up_notifications_enabled")?.toIntOrNull() }.getOrNull()
        val facts = IslandHealthFacts(
            enabled = settings.isIslandEnabled(),
            paused = compatibility.manualPaused || compatibility.ownAccessibilityDisabled,
            recoveryProblem = if (compatibility.ownAccessibilityDisabled && !compatibility.manualPaused) when (CompatibilityRecoveryStatus.read(context)) {
                CompatibilityRecoveryStatus.PERMISSION_UNAVAILABLE -> R.string.compatibility_recovery_permission_unavailable
                CompatibilityRecoveryStatus.CONFLICT -> R.string.compatibility_recovery_conflict
                CompatibilityRecoveryStatus.WRITE_FAILED -> R.string.compatibility_recovery_write_failed
                CompatibilityRecoveryStatus.UNCONFIRMED -> R.string.compatibility_recovery_unconfirmed
                else -> null
            } else null,
            accessibility = PermissionUtils.isAccessibilityServiceEnabled(context),
            accessibilityConnected = ScreenOffAccessibilityService.instance?.isOwnAccessibilityConnected() == true,
            notificationAccess = prerequisites.notificationAccess,
            notificationConnected = NotificationListener.connectionState.value,
            configured = configured + blocked.keys,
            missingSourcePermissions = explicitPermissionSources,
            blockedHardware = blocked,
            blur = blurStatus.takeIf { settings.isIslandBackdropBlurEnabled() },
            hapticReason = hapticStatus.takeIf { IslandHapticSettingsStore.get(context).enabled },
            nfcDisable = settings.nfcTap() == NfcTap.DISABLE,
            nfcAccess = NfcDisableController.hasAccess(context),
            privilegedAccess = privilegedAccess,
            usageAccess = PermissionUtils.hasUsageStatsPermission(context),
            headsUpSuppressed = settings.isIslandSuppressSystemHeadsUpEnabled(),
            headsUpState = headsUpState,
            secureSettings = PermissionUtils.canWriteSecureSettings(context),
            learnedRules = LearnedSources.rules(settings).count { it.enabled && it.source.enabled(settings) },
            alarmRelevant = settings.isIslandShowAlarmEnabled() || (settings.isIslandBriefEnabled() && settings.isIslandBriefShowAlarmEnabled()),
            unverifiedProviders = unverified,
            blockedCards = cardReport?.summary?.blocked ?: 0,
            competingAccessibility = cardReport?.state?.essentialsAccessibilityEnabled == true,
        )
        return IslandHealthSnapshot(facts, IslandSourceAvailability.active(configured, prerequisites),
            runCatching { LogManager.getAllCrashReports(context).size }.getOrDefault(0), blurStatus)
    }
}

@Composable
internal fun rememberIslandHealth(viewModel: MainViewModel, manualRefresh: Int = 0): IslandHealthSnapshot? {
    val context = LocalContext.current.applicationContext
    val settings = remember(context) { SettingsRepository(context) }
    var revision by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(context) {
        revision++
        onPauseOrDispose {}
    }
    LaunchedEffect(settings) {
        settings.observeKeyChanges().collect { key ->
            if (key == null || key.startsWith("island_") || key == SettingsRepository.KEY_PRIVILEGED_MODE ||
                key == SettingsRepository.KEY_CONSCIOUS_GATE_ENABLED || key == SettingsRepository.KEY_LOCATION_REACHED_TOOL_ENABLED) revision++
        }
    }
    val accessibilityConnected by ScreenOffAccessibilityService.connectionState.collectAsState()
    val listenerConnected by NotificationListener.connectionState.collectAsState()
    val flashlight by FlashlightPlugin.observation.collectAsState()
    val flashlightPrivilegedOffFailed by FlashlightPlugin.lastPrivilegedOffFailed.collectAsState()
    val timer by TimerPlugin.observation.collectAsState()
    val navigation by NavigationPlugin.observation.collectAsState()
    val nfcDisableFailed by NfcPlugin.lastDisableFailed.collectAsState()
    val alarmStatus by NextAlarm.diagnostic.collectAsState()
    val caffeinate = CaffeinateController.isActive.value || CaffeinateController.isStarting.value
    val privilegedAvailable = if (ShellUtils.isRootEnabled(context)) {
        viewModel.isRootAvailable.value && viewModel.isRootPermissionGranted.value
    } else viewModel.isShizukuAvailable.value && viewModel.isShizukuPermissionGranted.value
    // State flags are keys so an explicit permission grant updates the page even before resume.
    val accessibility = viewModel.isAccessibilityEnabled.value
    val notification = viewModel.isNotificationListenerEnabled.value
    val calendar = viewModel.isCalendarPermissionGranted.value
    val bluetooth = viewModel.isBluetoothPermissionGranted.value
    val secure = viewModel.isWriteSecureSettingsEnabled.value
    val usage = viewModel.isUsageStatsPermissionGranted.value
    val haptics = pl.nes0x.nesland.haptics.rememberIslandHapticCapabilities()
    val snapshot by produceState<IslandHealthSnapshot?>(null, context, settings, revision, manualRefresh,
        caffeinate, privilegedAvailable, accessibility, notification, calendar, bluetooth, secure, usage, haptics,
        accessibilityConnected, listenerConnected) {
        // Avoid incorrectly reporting a disconnected system service during its normal startup.
        delay(700)
        value = withContext(Dispatchers.IO) { IslandHealthProbe.read(context, settings, privilegedAvailable, caffeinate) }
    }
    return remember(snapshot, flashlight, flashlightPrivilegedOffFailed, timer, navigation, nfcDisableFailed, alarmStatus) {
        snapshot?.let {
            it.copy(facts = it.facts.copy(
                flashlight = flashlight,
                flashlightPrivilegedOffFailed = flashlightPrivilegedOffFailed,
                timer = timer,
                navigation = navigation,
                nfcDisableFailed = nfcDisableFailed,
                alarmStatus = alarmStatus,
            ))
        }
    }
}
