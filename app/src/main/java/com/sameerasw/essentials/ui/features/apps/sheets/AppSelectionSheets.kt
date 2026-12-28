/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 */
package com.sameerasw.essentials.ui.core.sheets

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.AppSelection
import com.sameerasw.essentials.domain.model.AppSort
import com.sameerasw.essentials.domain.model.NotificationApp
import com.sameerasw.essentials.domain.registry.normalizeSettingSearch
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.components.menus.AppSortChip
import com.sameerasw.essentials.ui.components.menus.rememberAppComparator
import com.sameerasw.essentials.ui.core.cards.AppToggleItem
import com.sameerasw.essentials.ui.core.controls.Switch
import com.sameerasw.essentials.utils.AppUtil
import com.sameerasw.essentials.utils.HapticUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandSelectionSheetFrame
import pl.nes0x.nesland.ui.design.NeslandSelectionConfirmFooter
import pl.nes0x.nesland.ui.design.NeslandSelectionSearch

private sealed interface AppPickMode {
    data class Saved(
        val load: suspend (Context) -> List<AppSelection>,
        val save: suspend (Context, List<AppSelection>) -> Unit,
        val onToggle: ((Context, String, Boolean) -> Unit)?,
    ) : AppPickMode

    data class Draft(val selected: Set<String>, val onDone: (Set<String>) -> Unit) : AppPickMode
    data class Single(val selected: String?, val onPick: (NotificationApp?) -> Unit) : AppPickMode
}

private data class AppPickerRequest(
    val title: String,
    val includeSelf: Boolean = false,
    val excludePackages: Set<String> = emptySet(),
    val restrictSystemApps: Boolean = false,
    val allowSystemApps: Boolean = true,
    val showInvert: Boolean = true,
    val hideSystemAppsInitially: Boolean = false,
    val allowedPackages: Set<String>? = null,
    val labels: Map<String, String> = emptyMap(),
    val preserveMissing: Boolean = false,
    val emptyLabel: String? = null,
)

/** Existing settings save each toggle; the picker UI is shared with one-app and rule selection. */
@Composable
fun AppSelectionSheet(
    onDismissRequest: () -> Unit,
    onLoadApps: suspend (Context) -> List<AppSelection>,
    onSaveApps: suspend (Context, List<AppSelection>) -> Unit,
    onAppToggle: ((Context, String, Boolean) -> Unit)? = null,
    title: String = stringResource(R.string.action_select_apps),
    excludePackages: List<String> = emptyList(),
    includeSelf: Boolean = false,
    context: Context = LocalContext.current,
    headerContent: (@Composable () -> Unit)? = null,
    restrictSystemApps: Boolean = false,
    showInvertSelection: Boolean = true,
    hideSystemAppsByDefault: Boolean = false,
) {
    UnifiedAppPickerSheet(
        request = AppPickerRequest(
            title = title,
            includeSelf = includeSelf,
            excludePackages = excludePackages.toSet(),
            restrictSystemApps = restrictSystemApps,
            showInvert = showInvertSelection,
            hideSystemAppsInitially = hideSystemAppsByDefault,
        ),
        mode = AppPickMode.Saved(onLoadApps, onSaveApps, onAppToggle),
        context = context,
        headerContent = headerContent,
        onDismissRequest = onDismissRequest,
    )
}

@Composable
fun SingleAppSelectionSheet(
    onDismissRequest: () -> Unit,
    onAppSelected: (NotificationApp) -> Unit,
    includeSelf: Boolean = false,
    context: Context = LocalContext.current,
    includeSystemApps: Boolean = true,
) {
    UnifiedAppPickerSheet(
        request = AppPickerRequest(
            title = stringResource(R.string.action_select_app),
            includeSelf = includeSelf,
            allowSystemApps = includeSystemApps,
            showInvert = false,
        ),
        mode = AppPickMode.Single(null) { app -> app?.let(onAppSelected) },
        context = context,
        onDismissRequest = onDismissRequest,
    )
}

/** Rules retain an explicit confirmation; an empty selection means unrestricted, not all packages. */
@Composable
internal fun RuleAppMultiSelectionSheet(
    title: String,
    choices: Map<String, String>,
    selected: Set<String>,
    restrictToChoices: Boolean,
    onDismissRequest: () -> Unit,
    onSelect: (Set<String>) -> Unit,
) {
    UnifiedAppPickerSheet(
        request = AppPickerRequest(
            title = title,
            includeSelf = true,
            allowedPackages = if (restrictToChoices) choices.keys - "" else null,
            labels = choices - "",
            preserveMissing = true,
            emptyLabel = choices[""],
        ),
        mode = AppPickMode.Draft(selected, onSelect),
        context = LocalContext.current,
        onDismissRequest = onDismissRequest,
    )
}

