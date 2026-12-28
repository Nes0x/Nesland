package com.sameerasw.essentials.ui.features.display.actions

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.diy.Action
import com.sameerasw.essentials.domain.diy.ActionRegistry
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.components.CategoryExpandableSection
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.SingleAppSelectionSheet
import com.sameerasw.essentials.ui.features.automation.components.ActionPickerHeader
import com.sameerasw.essentials.ui.features.automation.components.copyAction
import com.sameerasw.essentials.ui.features.system.RemapActionItem
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.viewmodels.MainViewModel

@Composable
fun GestureActionPickerSheet(
    viewModel: MainViewModel,
    currentAction: Action?,
    onActionSelected: (Action?) -> Unit,
    onPickerClosed: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

    var showPicker by remember { mutableStateOf(true) }
    var showFlashlightOptions by remember { mutableStateOf(false) }
    var showOpenAppSettings by remember { mutableStateOf(false) }
    var showPermissionSheet by remember { mutableStateOf(false) }
    var permissionKeysToShow by remember { mutableStateOf<List<String>>(emptyList()) }
    var permissionFeatureTitle by remember { mutableStateOf<Any>("") }

    val anyOpen = showPicker || showFlashlightOptions || showOpenAppSettings || showPermissionSheet
    LaunchedEffect(anyOpen) {
        if (!anyOpen) onPickerClosed()
    }
    if (!anyOpen) return

    fun getMissingPermissionsHelper(action: Action?): List<String> {
        if (action == null) return emptyList()
        val resolvedPermissions = action.permissions.map { permKey ->
            if (permKey == "SHIZUKU" || permKey == "ROOT") {
                if (ShellUtils.isRootEnabled(context)) "ROOT" else "SHIZUKU"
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
                else -> false
            }
        }
    }

    if (showPicker) {
        EssentialsBottomSheet(
            onDismissRequest = { showPicker = false },
            scrollState = rememberScrollState(),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ActionPickerHeader(
                    categories = remember { ActionRegistry.getCategories() },
                    onPaste = { action ->
                        showPicker = false
                        onActionSelected(action)
                        val missing = getMissingPermissionsHelper(action)
                        if (missing.isNotEmpty()) {
                            permissionKeysToShow = missing
                            permissionFeatureTitle = action.title
                            showPermissionSheet = true
                        }
                    },
                ) {
                    TranslatableText(
                        stringResId = R.string.duo_action_pick_title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                RoundedCardContainer(spacing = 2.dp) {
                    RemapActionItem(
                        title = stringResource(R.string.duo_action_none),
                        isSelected = currentAction == null,
                        onClick = {
                            onActionSelected(null)
                            showPicker = false
                        },
                        iconRes = R.drawable.rounded_do_not_disturb_on_24,
                    )
                }

                val actionCategories = remember {
                    ActionRegistry.getCategories()
                }

                var expandedActionCategory by remember {
                    mutableStateOf<Int?>(
                        actionCategories.firstOrNull { category ->
                            category.actions.any { currentAction != null && it::class == currentAction::class }
                        }?.titleRes ?: actionCategories.firstOrNull()?.titleRes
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
                    ) {
                        category.actions.forEach { action ->
                            val resolvedAction =
                                if (currentAction != null && currentAction::class == action::class) currentAction else action
                            val isSelected =
                                currentAction != null && currentAction::class == resolvedAction::class
                            val missing = getMissingPermissionsHelper(resolvedAction)
                            val needsTarget =
                                resolvedAction is Action.OpenApp && resolvedAction.packageName.isBlank()

                            fun showMissingPermissionSheet() {
                                permissionKeysToShow = missing
                                permissionFeatureTitle = resolvedAction.title
                                showPermissionSheet = true
                            }

                            RemapActionItem(
                                title = stringResource(resolvedAction.title),
                                iconRes = resolvedAction.icon,
                                isSelected = isSelected,
                                hasSettings = resolvedAction.isConfigurable ||
                                    resolvedAction is Action.ToggleFlashlight,
                                onClick = {
                                    showPicker = false
                                    if (needsTarget && missing.isEmpty()) {
                                        showOpenAppSettings = true
                                        return@RemapActionItem
                                    }
                                    onActionSelected(resolvedAction)
                                    if (missing.isNotEmpty()) {
                                        showMissingPermissionSheet()
                                    }
                                },
                                onCopyClick = { copyAction(context, resolvedAction) },
                                onRemoveClick = {
                                    showPicker = false
                                    onActionSelected(null)
                                },
                                onSettingsClick = {
                                    showPicker = false
                                    if (resolvedAction is Action.ToggleFlashlight) {
                                        showFlashlightOptions = true
                                        return@RemapActionItem
                                    }
                                    if (missing.isNotEmpty()) {
                                        showMissingPermissionSheet()
                                        return@RemapActionItem
                                    }

                                    if (resolvedAction is Action.OpenApp) showOpenAppSettings = true
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    if (showFlashlightOptions) {
        EssentialsBottomSheet(
            onDismissRequest = { showFlashlightOptions = false },
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TranslatableText(
                    stringResId = R.string.flashlight_options_title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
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
                    modifier = Modifier.translationEditTarget(R.string.action_done)
                        .fillMaxWidth(),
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
            },
        )
    }

    if (showPermissionSheet) {
        val permissionItems = PermissionUIHelper.getPermissionItems(
            permissionKeysToShow,
            context,
            viewModel,
        )
        if (permissionItems.isNotEmpty()) {
            PermissionsBottomSheet(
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
