/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Hardware Features
 * File: ActionSequenceEditor.kt
 * Description: Reusable editor for an ordered sequence of DIY actions (add, configure, reorder, remove).
 */

package com.sameerasw.essentials.ui.features.system

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import com.sameerasw.essentials.ui.state.WhatsNewState
import com.sameerasw.essentials.ui.modifiers.whatsNewGlow
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.diy.Action
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.core.pickers.SegmentedPicker
import com.sameerasw.essentials.domain.diy.ActionRegistry
import com.sameerasw.essentials.ui.components.CategoryExpandableSection
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.SingleAppSelectionSheet
import com.sameerasw.essentials.ui.features.automation.components.ActionContextMenu
import com.sameerasw.essentials.ui.features.automation.components.ActionPickerHeader
import com.sameerasw.essentials.ui.features.automation.components.copyAction
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.viewmodels.MainViewModel
import java.util.concurrent.atomic.AtomicLong
import sh.calvin.reorderable.ReorderableColumn
import androidx.compose.foundation.rememberScrollState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSequenceEditor(
    viewModel: MainViewModel,
    actions: List<Action>,
    onActionsChange: (List<Action>) -> Unit,
    screenOnOnly: Boolean,
    listKey: Any,
    emptyText: String,
    modifier: Modifier = Modifier,
    maxActions: Int = Int.MAX_VALUE,
    categories: List<ActionRegistry.ActionCategory>? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current

    var showFlashlightOptions by remember { mutableStateOf(false) }

    // Action Config Sheets State
    var showOpenAppSettings by remember { mutableStateOf(false) }
    var configAction by remember { mutableStateOf<Action?>(null) }
    var configIndex by remember { mutableStateOf<Int?>(null) }
    var showAddActionSheet by remember { mutableStateOf(false) }

    // Missing permission handling sheet
    var showPermissionSheet by remember { mutableStateOf(false) }
    var permissionKeysToShow by remember { mutableStateOf<List<String>>(emptyList()) }
    var permissionFeatureTitle by remember { mutableStateOf<Any>("") }

    fun getMissingPermissionsHelper(action: Action?): List<String> {
        if (action == null) return emptyList()
        val resolvedPermissions =
            action.permissions
                .map { permKey ->
                    if (permKey == "SHIZUKU" || permKey == "ROOT") {
                        if (com.sameerasw.essentials.utils.ShellUtils
                                .isRootEnabled(context)
                        ) {
                            "ROOT"
                        } else {
                            "SHIZUKU"
                        }
                    } else {
                        permKey
                    }
                }.distinct()

        return resolvedPermissions.filter { permKey ->
            when (permKey) {
                "SHIZUKU" -> !viewModel.isShizukuPermissionGranted.value
                "ROOT" -> !viewModel.isRootPermissionGranted.value
                "WRITE_SETTINGS" -> !viewModel.isWriteSettingsEnabled.value
                "NOTIFICATION_POLICY" -> !viewModel.isNotificationPolicyAccessGranted.value
                "WRITE_SECURE_SETTINGS" -> !viewModel.isWriteSecureSettingsEnabled.value
                "DRAW_OVERLAYS" -> !viewModel.isOverlayPermissionGranted.value
                "ACCESSIBILITY" -> !viewModel.isAccessibilityEnabled.value
                "POST_NOTIFICATIONS" -> !viewModel.isPostNotificationsEnabled.value
                else -> false
            }
        }
    }

    val rowIdCounter = remember { AtomicLong() }
    val rowIds = remember(listKey) { mutableListOf<Long>() }
    if (rowIds.size != actions.size) {
        rowIds.clear()
        actions.forEach { _ -> rowIds.add(rowIdCounter.getAndIncrement()) }
    }

    fun updateActions(newActions: List<Action>) = onActionsChange(newActions)

    val onActionSelected: (Action) -> Unit = { action ->
        val index = configIndex
        if (index != null && index in actions.indices) {
            updateActions(actions.toMutableList().apply { this[index] = action })
        }
    }

    fun showMissingPermissionSheet(
        action: Action,
        missing: List<String>,
    ) {
        permissionKeysToShow = missing
        permissionFeatureTitle = action.title
        showPermissionSheet = true
    }

    fun openActionSettings(
        index: Int,
        action: Action,
    ) {
        if (action is Action.ToggleFlashlight) {
            showFlashlightOptions = true
            return
        }
        val missing = getMissingPermissionsHelper(action)
        if (missing.isNotEmpty()) {
            showMissingPermissionSheet(action, missing)
            return
        }

        configIndex = index
        configAction = action
        if (action is Action.OpenApp) showOpenAppSettings = true
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RoundedCardContainer(spacing = 2.dp) {
            if (actions.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surfaceBright,
                                shape = RoundedCornerShape(MaterialTheme.shapes.extraSmall.bottomEnd),
                            ).padding(16.dp),
                )
            } else if (maxActions == 1) {
                val action = actions.first()
                RemapSequenceItem(
                    position = 1,
                    action = action,
                    isDragging = false,
                    hasSettings = hasActionSettings(action),
                    dragHandleModifier = Modifier,
                    showOrder = false,
                    onSettingsClick = { openActionSettings(0, action) },
                    onRemove = {
                        rowIds.clear()
                        updateActions(emptyList())
                    },
                )
                if (action is Action.CircleToSearch) {
                    CircleToSearchMethodCard(action) { updateActions(listOf(it)) }
                }
            } else {
                ReorderableColumn(
                    list = actions,
                    onSettle = { fromIndex, toIndex ->
                        rowIds.add(toIndex, rowIds.removeAt(fromIndex))
                        updateActions(
                            actions.toMutableList().apply { add(toIndex, removeAt(fromIndex)) },
                        )
                    },
                    onMove = { HapticUtil.performUIHaptic(view) },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) { index, action, isDragging ->
                    key(rowIds.getOrNull(index) ?: index) {
                        ReorderableItem {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                RemapSequenceItem(
                                    position = index + 1,
                                    action = action,
                                    isDragging = isDragging,
                                    hasSettings = hasActionSettings(action),
                                    dragHandleModifier = Modifier.draggableHandle(),
                                    showOrder = true,
                                    onSettingsClick = { openActionSettings(index, action) },
                                    onRemove = {
                                        if (index in rowIds.indices) rowIds.removeAt(index)
                                        updateActions(actions.toMutableList().apply { removeAt(index) })
                                    },
                                )
                                if (action is Action.CircleToSearch) {
                                    CircleToSearchMethodCard(action) { updated ->
                                        updateActions(actions.toMutableList().apply { this[index] = updated })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (actions.size < maxActions) {
                RemapAddActionItem(onClick = { showAddActionSheet = true })
            }
        }

        if (actions.size > 1) {
            TranslatableText(
                stringResId = R.string.button_remap_sequence_hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp),
            )
        }
    }

    if (showAddActionSheet) {
        RemapAddActionSheet(
            screenOnOnly = screenOnOnly,
            categories = categories,
            onDismiss = { showAddActionSheet = false },
            onActionPicked = { action ->
                showAddActionSheet = false
                val newIndex = actions.size
                rowIds.add(rowIdCounter.getAndIncrement())
                updateActions(actions + action)
                val missing = getMissingPermissionsHelper(action)
                if (missing.isNotEmpty()) {
                    showMissingPermissionSheet(action, missing)
                } else if (action.isConfigurable) {
                    openActionSettings(newIndex, action)
                }
            },
            onActionPasted = { action ->
                showAddActionSheet = false
                rowIds.add(rowIdCounter.getAndIncrement())
                updateActions(actions + action)
                val missing = getMissingPermissionsHelper(action)
                if (missing.isNotEmpty()) showMissingPermissionSheet(action, missing)
            },
        )
    }

    // Config Bottom Sheets
    if (showFlashlightOptions) {
        ModalBottomSheet(
            onDismissRequest = { showFlashlightOptions = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 32.dp, start = 16.dp, end = 16.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TranslatableText(
                    stringResId = R.string.flashlight_options_title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                RoundedCardContainer(spacing = 2.dp) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_blur_on_24,
                        title = stringResource(R.string.flashlight_fade_title),
                        titleRes = R.string.flashlight_fade_title,
                        description = stringResource(R.string.flashlight_fade_desc),
                        descriptionRes = R.string.flashlight_fade_desc,
                        isChecked = viewModel.isFlashlightFadeEnabled.value,
                        onCheckedChange = { viewModel.setFlashlightFadeEnabled(it, context) },
                    )

                    IconToggleItem(
                        iconRes = R.drawable.rounded_flashlight_on_24,
                        title = stringResource(R.string.flashlight_always_off_title),
                        titleRes = R.string.flashlight_always_off_title,
                        description = stringResource(R.string.flashlight_always_off_desc),
                        descriptionRes = R.string.flashlight_always_off_desc,
                        isChecked = viewModel.isFlashlightAlwaysTurnOffEnabled.value,
                        onCheckedChange = {
                            viewModel.setFlashlightAlwaysTurnOffEnabled(it, context)
                        },
                    )
                }

                Button(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        showFlashlightOptions = false
                    },
                    modifier =
                        Modifier.translationEditTarget(R.string.action_done)
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                ) { Text(stringResource(R.string.action_done)) }
            }
        }
    }

    if (showOpenAppSettings) {
        SingleAppSelectionSheet(
            includeSelf = true,
            onDismissRequest = { showOpenAppSettings = false },
            onAppSelected = { app ->
                val newAction = Action.OpenApp(packageName = app.packageName)
                onActionSelected(newAction)
                configAction = null
            },
        )
    }

    if (showPermissionSheet) {
        val permissionItems =
            com.sameerasw.essentials.utils.PermissionUIHelper.getPermissionItems(
                permissionKeysToShow,
                context,
                viewModel,
            )
        if (permissionItems.isNotEmpty()) {
            com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet(
                onDismissRequest = {
                    showPermissionSheet = false
                    permissionKeysToShow = emptyList()
                },
                featureTitle = permissionFeatureTitle,
                permissions = permissionItems,
            )
        }
    }
}

@Composable
private fun RemapSequenceItem(
    position: Int,
    action: Action,
    isDragging: Boolean,
    hasSettings: Boolean,
    dragHandleModifier: Modifier,
    showOrder: Boolean,
    onSettingsClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val title = stringResource(action.title)
    var showMenu by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(
                        color =
                            if (isDragging) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                MaterialTheme.colorScheme.surfaceBright
                            },
                        shape = RoundedCornerShape(MaterialTheme.shapes.extraSmall.bottomEnd),
                    ).combinedClickable(
                        onClick = {},
                        onLongClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            showMenu = true
                        },
                    ).padding(start = 4.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showOrder) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_drag_handle_24),
                    contentDescription = stringResource(R.string.content_desc_drag_reorder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        dragHandleModifier
                            .padding(8.dp)
                            .size(24.dp),
                )

                Text(
                    text = position.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Spacer(modifier = Modifier.size(8.dp))
            }

            Icon(
                painter = painterResource(id = action.icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (hasSettings) {
                IconButton(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        onSettingsClick()
                    },
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_settings_24),
                        contentDescription = stringResource(R.string.content_desc_settings),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        ActionContextMenu(
            expanded = showMenu,
            onDismiss = { showMenu = false },
            onCopy = { copyAction(context, action) },
            onRemove = onRemove,
        )
    }
}

