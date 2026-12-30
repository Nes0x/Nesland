package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.domain.registry.islandSourceLabels

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.essentials.domain.controller.CaffeinateController
import com.sameerasw.essentials.domain.registry.FeatureDependencies
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.utils.PermissionUtils
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.sameerasw.essentials.island.model.PROVIDER_RULE_GROUP
import com.sameerasw.essentials.island.remote.ProviderDiscovery
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.SelectionOption
import pl.nes0x.nesland.ui.design.SelectionSection

/** Preparation for a source is different from whether it currently has something to display. */
internal data class IslandSourcePrerequisites(
    val callAccess: Boolean,
    val calendarAccess: Boolean,
    val bluetoothAccess: Boolean,
    val notificationAccess: Boolean,
    val travelEnabled: Boolean,
    val consciousGateEnabled: Boolean,
    val caffeinateRunning: Boolean,
) {
    val disabledTools: Set<String>
        get() = FeatureDependencies.islandEntryToFeature.keys.filterNotTo(mutableSetOf(), ::permits)

    fun permits(source: String): Boolean = when (source) {
        "calls" -> callAccess
        "calendar" -> calendarAccess
        "devices" -> bluetoothAccess
        "notifications", "live_updates", "google_sports", "timer", "navigation" -> notificationAccess
        "travel" -> travelEnabled
        "conscious_gate" -> consciousGateEnabled
        "caffeinate" -> caffeinateRunning
        else -> true
    }
}

internal object IslandSourceAvailability {
    fun configured(settings: SettingsRepository): Set<String> = with(settings) {
        mapOf(
            "time" to isIslandShowTimeBatteryEnabled(),
            "battery" to isIslandShowBatteryEnabled(),
            "device_state" to isIslandShowDeviceStateEnabled(),
            "live_updates" to isIslandNotifKeepProgressEnabled(),
            "notifications" to isIslandShowNotificationsEnabled(),
            "flashlight" to isIslandShowFlashlightEnabled(),
            "navigation" to isIslandShowNavigationEnabled(),
            "timer" to isIslandShowTimersEnabled(),
            "media" to isIslandShowMediaEnabled(),
            IslandPriorityEntries.NATIVE_ITEMS to (IslandPriorityEntries.NATIVE_ITEMS !in getIslandHiddenEntries()),
            "conscious_gate" to isIslandShowConsciousGateEnabled(),
            "caffeinate" to isIslandShowCaffeinateEnabled(),
            "travel" to isIslandShowTravelEnabled(),
            "calendar" to isIslandShowCalendarEnabled(),
            "sound_mode" to isIslandShowSoundModeEnabled(),
            "network" to isIslandShowNetworkEnabled(),
            "nfc" to isIslandShowNfcEnabled(),
            "other_profile" to isIslandShowOtherProfileEnabled(),
            "google_sports" to isIslandShowGoogleSportsEnabled(),
            "hotspot" to isIslandShowHotspotEnabled(),
            "devices" to isIslandShowDevicesEnabled(),
            "starlink" to isIslandShowStarlinkEnabled(),
            "alarm" to isIslandShowAlarmEnabled(),
            "calls" to isIslandShowCallsEnabled(),
            "brief" to isIslandBriefEnabled(),
        ).filterValues { it }.keys
    }

    fun active(configured: Set<String>, prerequisites: IslandSourcePrerequisites): Set<String> =
        configured.filterTo(mutableSetOf(), prerequisites::permits)

    fun prerequisites(context: Context, settings: SettingsRepository, caffeinateRunning: Boolean) =
        IslandSourcePrerequisites(
            callAccess = PermissionUtils.hasCallPermissions(context),
            calendarAccess = PermissionUtils.hasReadCalendarPermission(context),
            bluetoothAccess = PermissionUtils.hasBluetoothPermission(context),
            notificationAccess = PermissionUtils.hasNotificationListenerPermission(context),
            travelEnabled = settings.isLocationReachedToolEnabled(),
            consciousGateEnabled = settings.getBoolean(SettingsRepository.KEY_CONSCIOUS_GATE_ENABLED),
            caffeinateRunning = caffeinateRunning,
        )
}

