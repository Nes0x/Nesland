/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Feature - Display
 * File: IslandSettingsUI.kt
 * Description: UI settings composable for Island dynamic notifications feature.
 */

package com.sameerasw.essentials.ui.features.display

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.registry.FeatureDependencies
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.island.model.IslandHardwareBlock
import com.sameerasw.essentials.island.model.IslandHardwareSupport
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.island.plugins.flashlight.FlashlightPlugin
import com.sameerasw.essentials.island.plugins.flashlight.IslandFlashlightStatus
import com.sameerasw.essentials.island.plugins.navigation.IslandNavigationStatus
import com.sameerasw.essentials.island.plugins.navigation.NavigationPlugin
import com.sameerasw.essentials.island.plugins.timer.IslandTimerStatus
import com.sameerasw.essentials.island.plugins.timer.TimerPlugin
import com.sameerasw.essentials.island.remote.KnownProviders
import com.sameerasw.essentials.island.remote.ProviderDiscovery
import com.sameerasw.essentials.island.remote.ProviderPriorities
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import com.sameerasw.essentials.island.state.IslandItemsState
import com.sameerasw.essentials.island.state.IslandPresence
import com.sameerasw.essentials.ui.core.cards.FeatureMessage
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.cards.LocalIconToggleStatus
import com.sameerasw.essentials.ui.core.cards.MessageDialog
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.essentials.ui.features.consciousgate.CONSCIOUS_GATE_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.sheets.IslandAlarmOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.NfcOptions
import com.sameerasw.essentials.ui.features.display.sheets.FlashlightOptions
import com.sameerasw.essentials.ui.features.display.sheets.SportsOptionsSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandAppOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandBatteryOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandCaffeinateOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandCallOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandDevicesBatteryBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandLiveUpdatesOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandNavigationOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandSignalOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandSoundModeOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandStarlinkOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandTimeOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandTimerOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.StatusGlanceCalendarOptionsBottomSheet
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.utils.PermissionUtils
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import sh.calvin.reorderable.ReorderableColumn

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandSettingsUI(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    highlightSetting: String? = null,
    contentPadding: PaddingValues = IslandSettingsPagePadding,
    header: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    var requestingPermissionsFor by remember { mutableStateOf<Pair<Int, List<String>>?>(null) }
    var pendingSourceActivation by remember { mutableStateOf<String?>(null) }
    fun hasRequiredSourcePermissions(id: String): Boolean = when (id) {
        "calls" -> PermissionUtils.hasCallPermissions(context)
        "calendar" -> PermissionUtils.hasReadCalendarPermission(context)
        "devices" -> PermissionUtils.hasBluetoothPermission(context)
        "notifications", "live_updates", "google_sports", "timer", "navigation" -> PermissionUtils.hasNotificationListenerPermission(context)
        else -> true
    }
    val hasNotificationAccess = viewModel.isNotificationListenerEnabled.value
    val flashlightStatus by FlashlightPlugin.observation.collectAsState()
    val timerStatus by TimerPlugin.observation.collectAsState()
    val navigationStatus by NavigationPlugin.observation.collectAsState()
    val presenceMap by IslandItemsState.presence.collectAsState()
    val toggles = remember(viewModel) { viewModel.elementToggles() }
    val prioritySettings = remember { SettingsRepository(context) }
    val hardware = remember(context, viewModel.isShizukuAvailable.value, viewModel.isShizukuPermissionGranted.value,
        viewModel.privilegedMode.value) { IslandHardwareSupport.detect(context) }
    var attemptedEntries by remember { mutableStateOf(setOf<String>()) }
    var blockedDialog by remember { mutableStateOf<IslandHardwareBlock?>(null) }

    fun recordAttempt(id: String, enabled: Boolean) {
        attemptedEntries = if (enabled) attemptedEntries + id else attemptedEntries - id
    }
    fun requestSourcePermissions(id: String, keys: List<String>) {
        recordAttempt(id, true)
        pendingSourceActivation = id
        requestingPermissionsFor = R.string.island_title to keys
    }
    fun showIssue(id: String, requested: Boolean, preference: String): Boolean =
        IslandSourceFeedback.showIssue(requested, id in attemptedEntries, prioritySettings.contains(preference))

    val flashlightBlock = hardware.block("flashlight")
    val flashlightBlockMessage = flashlightBlock?.let { hardwareBlockMessage(it) }
    val flashlightMessage = when {
        flashlightBlockMessage != null -> flashlightBlockMessage.takeIf { "flashlight" in attemptedEntries }
        !showIssue("flashlight", viewModel.isIslandShowFlashlight.value, SettingsRepository.KEY_ISLAND_SHOW_FLASHLIGHT) -> null
        flashlightStatus == IslandFlashlightStatus.NoFlash ->
            featureMessage(R.string.island_flashlight_no_flash, MessageSeverity.Warning)
        flashlightStatus == IslandFlashlightStatus.CannotObserve ->
            featureMessage(R.string.island_flashlight_observation_failed, MessageSeverity.Error)
        flashlightStatus == IslandFlashlightStatus.ReadOnlyUnavailable ->
            featureMessage(R.string.island_flashlight_read_only_unavailable, MessageSeverity.Warning)
        flashlightStatus == IslandFlashlightStatus.ReadOnlyOn || flashlightStatus == IslandFlashlightStatus.ReadOnlyOff ->
            featureMessage(R.string.island_flashlight_read_only, MessageSeverity.Information)
        flashlightStatus == IslandFlashlightStatus.Unavailable ->
            featureMessage(R.string.island_flashlight_unavailable, MessageSeverity.Warning)
        else -> null
    }
    blockedDialog?.let { block ->
        val message = hardwareBlockMessage(block)
        MessageDialog(message.text, message.severity) { blockedDialog = null }
    }
    var reorderMode by remember { mutableStateOf(false) }
    var providerVersion by remember { mutableIntStateOf(0) }
    var optionsFor by rememberSaveable(highlightSetting) {
        mutableStateOf(sourceOptionsForHighlight(highlightSetting))
    }
    val providerEntries = remember(providerVersion) {
        ProviderPriorities.entries(context, prioritySettings).filterNot {
            IslandPriorityEntries.providerPackage(it.id) in KnownProviders.hiddenPackages
        }
    }
    var savedRaw by remember { mutableStateOf(prioritySettings.getIslandPriorityOrder().orEmpty()) }
    val savedOrder = remember(savedRaw, providerEntries) { IslandPriorityEntries.normalize(savedRaw, providerEntries) }
    var workingOrder by remember { mutableStateOf(savedOrder) }
    val cancelReorder: () -> Unit = {
        workingOrder = savedOrder
        reorderMode = false
    }
    PredictiveBackAction(enabled = reorderMode) { cancelReorder() }
    var savedHidden by remember { mutableStateOf(prioritySettings.getIslandHiddenEntries()) }
    val isEntryAvailable: (String) -> Boolean = { entryId ->
        FeatureDependencies.isIslandEntryAvailable(entryId, viewModel)
    }
    val setEntryEnabled: (String, Boolean) -> Unit = setEntry@{ id, enabled ->
        if (enabled && hardware.block(id) != null) {
            recordAttempt(id, true)
            blockedDialog = hardware.block(id)
            return@setEntry
        }
        recordAttempt(id, enabled)
        if (IslandPriorityEntries.isProvider(id)) {
            ProviderTrustStore(prioritySettings).setHiddenFromIsland(IslandPriorityEntries.providerPackage(id), !enabled)
            providerVersion++
        } else {
            toggles[id]?.setEnabled?.invoke(enabled)
        }
    }

    if (requestingPermissionsFor != null) {
        val (titleRes, permKeys) = requestingPermissionsFor!!
        val permissionItems = PermissionUIHelper.getPermissionItems(permKeys, context, viewModel)
        PermissionsBottomSheet(
            onDismissRequest = {
                val pending = pendingSourceActivation
                pendingSourceActivation = null
                requestingPermissionsFor = null
                if (pending != null && hasRequiredSourcePermissions(pending)) setEntryEnabled(pending, true)
                viewModel.check(context)
            },
            featureTitle = stringResource(titleRes),
            permissions = permissionItems,
        )
    }

    if (!reorderMode) header()
    IslandSettingsPage(modifier = modifier, contentPadding = contentPadding) {
        if (reorderMode) {
            TranslatableText(stringResId = R.string.island_settings_priority_edit_hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        IslandPriorityActions(
            editing = reorderMode,
            onStart = {
                workingOrder = IslandSourceGroups.priorityDraft(savedOrder, savedHidden)
                reorderMode = true
            },
            onSave = {
                val order = IslandSourceGroups.orderAfterEdit(workingOrder, savedOrder, isEntryAvailable)
                val hidden = IslandSourceGroups.hiddenAfterEdit(workingOrder, savedHidden, isEntryAvailable)
                (hidden - savedHidden).forEach { setEntryEnabled(it, false) }
                (savedHidden - hidden).forEach { setEntryEnabled(it, true) }
                prioritySettings.setIslandHiddenEntries(hidden)
                prioritySettings.setIslandPriorityOrder(order.takeIf { it != IslandPriorityEntries.defaultOrder(providerEntries) })
                savedRaw = order
                savedHidden = hidden
                reorderMode = false
            },
            onReset = {
                val default = IslandPriorityEntries.defaultOrder(providerEntries)
                val hidden = SettingsRepository.DEFAULT_ISLAND_HIDDEN_ENTRIES
                workingOrder = IslandSourceGroups.priorityDraft(default, hidden)
            },
        )
        if (reorderMode) {
            TextButton(modifier = Modifier.translationEditTarget(R.string.island_settings_cancel_order), onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                cancelReorder()
            }) { Text(stringResource(R.string.island_settings_cancel_order)) }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val renderEntryBody: @Composable (String, (@Composable () -> Unit)?) -> Unit = { entryId, handle ->
                val label = islandSourceLabels[entryId]
                val toggle = toggles[entryId]
                if (label != null && toggle != null) {
                    val requested = toggle.enabled.value
                    val required = when (entryId) {
                        "calls" -> if (!PermissionUtils.hasCallPermissions(context)) listOf("READ_PHONE_STATE", "ANSWER_PHONE_CALLS", "READ_CONTACTS") else null
                        "devices" -> if (!PermissionUtils.hasBluetoothPermission(context)) listOf("BLUETOOTH_CONNECT", "BLUETOOTH_SCAN") else null
                        "calendar" -> if (!viewModel.isCalendarPermissionGranted.value) listOf("READ_CALENDAR") else null
                        "live_updates", "google_sports", "notifications", "timer", "navigation" -> if (!hasNotificationAccess) listOf("NOTIFICATION_LISTENER") else null
                        else -> null
                    }
                    val blocked = hardware.block(entryId)?.let { hardwareBlockMessage(it) }
                    val help = when (entryId) {
                        "nfc" -> R.string.island_nfc_desc
                        "other_profile" -> R.string.island_other_profile_desc
                        "google_sports" -> R.string.island_google_sports_desc
                        else -> null
                    }
                    val message = when {
                        blocked != null -> null
                        entryId == "flashlight" -> flashlightMessage
                        required == null && entryId != "timer" && entryId != "navigation" -> null
                        !showIssue(entryId, requested, toggle.key) -> null
                        required != null -> featureMessage(
                            when (entryId) {
                                "calls", "devices" -> R.string.island_source_permission_required
                                "calendar" -> R.string.island_calendar_permission_missing
                                else -> R.string.island_status_notification_access_missing
                            },
                            MessageSeverity.Warning,
                        )
                        entryId == "timer" && timerStatus == IslandTimerStatus.Filtered ->
                            featureMessage(R.string.island_timers_filtered, MessageSeverity.Warning)
                        entryId == "navigation" && navigationStatus == IslandNavigationStatus.HiddenInAndroidAuto ->
                            featureMessage(R.string.island_navigation_android_auto_hidden, MessageSeverity.Warning)
                        else -> null
                    }
                    val openOptions: (() -> Unit)? = when (entryId) {
                        "hotspot", "travel", "other_profile" -> null
                        "notifications" -> ({ Destinations.openFeature(context, ISLAND_NOTIFICATIONS_FEATURE_ID) })
                        "conscious_gate" -> ({ Destinations.openFeature(context, CONSCIOUS_GATE_FEATURE_ID) })
                        else -> ({ optionsFor = entryId })
                    }
                    IconToggleItem(
                        dragHandle = handle,
                        iconRes = label.icon,
                        title = stringResource(label.title),
                        enabled = blocked == null,
                        helpText = help?.let { stringResource(it) },
                        helpTextRes = help,
                        isChecked = hardware.effectiveEnabled(entryId, requested) && required == null,
                        statusMessage = message,
                        unavailableReason = blocked?.text,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            if (checked && required != null) {
                                requestSourcePermissions(entryId, required)
                            } else {
                                setEntryEnabled(entryId, checked)
                                if (checked && entryId == "hotspot") {
                                    val missing = buildList {
                                        if (!PermissionUtils.hasUsageStatsPermission(context)) add("USAGE_STATS")
                                        if (!ShellUtils.isAvailable(context) || !ShellUtils.hasPermission(context)) add("SHIZUKU")
                                    }
                                    if (missing.isNotEmpty()) requestingPermissionsFor = R.string.island_title to missing
                                }
                            }
                        },
                        onSettingsClick = openOptions,
                        modifier = Modifier.highlight(toggle.key, highlightSetting),
                    )
                } else if (label != null && entryId == IslandPriorityEntries.NATIVE_ITEMS) {
                    IconToggleItem(
                        dragHandle = handle,
                        iconRes = label.icon,
                        title = stringResource(label.title),
                        helpText = stringResource(R.string.island_source_custom_items_desc),
                        helpTextRes = R.string.island_source_custom_items_desc,
                        showToggle = false,
                    )
                } else if (IslandPriorityEntries.isProvider(entryId)) {
                    val packageName = IslandPriorityEntries.providerPackage(entryId)
                    val provider = remember(packageName, providerVersion) { ProviderDiscovery.find(context, packageName) }
                    if (provider != null) {
                        IconToggleItem(
                            dragHandle = handle,
                            leadingIcon = ProviderAppIcon(provider.packageName),
                            title = provider.label,
                            isChecked = !ProviderTrustStore(prioritySettings).isHiddenFromIsland(packageName),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                setEntryEnabled(entryId, checked)
                            },
                            onSettingsClick = { optionsFor = entryId },
                            modifier =
                                Modifier
                                    .whatsNewSetting("island_app_${provider.packageName}", "Island")
                                    .highlight("island_provider_show_on_update", highlightSetting),
                        )
                    }
                }
            }
            val renderEntry: @Composable (String, (@Composable () -> Unit)?) -> Unit = { entryId, handle ->
                val groups = if (entryId == "calls") setOf("call") else IslandPriorityEntries.entries(providerEntries).firstOrNull { it.id == entryId }?.pluginIds.orEmpty()
                val presence = groups.mapNotNull { presenceMap[it] }.let { found ->
                    found.firstOrNull { it == IslandPresence.Shown } ?: found.firstOrNull()
                }
                Box(modifier = Modifier.whatsNewSetting("island_entry_$entryId", "Island")) {
                    CompositionLocalProvider(LocalIconToggleStatus provides { IslandPresenceIndicator(presence) }) { renderEntryBody(entryId, handle) }
                }
            }
            if (!reorderMode) {
                IslandSourceGroups.visible(savedOrder, savedHidden, isEntryAvailable).forEach { (group, entries) ->
                    val titleRes = when (group) {
                        IslandSourceGroup.COMMUNICATION -> R.string.island_settings_group_communication
                        IslandSourceGroup.DAILY -> R.string.island_settings_group_daily
                        IslandSourceGroup.MEDIA -> R.string.island_settings_group_media
                        IslandSourceGroup.DEVICE -> R.string.island_settings_group_device
                        IslandSourceGroup.CONNECTION -> R.string.island_settings_group_connection
                        IslandSourceGroup.EXTERNAL -> R.string.island_settings_group_external
                    }
                    IslandSettingsSection(titleRes) {
                        entries.forEach { entryId ->
                            key(entryId) { renderEntry(entryId, null) }
                        }
                    }
                }
            } else {
                IslandSettingsSection(R.string.island_settings_priority_title) {
                    renderEntry("calls", null)
                    // Hide disabled controlling tools, while keeping their saved priority and flags.
                    val reorderOrder = IslandSourceGroups.visibleDraft(workingOrder, isEntryAvailable)
                    ReorderableColumn(
                        list = reorderOrder,
                        onSettle = { from, to ->
                            val moved = reorderOrder.getOrNull(from)
                            if (moved != null) {
                                val target = reorderOrder.getOrNull(to)
                                val updated = workingOrder.toMutableList()
                                updated.remove(moved)
                                if (target != null) {
                                    val targetIndex = updated.indexOf(target)
                                    if (targetIndex >= 0) {
                                        val insertIndex = if (to > from) targetIndex + 1 else targetIndex
                                        updated.add(insertIndex.coerceIn(0, updated.size), moved)
                                    } else {
                                        updated.add(moved)
                                    }
                                } else {
                                    updated.add(moved)
                                }
                                workingOrder = updated
                            }
                        },
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        onMove = { HapticUtil.performVirtualKeyHaptic(view) },
                    ) { index, entryId, _ ->
                        key(entryId) {
                            ReorderableItem {
                                if (entryId == IslandPriorityEntries.HIDE_LINE) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        HorizontalDivider(modifier = Modifier.weight(1f))
                                        TranslatableText(stringResId = R.string.island_reorder_hide_line,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        HorizontalDivider(modifier = Modifier.weight(1f))
                                    }
                                    return@ReorderableItem
                                }
                                val belowLine = index > reorderOrder.indexOf(IslandPriorityEntries.HIDE_LINE)
                                Box(modifier = Modifier.alpha(if (belowLine) 0.45f else 1f)) {
                                renderEntry(
                                    entryId,
                                    if (reorderMode) {
                                        {
                                            IconButton(
                                                modifier = Modifier.draggableHandle(),
                                                onClick = {},
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.rounded_drag_handle_24),
                                                    contentDescription = stringResource(R.string.content_desc_drag_reorder),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(24.dp),
                                                )
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!reorderMode) pl.nes0x.nesland.learning.LearnedSourcesEntry()

        IslandProvidersSection(onChanged = { providerVersion++ })

        Spacer(modifier = Modifier.height(32.dp))
    }

    val optionsAvailable = optionsFor?.let(isEntryAvailable) != false
    LaunchedEffect(optionsFor, optionsAvailable) {
        if (!optionsAvailable) optionsFor = null
    }
    val blockedOptions = optionsFor?.takeIf { optionsAvailable }?.let { hardware.block(it) }
    if (blockedOptions != null) {
        val message = hardwareBlockMessage(blockedOptions)
        MessageDialog(message.text, message.severity) { optionsFor = null }
    }
    optionsFor?.takeIf { optionsAvailable && blockedOptions == null }?.let { id ->
        val dismiss = { optionsFor = null }
        when (id) {
            "nfc" -> NfcOptions(prioritySettings, dismiss)
            "media" -> com.sameerasw.essentials.ui.features.display.sheets.IslandMediaOptionsBottomSheet(viewModel, highlightSetting, dismiss)
            "flashlight" -> FlashlightOptions(
                prioritySettings,
                !hardware.flashlightRestricted && hardware.flashAvailable != false &&
                    flashlightStatus !in setOf(IslandFlashlightStatus.ReadOnlyOn, IslandFlashlightStatus.ReadOnlyOff,
                        IslandFlashlightStatus.ReadOnlyUnavailable, IslandFlashlightStatus.CannotObserve, IslandFlashlightStatus.Unavailable),
                dismiss,
            )
            "google_sports" -> SportsOptionsSheet(prioritySettings, dismiss)
            "live_updates" -> IslandLiveUpdatesOptionsBottomSheet(onDismissRequest = dismiss)
            "sound_mode" -> IslandSoundModeOptionsBottomSheet(viewModel = viewModel, onDismissRequest = dismiss)
            "navigation" -> IslandNavigationOptionsBottomSheet(viewModel = viewModel, onDismissRequest = dismiss)
            "alarm" -> IslandAlarmOptionsBottomSheet(viewModel = viewModel, onDismissRequest = dismiss)
            "network" -> IslandSignalOptionsBottomSheet(onDismissRequest = dismiss)
            "calls" -> IslandCallOptionsBottomSheet(onDismissRequest = dismiss)
            "timer" -> IslandTimerOptionsBottomSheet(viewModel = viewModel, onDismissRequest = dismiss)
            "caffeinate" -> IslandCaffeinateOptionsBottomSheet(onDismissRequest = dismiss)
            "starlink" -> IslandStarlinkOptionsBottomSheet(onDismissRequest = dismiss)
            "time" -> IslandTimeOptionsBottomSheet(onDismissRequest = dismiss)
            "battery" -> IslandBatteryOptionsBottomSheet(viewModel = viewModel, onDismissRequest = dismiss)
            "devices" -> IslandDevicesBatteryBottomSheet(viewModel = viewModel, onDismissRequest = dismiss)
            "calendar" -> StatusGlanceCalendarOptionsBottomSheet(viewModel = viewModel, onDismissRequest = dismiss, allowIconEdit = true)
            "device_state" -> com.sameerasw.essentials.ui.features.display.sheets.IslandDeviceStateOptionsBottomSheet(dismiss)
            else -> if (IslandPriorityEntries.isProvider(id)) {
                val pkg = IslandPriorityEntries.providerPackage(id)
                val label = remember(pkg) { ProviderDiscovery.find(context, pkg)?.label ?: pkg }
                IslandAppOptionsBottomSheet(packageName = pkg, label = label, onDismissRequest = dismiss)
            }
        }
    }
}

private data class ElementToggle(
    val key: String,
    val enabled: State<Boolean>,
    val setEnabled: (Boolean) -> Unit,
)

private fun MainViewModel.elementToggles() = mapOf(
    "calls" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_CALLS, isIslandShowCalls, ::setIslandShowCalls),
    "live_updates" to ElementToggle(SettingsRepository.KEY_ISLAND_NOTIF_KEEP_PROGRESS, isIslandNotifKeepProgress, ::setIslandNotifKeepProgress),
    "notifications" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS, isIslandShowNotifications, ::setIslandShowNotifications),
    "time" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_TIME_BATTERY, isIslandShowTimeBattery, ::setIslandShowTimeBattery),
    "battery" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_BATTERY, isIslandShowBattery, ::setIslandShowBattery),
    "flashlight" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_FLASHLIGHT, isIslandShowFlashlight, ::setIslandShowFlashlight),
    "timer" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_TIMERS, isIslandShowTimers, ::setIslandShowTimers),
    "media" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_MEDIA, isIslandShowMedia, ::setIslandShowMedia),
    "conscious_gate" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_CONSCIOUS_GATE, isIslandShowConsciousGate, ::setIslandShowConsciousGate),
    "caffeinate" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_CAFFEINATE, isIslandShowCaffeinate, ::setIslandShowCaffeinate),
    "travel" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_TRAVEL, isIslandShowTravel, ::setIslandShowTravel),
    "calendar" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_CALENDAR, isIslandShowCalendar, ::setIslandShowCalendar),
    "sound_mode" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_SOUND_MODE, isIslandShowSoundMode, ::setIslandShowSoundMode),
    "network" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_NETWORK, isIslandShowNetwork, ::setIslandShowNetwork),
    "alarm" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_ALARM, isIslandShowAlarm, ::setIslandShowAlarm),
    "navigation" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_NAVIGATION, isIslandShowNavigation, ::setIslandShowNavigation),
    "nfc" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_NFC, isIslandShowNfc, ::setIslandShowNfc),
    "other_profile" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_OTHER_PROFILE, isIslandShowOtherProfile, ::setIslandShowOtherProfile),
    "google_sports" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_GOOGLE_SPORTS, isIslandShowGoogleSports, ::setIslandShowGoogleSports),
    "hotspot" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_HOTSPOT, isIslandShowHotspot, ::setIslandShowHotspot),
    "device_state" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_DEVICE_STATE, isIslandShowDeviceState, ::setIslandShowDeviceState),
    "starlink" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_STARLINK, isIslandShowStarlink, ::setIslandShowStarlink),
    "devices" to ElementToggle(SettingsRepository.KEY_ISLAND_SHOW_DEVICES, isIslandShowDevices, ::setIslandShowDevices),
)