@Composable
private fun RemapAddActionItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable {
                    HapticUtil.performUIHaptic(view)
                    onClick()
                }.background(
                    color = MaterialTheme.colorScheme.surfaceBright,
                    shape = RoundedCornerShape(MaterialTheme.shapes.extraSmall.bottomEnd),
                ).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(id = R.drawable.rounded_add_24),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        TranslatableText(
            stringResId = R.string.button_remap_add_action,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private val Action.whatsNewKey: String
    get() = "diy_action_${this::class.java.simpleName}"

@Composable
private fun RemapAddActionSheet(
    screenOnOnly: Boolean,
    categories: List<ActionRegistry.ActionCategory>?,
    onDismiss: () -> Unit,
    onActionPicked: (Action) -> Unit,
    onActionPasted: (Action) -> Unit,
) {
    val view = LocalView.current
    val actionCategories =
        remember(screenOnOnly, categories) { categories ?: ActionRegistry.getCategories(screenOnOnly = screenOnOnly) }
    var expandedActionCategory by remember(screenOnOnly) {
        mutableStateOf(actionCategories.firstOrNull()?.titleRes)
    }

    EssentialsBottomSheet(onDismissRequest = onDismiss, scrollState = rememberScrollState()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ActionPickerHeader(categories = actionCategories, onPaste = onActionPasted) {
                TranslatableText(
                    stringResId = R.string.button_remap_add_action,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 16.dp),
                )
            }

            actionCategories.forEach { category ->
                CategoryExpandableSection(
                    titleRes = category.titleRes,
                    itemCount = category.actions.size,
                    isExpanded = expandedActionCategory == category.titleRes,
                    onToggleExpand = {
                        expandedActionCategory =
                            if (expandedActionCategory == category.titleRes) null else category.titleRes
                    },
                    modifier =
                        Modifier.whatsNewGlow(
                            expandedActionCategory != category.titleRes &&
                                category.actions.any { WhatsNewState.isNewSetting(WhatsNewRegistry.SETTINGS, it.whatsNewKey) },
                        ),
                ) {
                    category.actions.forEach { action ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .whatsNewSetting(action.whatsNewKey, WhatsNewRegistry.SETTINGS)
                                    .clickable {
                                        HapticUtil.performUIHaptic(view)
                                        onActionPicked(action)
                                    }.background(
                                        color = MaterialTheme.colorScheme.surfaceBright,
                                        shape = RoundedCornerShape(MaterialTheme.shapes.extraSmall.bottomEnd),
                                    ).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = action.icon),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            TranslatableText(
                                stringResId = action.title,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleToSearchMethodCard(
    action: Action.CircleToSearch,
    onChange: (Action.CircleToSearch) -> Unit,
) {
    val labels =
        mapOf(
            Action.CircleToSearchMethod.ACCESSIBILITY to stringResource(R.string.diy_cts_method_accessibility),
            Action.CircleToSearchMethod.SHIZUKU to stringResource(R.string.diy_cts_method_shizuku),
        )
    SegmentedPicker(
        items = labels.keys.toList(),
        selectedItem = action.method,
        onItemSelected = { onChange(action.copy(method = it)) },
        labelProvider = { labels[it].orEmpty() },
        title = R.string.diy_cts_method_title,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun hasActionSettings(action: Action): Boolean =
    action.isConfigurable || action is Action.ToggleFlashlight || action is Action.LikeCurrentSong