@Composable
private fun rememberSourceState(settings: SettingsRepository): Pair<Set<String>, Set<String>> {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(settings) {
        refresh++
        onPauseOrDispose {}
    }
    LaunchedEffect(settings) {
        settings.observeKeyChanges().collect { key ->
            if (key == null || key.startsWith("island_") ||
                key == SettingsRepository.KEY_CONSCIOUS_GATE_ENABLED ||
                key == SettingsRepository.KEY_LOCATION_REACHED_TOOL_ENABLED
            ) refresh++
        }
    }
    val running = CaffeinateController.isActive.value || CaffeinateController.isStarting.value
    return remember(settings, context, refresh, running) {
        val prerequisites = IslandSourceAvailability.prerequisites(context, settings, running)
        IslandSourceAvailability.active(IslandSourceAvailability.configured(settings), prerequisites) to prerequisites.disabledTools
    }
}

@Composable
internal fun rememberActiveIslandSources(settings: SettingsRepository): Set<String> = rememberSourceState(settings).first

internal data class RuleSourceProvider(val id: String, val label: String, val active: Boolean)

/** One availability snapshot for both the source index and rule pickers. */
internal data class IslandSourceSelection(
    val builtIn: Set<String>,
    val providers: List<RuleSourceProvider>?,
    val disabledTools: Set<String> = emptySet(),
) {
    val activeIds: Set<String> get() = builtIn + providers.orEmpty().filter { it.active }.map { it.id }

    val activeRuleGroups: Set<String> get() =
        builtIn + setOfNotNull(PROVIDER_RULE_GROUP.takeIf { providers.orEmpty().any { it.active } })
}

@Composable
internal fun rememberIslandSourceSelection(settings: SettingsRepository): IslandSourceSelection {
    val context = LocalContext.current
    val (enabledSources, disabledTools) = rememberSourceState(settings)
    var providerRefresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(settings) {
        providerRefresh++
        onPauseOrDispose {}
    }
    LaunchedEffect(settings) {
        settings.observeKeyChanges().collect { key ->
            if (key == null || key == SettingsRepository.KEY_ISLAND_PROVIDERS ||
                key == SettingsRepository.KEY_ISLAND_PROVIDERS_HIDDEN
            ) providerRefresh++
        }
    }
    val providers by produceState<List<RuleSourceProvider>?>(null, context, settings, providerRefresh) {
        value = withContext(Dispatchers.IO) {
            val trust = ProviderTrustStore(settings)
            ProviderDiscovery.query(context).filter { trust.isEnabled(it.packageName) }
                .map {
                    RuleSourceProvider(
                        IslandPriorityEntries.providerId(it.packageName),
                        it.label,
                        !trust.isHiddenFromIsland(it.packageName) && trust.isVerified(context, it.packageName),
                    )
                }
        }
    }
    return remember(enabledSources, providers, disabledTools) { IslandSourceSelection(enabledSources, providers, disabledTools) }
}

private val activeSourceSection = SelectionSection(R.string.island_sources_active)
private val inactiveSourceSection = SelectionSection(R.string.island_sources_inactive, subdued = true)

/**
 * The empty group key is the unrestricted rule choice and stays outside both sections.
 * Inactive (including unknown saved IDs) is visual state, not permission to change the selection.
 */
internal fun sourceSelectionOptions(
    choices: Map<String, String>,
    activeIds: Set<String>,
): List<SelectionOption<String>> {
    val (active, inactive) = choices.entries.filter { it.key.isNotEmpty() }
        .sortedBy { it.value.lowercase() }
        .partition { it.key in activeIds }
    return listOfNotNull(choices[""]?.let {
        SelectionOption("", it, iconRes = R.drawable.rounded_checklist_24)
    }) + listOf(activeSourceSection to active, inactiveSourceSection to inactive).flatMap { (section, entries) ->
        entries.map { (id, label) ->
            SelectionOption(id, label, iconRes = islandSourceIcon(id), section = section, titleRes = islandSourceLabels[id]?.title)
        }
    }
}

@Composable
internal fun rememberRuleSourceOptions(
    choices: Map<String, String>,
    settings: SettingsRepository,
): List<SelectionOption<String>> {
    val availability = rememberIslandSourceSelection(settings)
    return remember(choices, availability) { sourceSelectionOptions(choices - availability.disabledTools, availability.activeRuleGroups) }
}