@Composable
internal fun RuleAppSingleSelectionSheet(
    title: String,
    choices: Map<String, String>,
    selected: String,
    onDismissRequest: () -> Unit,
    onSelect: (String) -> Unit,
) {
    UnifiedAppPickerSheet(
        request = AppPickerRequest(
            title = title,
            includeSelf = true,
            showInvert = false,
            labels = choices - "",
            preserveMissing = true,
            emptyLabel = choices[""],
        ),
        mode = AppPickMode.Single(selected.takeIf(String::isNotEmpty)) { onSelect(it?.packageName.orEmpty()) },
        context = LocalContext.current,
        onDismissRequest = onDismissRequest,
    )
}

private data class LoadedApps(val apps: List<NotificationApp>, val restricted: Set<String>)

private suspend fun loadPickerApps(context: Context, request: AppPickerRequest, mode: AppPickMode): LoadedApps {
    val selections = when (mode) {
        is AppPickMode.Saved -> mode.load(context)
        is AppPickMode.Draft -> mode.selected.map { AppSelection(it, true) }
        is AppPickMode.Single -> listOfNotNull(mode.selected?.let { AppSelection(it, true) })
    }
    val raw = request.allowedPackages?.let { allowed ->
        AppUtil.getAppsByPackageNames(context, allowed.toList())
    } ?: AppUtil.getInstalledApps(context, request.includeSelf)
    val installed = raw.filter { request.allowSystemApps || !it.isSystemApp }
    val selectedKeys = selections.filter { it.isEnabled }.mapTo(hashSetOf()) { it.packageName }
    val missing = if (request.preserveMissing) {
        val installedKeys = installed.mapTo(hashSetOf()) { it.packageName }
        val candidates = (selectedKeys + request.allowedPackages.orEmpty()) - installedKeys
        candidates.map { key ->
            NotificationApp(key, request.labels[key] ?: key, false, AppUtil.getLowQualityImageBitmap(context, key), false, 0)
        }
    } else emptyList()
    val labeled = (installed + missing).map { app ->
        app.copy(appName = request.labels[app.packageName] ?: app.appName)
    }
    val restricted = if (request.restrictSystemApps) {
        raw.filter { AppUtil.hasSystemFlag(context, it.packageName) }.mapTo(hashSetOf()) { it.packageName }
    } else emptySet()
    return LoadedApps(AppUtil.mergeWithSavedApps(labeled, selections), restricted)
}