internal fun sourceOptionsForHighlight(key: String?): String? = when {
    key == null || key == TIME_CHIP_HIGHLIGHT || key == STARLINK_CHIP_HIGHLIGHT -> null
    key.startsWith("status_glance_calendar_options_") -> "calendar"
    key.startsWith("island_devices_battery_options_") || key == "island_visibility_devices_alerts_new" -> "devices"
    key.startsWith("battery_color_options_") -> "battery"
    key.startsWith("island_call_options_") -> "calls"
    key.startsWith("island_signal_options_") -> "network"
    key in setOf("island_media_bubble", "island_media_bubble_wide", "island_media_bubble_fill_art") -> null
    key.startsWith("island_media_") || key.startsWith("media_chip_") || key == "duo_media_skip_apps_title" -> "media"
    else -> listOf("sound_mode", "time", "starlink", "battery", "timer", "caffeinate", "alarm", "navigation", "device_state", "live_updates", "nfc", "google_sports", "flashlight")
        .firstOrNull { key.startsWith("island_${it}_options_") }
}

@Composable
private fun featureMessage(id: Int, severity: MessageSeverity = MessageSeverity.Information) =
    FeatureMessage(stringResource(id), severity, replacesDescription = true)

@Composable
private fun hardwareBlockMessage(block: IslandHardwareBlock): FeatureMessage =
    featureMessage(hardwareBlockReasonRes(block), MessageSeverity.Warning)

internal fun hardwareBlockReasonRes(block: IslandHardwareBlock): Int = when (block) {
    IslandHardwareBlock.FlashlightSafetyRestriction -> R.string.island_flashlight_device_blocked
    IslandHardwareBlock.NoNfc -> R.string.island_source_no_nfc
    IslandHardwareBlock.NoFlash -> R.string.island_flashlight_no_flash
    IslandHardwareBlock.NoBluetooth -> R.string.island_source_no_bluetooth
}

@Composable
private fun IslandPresenceIndicator(presence: IslandPresence?) {
    if (presence == IslandPresence.Hidden) {
        // A visibility rule can intentionally hide an element; that is not a failure.
        return
    }
    if (presence != IslandPresence.Shown) return
    val state = stringResource(R.string.island_status_shown)
    val color = MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(10.dp).semantics { contentDescription = state },
        contentAlignment = Alignment.Center,
    ) {
        val dot = Modifier.size(8.dp)
        Box(dot.background(color, CircleShape))
    }
}