internal fun invertVisibleAppSelections(apps: List<AppSelection>, visibleKeys: Set<String>): List<AppSelection> =
    apps.map { app -> if (app.packageName in visibleKeys) app.copy(isEnabled = !app.isEnabled) else app }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UnifiedAppPickerSheet(
    request: AppPickerRequest,
    mode: AppPickMode,
    context: Context,
    onDismissRequest: () -> Unit,
    headerContent: (@Composable () -> Unit)? = null,
) {
    // The shared selection frame owns the modal state and its insets.
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val saveMutex = remember { Mutex() }
    val settings = remember(context) { SettingsRepository(context) }
    var sort by remember { mutableStateOf(AppSort.fromName(settings.getString(SettingsRepository.KEY_APP_PICKER_SORT))) }
    var search by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(!request.hideSystemAppsInitially) }
    var apps by remember { mutableStateOf<List<NotificationApp>>(emptyList()) }
    var restricted by remember { mutableStateOf(emptySet<String>()) }
    var initialSelected by remember { mutableStateOf(emptySet<String>()) }
    var loading by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    LaunchedEffect(request.allowedPackages) {
        loading = true
        try {
            // Provider discovery may finish after the picker is opened. Preserve the active draft.
            val currentDraft = (mode as? AppPickMode.Draft)?.takeUnless { apps.isEmpty() }
                ?.copy(selected = apps.filter { it.isEnabled }.mapTo(hashSetOf()) { it.packageName })
            val result = withContext(Dispatchers.IO) { loadPickerApps(context, request, currentDraft ?: mode) }
            apps = result.apps
            restricted = result.restricted
            if (currentDraft == null) initialSelected = apps.filter { it.isEnabled }.mapTo(hashSetOf()) { it.packageName }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("AppPickerSheet", context.getString(R.string.error_loading_apps), e)
        } finally {
            loading = false
        }
    }

    val comparator = rememberAppComparator(apps, sort)
    val filtered = remember(apps, search, showSystemApps, restricted, request.excludePackages, initialSelected, comparator) {
        val query = normalizeSettingSearch(search)
        apps.filter { app ->
            (query.isEmpty() || normalizeSettingSearch(app.appName).contains(query) ||
                normalizeSettingSearch(app.packageName).contains(query)) &&
                (!app.isSystemApp || showSystemApps || app.isEnabled) &&
                app.packageName !in request.excludePackages &&
                (app.packageName !in restricted || app.isEnabled)
        }.sortedWith(compareByDescending<NotificationApp> { it.packageName in initialSelected }.then(comparator))
    }
    val duplicateNames = remember(apps) { apps.groupingBy { it.appName }.eachCount() }
    val selectedKeys = remember(apps) { apps.filter { it.isEnabled }.mapTo(hashSetOf()) { it.packageName } }

    fun save(updated: List<NotificationApp>) {
        apps = updated
        if (mode is AppPickMode.Saved) {
            val selections = updated.map { AppSelection(it.packageName, it.isEnabled) }
            // Persist each explicit change in order, even if the sheet closes just after a tap.
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                withContext(NonCancellable) {
                    saveMutex.withLock {
                        withContext(Dispatchers.IO) {
                            runCatching { mode.save(context, selections) }
                                .onFailure { android.util.Log.e("AppPickerSheet", "Unable to save selected apps", it) }
                        }
                    }
                }
            }
        }
    }
    fun toggle(app: NotificationApp, enabled: Boolean) {
        if (mode is AppPickMode.Single) {
            mode.onPick(app)
            onDismissRequest()
        } else {
            if (mode is AppPickMode.Saved) mode.onToggle?.invoke(context, app.packageName, enabled)
            save(apps.map { if (it.packageName == app.packageName) it.copy(isEnabled = enabled) else it })
        }
    }

    NeslandSelectionSheetFrame(
        title = request.title,
        onDismissRequest = onDismissRequest,
        fullHeight = true,
        listState = listState,
        listModifier = Modifier.testTag("unified_app_picker"),
        titleAction = {
            AppSortChip(sort, onSelect = {
                sort = it
                settings.putString(SettingsRepository.KEY_APP_PICKER_SORT, it.name)
                scope.launch { listState.scrollToItem(0) }
            })
        },
        footer = if (mode is AppPickMode.Draft) {
            {
                NeslandSelectionConfirmFooter(
                    confirmLabel = stringResource(R.string.island_rule_selection_done),
                    confirmLabelRes = R.string.island_rule_selection_done,
                    enabled = !loading,
                    onConfirm = { mode.onDone(selectedKeys); onDismissRequest() },
                )
            }
        } else null,
    ) {
        if (headerContent != null) item(key = "header") {
            Column(Modifier.padding(bottom = 16.dp)) { headerContent() }
        }
        item(key = "search") {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NeslandSelectionSearch(search, { search = it }, stringResource(R.string.label_search), Modifier.weight(1f))
                if (request.showInvert && mode !is AppPickMode.Single) IconButton(
                    enabled = !loading && filtered.isNotEmpty(),
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        val changed = invertVisibleAppSelections(
                            apps.map { AppSelection(it.packageName, it.isEnabled) },
                            filtered.mapTo(hashSetOf()) { it.packageName },
                        ).associate { it.packageName to it.isEnabled }
                        save(apps.map { it.copy(isEnabled = changed.getValue(it.packageName)) })
                    },
                ) {
                    Icon(painterResource(R.drawable.rounded_invert_colors_24), stringResource(R.string.action_invert_selection), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (!request.restrictSystemApps && request.allowSystemApps) item(key = "system_toggle") {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 16.dp)
                    .clip(RoundedCornerShape(16.dp)).clickable {
                        HapticUtil.performVirtualKeyHaptic(view)
                        showSystemApps = !showSystemApps
                    }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painterResource(R.drawable.rounded_settings_24), contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                TranslatableText(R.string.toggle_show_system_apps, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                Switch(showSystemApps, onCheckedChange = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    showSystemApps = it
                })
            }
        }
        if (request.emptyLabel != null && !loading) item(key = "unrestricted") {
            AppToggleItem(
                title = request.emptyLabel,
                isChecked = selectedKeys.isEmpty(),
                showToggle = mode !is AppPickMode.Single,
                singleSelection = mode is AppPickMode.Single,
                modifier = Modifier.padding(bottom = 8.dp).clip(MaterialTheme.shapes.large),
                onCheckedChange = {
                    when (mode) {
                        is AppPickMode.Single -> { mode.onPick(null); onDismissRequest() }
                        else -> save(apps.map { it.copy(isEnabled = false) })
                    }
                },
            )
        }
        if (loading) item(key = "loading") {
            Row(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalArrangement = Arrangement.Center) { LoadingIndicator() }
        } else if (filtered.isEmpty()) item(key = "empty") {
            TranslatableText(stringResId = R.string.app_picker_empty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
        } else {
            itemsIndexed(filtered, key = { _, app -> "app:" + app.packageName }) { index, app ->
                val top = if (index == 0) 24.dp else 0.dp
                val bottom = if (index == filtered.lastIndex) 24.dp else 0.dp
                AppToggleItem(
                    icon = app.icon,
                    title = app.appName,
                    packageName = app.packageName,
                    isSystemApp = app.isSystemApp,
                    description = app.packageName.takeIf { (duplicateNames[app.appName] ?: 0) > 1 },
                    isChecked = app.isEnabled,
                    showToggle = mode !is AppPickMode.Single,
                    singleSelection = mode is AppPickMode.Single,
                    modifier = Modifier.padding(bottom = if (index == filtered.lastIndex) 16.dp else 2.dp)
                        .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)),
                    onCheckedChange = { toggle(app, it) },
                )
            }
        }
    }
}
