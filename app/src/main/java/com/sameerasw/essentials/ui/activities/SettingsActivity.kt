/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Application Activities
 * File: SettingsActivity.kt
 * Description: Compact Nesland app settings, grouped by category.
 */

package com.sameerasw.essentials

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import pl.nes0x.islandkit.cards.ui.R as KitR
import com.sameerasw.essentials.ui.core.cards.MessageDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.components.ForceMobileLayoutToggleItem
import com.sameerasw.essentials.ui.components.ClearWhatsNewItem
import com.sameerasw.essentials.ui.state.WhatsNewState
import com.sameerasw.essentials.ui.components.dialogs.AboutSection
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.cards.PermissionCard
import com.sameerasw.essentials.ui.core.cards.SettingsIconBadge
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.AppColorPicker
import com.sameerasw.essentials.ui.core.pickers.LanguagePicker
import com.sameerasw.essentials.translation.TranslationSettingsSheet
import com.sameerasw.essentials.ui.core.pickers.PrivilegedModePicker
import com.sameerasw.essentials.ui.core.sheets.HiddenDebuggingHelpBottomSheet
import com.sameerasw.essentials.ui.core.sheets.InstructionsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.ResetAllInfoBottomSheet
import com.sameerasw.essentials.ui.core.sheets.CrashReportsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.UpdateBottomSheet
import com.sameerasw.essentials.ui.features.consciousgate.HoldToContinueButton
import com.sameerasw.essentials.ui.features.system.AutoBackupSetting
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import com.sameerasw.essentials.ui.modifiers.linkKey
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.navigation.AppRoutes
import com.sameerasw.essentials.ui.state.MarqueeSpeed
import com.sameerasw.essentials.utils.AppResetHelper
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.utils.ShizukuUtils
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.ui.design.TemperatureUnitPicker
import pl.nes0x.nesland.ui.design.NeslandRootContent
import pl.nes0x.nesland.ui.design.NeslandWhatsNewSheet
import pl.nes0x.nesland.ui.design.NeslandDisclosure
import pl.nes0x.nesland.ui.design.NeslandDisclosureChevron
import pl.nes0x.nesland.ui.design.NeslandSectionGroup
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.design.NeslandNavRow
import pl.nes0x.nesland.ui.design.NeslandSectionHeader
import pl.nes0x.nesland.ui.onboarding.EssentialsConflictNotice
import pl.nes0x.nesland.ui.onboarding.rememberEssentialsInstallation
import pl.nes0x.nesland.compatibility.CompatibilitySettingsSheet
import pl.nes0x.nesland.compatibility.rememberCompatibilityConfig
import pl.nes0x.nesland.config.BackupAction
import pl.nes0x.nesland.config.NeslandBackupWorkflow
import pl.nes0x.nesland.R

private fun Modifier.settingRow(
    key: String,
    current: String?,
): Modifier =
    linkKey(key, AppSettingsRegistry.FEATURE_KEY)
        .whatsNewSetting(key, WhatsNewRegistry.SETTINGS)
        .linkKey(key).highlight(current == key)

/** The localized action and its deep link belong to the entire button, including the icon and padding. */
@Composable
internal fun SettingsUpdateButton(
    version: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val updateLabel = if (version.isNullOrEmpty()) R.string.action_check_for_updates else R.string.action_update_to_version
    CopyLinkHost(
        modifier = modifier.fillMaxWidth().height(44.dp),
        title = updateLabel,
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 14.dp),
        ) {
            Icon(painterResource(R.drawable.rounded_mobile_arrow_down_24), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (version.isNullOrEmpty()) stringResource(updateLabel) else stringResource(updateLabel, version),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun permissionKey(
    context: android.content.Context,
    title: Any,
): String =
    AppSettingsRegistry.PERMISSION_PREFIX +
        when (title) {
            is Int -> context.resources.getResourceEntryName(title)
            else -> title.toString().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        }

class SettingsActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        AppRoutes.redirectToMain(this)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    viewModel: MainViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    expandPermissionsInitial: Boolean = false,
    tabNameInToolbar: Boolean = false,
    highlightSetting: String? = null,
    onOpenTutorial: () -> Unit,
    onOpenEssentialsMigration: () -> Unit,
) {
    val context = LocalContext.current
    val essentialsInstallation = rememberEssentialsInstallation()
    val view = LocalView.current
    val isAccessibilityEnabled by viewModel.isAccessibilityEnabled
    val isWriteSecureSettingsEnabled by viewModel.isWriteSecureSettingsEnabled
    val isPostNotificationsEnabled by viewModel.isPostNotificationsEnabled
    val isReadPhoneStateEnabled by viewModel.isReadPhoneStateEnabled
    val isShizukuPermissionGranted by viewModel.isShizukuPermissionGranted
    val isShizukuAvailable by viewModel.isShizukuAvailable
    val isOverlayPermissionGranted by viewModel.isOverlayPermissionGranted
    val isNotificationListenerEnabled by viewModel.isNotificationListenerEnabled
    val isWriteSettingsEnabled by viewModel.isWriteSettingsEnabled
    val isNotificationPolicyAccessGranted by viewModel.isNotificationPolicyAccessGranted
    val isLocationPermissionGranted by viewModel.isLocationPermissionGranted
    val isBackgroundLocationPermissionGranted by viewModel.isBackgroundLocationPermissionGranted
    val isDeviceAdminEnabled by viewModel.isDeviceAdminEnabled
    val isCalendarPermissionGranted by viewModel.isCalendarPermissionGranted
    val isUsageStatsPermissionGranted by viewModel.isUsageStatsPermissionGranted
    val isSensitiveNotificationsGranted by viewModel.isSensitiveNotificationsGranted
    val isDeveloperModeEnabled by viewModel.isDeveloperModeEnabled
    val isAutoUpdateEnabled by viewModel.isAutoUpdateEnabled
    val isUpdateNotificationEnabled by viewModel.isUpdateNotificationEnabled
    val updateInfo by viewModel.updateInfo
    val isUpdateAvailable by viewModel.isUpdateAvailable

    var isPermissionsExpanded by rememberSaveable { mutableStateOf(expandPermissionsInitial) }
    var isAdvancedExpanded by rememberSaveable { mutableStateOf(highlightSetting == AppSettingsRegistry.API) }
    val compatibilityConfig = rememberCompatibilityConfig()
    var showTranslationSheet by rememberSaveable { mutableStateOf(highlightSetting == AppSettingsRegistry.TRANSLATION) }
    var showCompatibilitySheet by rememberSaveable { mutableStateOf(highlightSetting == AppSettingsRegistry.COMPATIBILITY) }
    var showInstructionsSheet by remember { mutableStateOf(highlightSetting?.startsWith("guide_") == true) }
    LaunchedEffect(highlightSetting, expandPermissionsInitial) {
        if (expandPermissionsInitial || highlightSetting == AppSettingsRegistry.PERMISSIONS || highlightSetting == AppSettingsRegistry.PRIVILEGED_MODE || highlightSetting?.startsWith(AppSettingsRegistry.PERMISSION_PREFIX) == true) isPermissionsExpanded = true
        if (highlightSetting in setOf(AppSettingsRegistry.API, AppSettingsRegistry.HIDDEN_DEBUGGING, AppSettingsRegistry.USAGE_ACCESS, "advanced_shizuku_token")) isAdvancedExpanded = true
        if (highlightSetting?.startsWith("guide_") == true) showInstructionsSheet = true
        if (highlightSetting == AppSettingsRegistry.COMPATIBILITY) showCompatibilitySheet = true
        if (highlightSetting == AppSettingsRegistry.TRANSLATION) showTranslationSheet = true
    }
    var showUpdateSheet by remember { mutableStateOf(false) }
    var showWhatsNewSheet by rememberSaveable { mutableStateOf(false) }
    var showResetAllInfo by remember { mutableStateOf(false) }
    var showCrashReports by remember { mutableStateOf(false) }
    var showPresetCatalog by remember { mutableStateOf(false) }
    var backupAction by rememberSaveable { mutableStateOf<BackupAction?>(null) }
    var showHiddenDebuggingHelpSheet by remember { mutableStateOf(false) }
    var showShizukuHelp by remember { mutableStateOf(false) }

    if (showTranslationSheet) TranslationSettingsSheet(onDismiss = { showTranslationSheet = false })
    if (showCompatibilitySheet) {
        CompatibilitySettingsSheet(
            accessibilityEnabled = isAccessibilityEnabled,
            onDismiss = { showCompatibilitySheet = false },
        )
    }
    if (showWhatsNewSheet) {
        NeslandWhatsNewSheet(
            summary = remember(showWhatsNewSheet) { WhatsNewState.replaySummary(context) },
            onDismiss = {
                viewModel.completeWhatsNew(context)
                showWhatsNewSheet = false
            },
        )
    }
    if (showUpdateSheet) {
        UpdateBottomSheet(
            updateInfo = updateInfo,
            isChecking = viewModel.isCheckingUpdate.value,
            onDismissRequest = { showUpdateSheet = false },
        )
    }
    if (showInstructionsSheet) {
        InstructionsBottomSheet(
            onDismissRequest = { showInstructionsSheet = false },
            highlightSetting = highlightSetting,
        )
    }
    if (showResetAllInfo) {
        ResetAllInfoBottomSheet(onDismissRequest = { showResetAllInfo = false })
    }
    if (showPresetCatalog) {
        pl.nes0x.nesland.config.PresetCatalogDialog(
            onDismiss = { showPresetCatalog = false },
            onApplied = { viewModel.check(context) },
        )
    }
    backupAction?.let { action ->
        NeslandBackupWorkflow(action, onDismiss = { backupAction = null },
            onApplied = { viewModel.check(context) }, onEssentialsMigration = onOpenEssentialsMigration)
    }
    if (showCrashReports) {
        CrashReportsBottomSheet(onDismissRequest = { showCrashReports = false })
    }
    if (showHiddenDebuggingHelpSheet) {
        HiddenDebuggingHelpBottomSheet(
            onDismissRequest = { showHiddenDebuggingHelpSheet = false },
            onAutoDetected = { viewModel.setHiddenDebuggingSupport(true) },
        )
    }
    if (showShizukuHelp) {
        MessageDialog(stringResource(R.string.ns_shizuku_help_desc), messageRes = R.string.ns_shizuku_help_desc) { showShizukuHelp = false }
    }

    @Composable
    fun ExpandableHeader(
        title: String,
        expanded: Boolean,
        onToggle: () -> Unit,
        key: String,
        iconRes: Int,
    ) {
        RoundedCardContainer {
            IconToggleItem(
                pastelIcon = true,
                iconRes = iconRes,
                title = title,
                showToggle = false,
                onClick = onToggle,
                trailingContent = {
                    NeslandDisclosureChevron(
                        expanded = expanded,
                        contentDescription = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                        size = 20.dp,
                    )
                },
                modifier = Modifier.settingRow(key, highlightSetting),
            )
        }
    }

    NeslandRootContent(
        contentPadding = contentPadding,
        modifier = modifier,
        horizontalPadding = NeslandTokens.ScreenPadding,
    ) {
        // Permissions
        NeslandSectionGroup(spacing = 0.dp) {
            ExpandableHeader(
                title = stringResource(R.string.settings_section_permissions),
                expanded = isPermissionsExpanded,
                onToggle = { isPermissionsExpanded = !isPermissionsExpanded },
                key = AppSettingsRegistry.PERMISSIONS,
                iconRes = R.drawable.rounded_shield_24,
            )
            NeslandDisclosure(expanded = isPermissionsExpanded, topGap = NeslandTokens.SectionContentSpacing) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val permissionItems =
                        remember(
                            isAccessibilityEnabled,
                            isWriteSecureSettingsEnabled,
                            isShizukuPermissionGranted,
                            isShizukuAvailable,
                            isReadPhoneStateEnabled,
                            isPostNotificationsEnabled,
                            isOverlayPermissionGranted,
                            isNotificationListenerEnabled,
                            isWriteSettingsEnabled,
                            isNotificationPolicyAccessGranted,
                            isUsageStatsPermissionGranted,
                            isLocationPermissionGranted,
                            isBackgroundLocationPermissionGranted,
                            isCalendarPermissionGranted,
                            isSensitiveNotificationsGranted,
                        ) {
                            PermissionUIHelper.getAllPermissionItems(context, viewModel, context as? ComponentActivity)
                        }
                    permissionItems.forEach { item ->
                        PermissionCard(
                            modifier = Modifier.settingRow(permissionKey(context, item.title), highlightSetting),
                            iconRes = item.iconRes,
                            title = item.title,
                            dependentFeatures = item.dependentFeatures,
                            actionLabel = item.actionLabel ?: R.string.perm_action_grant,
                            isGranted = item.isGranted,
                            onActionClick = { item.action?.invoke() },
                            secondaryActionLabel = item.secondaryActionLabel,
                            onSecondaryActionClick = item.secondaryAction,
                            shizukuActionLabel = item.shizukuActionLabel,
                            shizukuActionEnabled = item.shizukuActionEnabled,
                            onShizukuActionClick = item.shizukuAction,
                            instructions = item.instructions,
                            description = item.description,
                        )
                    }
                    RoundedCardContainer {
                        PrivilegedModePicker(
                            modifier = Modifier.settingRow(AppSettingsRegistry.PRIVILEGED_MODE, highlightSetting),
                            selectedMode = viewModel.privilegedMode.value,
                            onModeSelected = { viewModel.setPrivilegedMode(it, context) },
                        )
                    }
                }
            }
        }

        // Compatibility mode is separate from permissions and only controls Nesland.
        NeslandSectionGroup(spacing = 0.dp) {
            RoundedCardContainer {
                NeslandNavRow(
                    title = stringResource(R.string.compatibility_title),
                    titleRes = R.string.compatibility_title,
                    description = stringResource(
                        if (compatibilityConfig.manualPaused) R.string.compatibility_manual_paused_status
                        else R.string.compatibility_summary,
                    ),
                    iconRes = R.drawable.rounded_shield_lock_24,
                    pastelIcon = true,
                    onClick = { showCompatibilitySheet = true },
                    modifier = Modifier.settingRow(AppSettingsRegistry.COMPATIBILITY, highlightSetting),
                )
            }
        }

        // App interface
        NeslandSectionGroup {
            NeslandSectionHeader(stringResource(R.string.ux_settings_interface_title))
            RoundedCardContainer {
                val appColorSeed by viewModel.appColorSeed
                val appColorStyle by viewModel.appColorStyle
                val appColorVariant by viewModel.appColorVariant
                AppColorPicker(
                    pastelIcon = true,
                    selectedSeed = appColorSeed,
                    selectedStyle = appColorStyle,
                    selectedVariant = appColorVariant,
                    onVariantSelected = { viewModel.setAppColorVariant(it) },
                    onSelected = { seed, style -> viewModel.setAppColor(seed, style) },
                    modifier = Modifier.settingRow(AppSettingsRegistry.APP_COLOR, highlightSetting),
                )
                val appLanguage by viewModel.appLanguage
                LanguagePicker(
                    pastelIcon = true,
                    selectedLanguageCode = appLanguage,
                    onLanguageSelected = { viewModel.setAppLanguage(it) },
                    modifier = Modifier.settingRow(AppSettingsRegistry.LANGUAGE, highlightSetting),
                )
                TemperatureUnitPicker(Modifier.settingRow(AppSettingsRegistry.TEMPERATURE_UNIT, highlightSetting))
                NeslandNavRow(
                    title = stringResource(KitR.string.local_translation_title),
                    titleRes = KitR.string.local_translation_title,
                    description = stringResource(KitR.string.local_translation_summary),
                    descriptionRes = KitR.string.local_translation_summary,
                    iconRes = KitR.drawable.rounded_translate_24,
                    pastelIcon = true,
                    onClick = { showTranslationSheet = true },
                    modifier = Modifier.settingRow(AppSettingsRegistry.TRANSLATION, highlightSetting),
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_format_size_24,
                    title = stringResource(R.string.setting_use_system_font_title),
                    titleRes = R.string.setting_use_system_font_title,
                    isChecked = viewModel.useSystemFont.value,
                    onCheckedChange = { viewModel.setUseSystemFont(it) },
                    modifier = Modifier.settingRow(AppSettingsRegistry.SYSTEM_FONT, highlightSetting),
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_invert_colors_24,
                    title = stringResource(R.string.setting_pitch_black_theme_title),
                    titleRes = R.string.setting_pitch_black_theme_title,
                    modifier = Modifier.settingRow(AppSettingsRegistry.PITCH_BLACK_THEME, highlightSetting),
                    isChecked = viewModel.isPitchBlackThemeEnabled.value,
                    onCheckedChange = { viewModel.setPitchBlackThemeEnabled(it, context) },
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_handyman_24,
                    title = stringResource(R.string.setting_show_tools_title),
                    titleRes = R.string.setting_show_tools_title,
                    description = stringResource(R.string.setting_show_tools_desc),
                    descriptionRes = R.string.setting_show_tools_desc,
                    modifier = Modifier.settingRow(AppSettingsRegistry.SHOW_TOOLS, highlightSetting),
                    isChecked = viewModel.showTools.value,
                    onCheckedChange = { viewModel.setShowToolsEnabled(it) },
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_swipe_right_alt_24,
                    title = stringResource(R.string.setting_app_navigation_swipe_title),
                    titleRes = R.string.setting_app_navigation_swipe_title,
                    description = stringResource(R.string.setting_app_navigation_swipe_desc),
                    descriptionRes = R.string.setting_app_navigation_swipe_desc,
                    modifier = Modifier.settingRow(AppSettingsRegistry.APP_NAVIGATION_SWIPE, highlightSetting),
                    isChecked = viewModel.isSwipeTabsEnabled.value,
                    onCheckedChange = viewModel::setSwipeTabsEnabled,
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_compare_arrows_24,
                    title = stringResource(R.string.setting_builder_step_swipe_title),
                    titleRes = R.string.setting_builder_step_swipe_title,
                    description = stringResource(R.string.setting_builder_step_swipe_desc),
                    descriptionRes = R.string.setting_builder_step_swipe_desc,
                    modifier = Modifier.settingRow(AppSettingsRegistry.BUILDER_STEP_SWIPE, highlightSetting),
                    isChecked = viewModel.isBuilderStepSwipeEnabled.value,
                    onCheckedChange = viewModel::setBuilderStepSwipeEnabled,
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_settings_motion_mode_24,
                    title = stringResource(R.string.label_reduced_visual_cost),
                    titleRes = R.string.label_reduced_visual_cost,
                    description = stringResource(R.string.reduced_visual_cost_summary),
                    descriptionRes = R.string.reduced_visual_cost_summary,
                    helpText = stringResource(R.string.desc_reduced_visual_cost),
                    helpTextRes = R.string.desc_reduced_visual_cost,
                    modifier = Modifier.settingRow(AppSettingsRegistry.REDUCED_VISUAL_COST, highlightSetting),
                    isChecked = viewModel.isReducedVisualCost.value,
                    onCheckedChange = { viewModel.setReducedVisualCost(it) },
                )
                ConfigSliderItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_speed_24,
                    titleRes = R.string.label_marquee_speed,
                    modifier = Modifier.settingRow(AppSettingsRegistry.MARQUEE_SPEED, highlightSetting),
                    value = MarqueeSpeed.multiplier,
                    onValueChange = { viewModel.setMarqueeSpeed(it) },
                    valueRange = MarqueeSpeed.RANGE,
                    steps = 10,
                    increment = 0.25f,
                    valueFormatter = { "%.2fx".format(it) },
                )
            }

        }

        // Updates (Nesland repository only)
        NeslandSectionGroup {
            NeslandSectionHeader(stringResource(R.string.ns_settings_updates))
            RoundedCardContainer {
                LaunchedEffect(isAutoUpdateEnabled) {
                    if (isAutoUpdateEnabled && updateInfo == null) viewModel.checkForUpdates(context)
                }
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_mobile_check_24,
                    title = stringResource(R.string.label_auto_check_updates),
                    titleRes = R.string.label_auto_check_updates,
                    modifier = Modifier.settingRow(AppSettingsRegistry.AUTO_CHECK_UPDATES, highlightSetting),
                    isChecked = isAutoUpdateEnabled,
                    onCheckedChange = { viewModel.setAutoUpdateEnabled(it, context) },
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_notifications_unread_24,
                    title = stringResource(R.string.label_notify_new_updates),
                    titleRes = R.string.label_notify_new_updates,
                    modifier = Modifier.settingRow(AppSettingsRegistry.UPDATE_NOTIFICATIONS, highlightSetting),
                    isChecked = isUpdateNotificationEnabled,
                    onCheckedChange = { viewModel.setUpdateNotificationEnabled(it, context) },
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_auto_awesome_24,
                    title = stringResource(R.string.whats_new_summary_title),
                    titleRes = R.string.whats_new_summary_title,
                    description = stringResource(R.string.whats_new_summary_setting_desc),
                    descriptionRes = R.string.whats_new_summary_setting_desc,
                    modifier = Modifier.settingRow(AppSettingsRegistry.WHATS_NEW_SUMMARY, highlightSetting),
                    showToggle = false,
                    onClick = { showWhatsNewSheet = true },
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_auto_awesome_24,
                    title = stringResource(R.string.whats_new_highlights_title),
                    titleRes = R.string.whats_new_highlights_title,
                    description = stringResource(R.string.whats_new_highlights_desc),
                    descriptionRes = R.string.whats_new_highlights_desc,
                    modifier = Modifier.settingRow(AppSettingsRegistry.SHOW_WHATS_NEW_HIGHLIGHTS, highlightSetting),
                    isChecked = WhatsNewState.showHighlights,
                    onCheckedChange = { WhatsNewState.setShowHighlights(context, it) },
                )
                ClearWhatsNewItem(
                    pastelIcon = true,
                    modifier = Modifier.settingRow(AppSettingsRegistry.CLEAR_WHATS_NEW, highlightSetting),
                )
                Box(Modifier.fillMaxWidth().padding(8.dp)) {
                    SettingsUpdateButton(
                        version = updateInfo?.versionName.takeIf { isUpdateAvailable },
                        modifier = Modifier.settingRow(AppSettingsRegistry.CHECK_FOR_UPDATES, highlightSetting),
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.checkForUpdates(context, manual = true)
                            showUpdateSheet = true
                        },
                    )
                }
            }
        }

        // Backup
        NeslandSectionGroup {
            NeslandSectionHeader(stringResource(R.string.ns_settings_backup), modifier = Modifier.settingRow(AppSettingsRegistry.BACKUP, highlightSetting))
            RoundedCardContainer {
                NeslandNavRow(
                    pastelIcon = true,
                    title = stringResource(R.string.preset_catalog_title),
                    titleRes = R.string.preset_catalog_title,
                    description = stringResource(R.string.preset_catalog_summary),
                    descriptionRes = R.string.preset_catalog_summary,
                    iconRes = R.drawable.rounded_settings_24,
                    modifier = Modifier.settingRow("backup_presets", highlightSetting),
                    onClick = { showPresetCatalog = true },
                )
                NeslandNavRow(
                    pastelIcon = true,
                    title = stringResource(R.string.backup_save_title),
                    titleRes = R.string.backup_save_title,
                    description = stringResource(R.string.backup_save_summary),
                    descriptionRes = R.string.backup_save_summary,
                    iconRes = R.drawable.rounded_vertical_align_top_24,
                    modifier = Modifier.settingRow(AppSettingsRegistry.BACKUP_EXPORT, AppSettingsRegistry.canonicalBackupKey(highlightSetting)),
                    onClick = { backupAction = BackupAction.SAVE },
                )
                NeslandNavRow(
                    pastelIcon = true,
                    title = stringResource(R.string.backup_load_title),
                    titleRes = R.string.backup_load_title,
                    description = stringResource(R.string.backup_load_summary),
                    descriptionRes = R.string.backup_load_summary,
                    iconRes = R.drawable.rounded_vertical_align_bottom_24,
                    modifier = Modifier.settingRow(AppSettingsRegistry.BACKUP_IMPORT, AppSettingsRegistry.canonicalBackupKey(highlightSetting)),
                    onClick = { backupAction = BackupAction.LOAD },
                )
            }
            EssentialsConflictNotice(essentialsInstallation)
            RoundedCardContainer {
                // Reset options stay connected to the backup cards without a separate header.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceBright)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HoldToContinueButton(
                        waitTimeProgress = 1f,
                        onContinue = { AppResetHelper.resetAll(context) },
                        onHoldingChange = {},
                        modifier = Modifier.weight(1f),
                        holdDurationMillis = 3_000L,
                        holdLabelRes = R.string.settings_reset_all_hold,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        progressColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    val resetInfoTitle = stringResource(R.string.ns_settings_reset_info)
                    IconButton(
                        modifier = Modifier.settingRow("backup_reset_info", highlightSetting)
                            .semantics { contentDescription = resetInfoTitle },
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            showResetAllInfo = true
                        },
                    ) {
                        SettingsIconBadge(iconRes = R.drawable.rounded_help_24, colorKey = resetInfoTitle)
                    }
                }
            }
        }

        if (isDeveloperModeEnabled) {
            NeslandSectionGroup {
                NeslandSectionHeader(stringResource(R.string.label_developer_options))
                RoundedCardContainer {
                    AutoBackupSetting()
                    ForceMobileLayoutToggleItem(
                        pastelIcon = true,
                        modifier = Modifier.whatsNewSetting("force_mobile_layout", WhatsNewRegistry.SETTINGS),
                    )
                    IconToggleItem(
                        pastelIcon = true,
                        iconRes = R.drawable.rounded_refresh_24,
                        title = stringResource(R.string.action_restart_systemui),
                        titleRes = R.string.action_restart_systemui,
                        modifier = Modifier.settingRow(AppSettingsRegistry.RESTART_SYSTEMUI, highlightSetting),
                        showToggle = false,
                        onClick = {
                            Toast.makeText(context, context.getString(R.string.toast_onboarding_reset), Toast.LENGTH_SHORT).show()
                            viewModel.resetOnboarding(context)
                        },
                    )
                }
            }
        }

        // Help
        NeslandSectionGroup {
            NeslandSectionHeader(stringResource(R.string.ns_settings_help))
            RoundedCardContainer {
                NeslandNavRow(
                    pastelIcon = true,
                    title = stringResource(R.string.settings_tutorial_replay),
                    titleRes = R.string.settings_tutorial_replay,
                    description = stringResource(R.string.settings_tutorial_replay_desc),
                    descriptionRes = R.string.settings_tutorial_replay_desc,
                    modifier = Modifier.settingRow(AppSettingsRegistry.TUTORIAL_REPLAY, highlightSetting),
                    iconRes = R.drawable.rounded_school_24,
                    onClick = onOpenTutorial,
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_help_24,
                    title = stringResource(R.string.label_help_guide),
                    titleRes = R.string.label_help_guide,
                    modifier = Modifier.settingRow(AppSettingsRegistry.HELP_GUIDE, highlightSetting),
                    showToggle = false,
                    onClick = { showInstructionsSheet = true },
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_description_24,
                    title = stringResource(R.string.crash_reports_title),
                    titleRes = R.string.crash_reports_title,
                    modifier = Modifier.settingRow(AppSettingsRegistry.CRASH_REPORTS, highlightSetting),
                    showToggle = false,
                    onClick = { showCrashReports = true },
                )
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_bug_report_24,
                    title = stringResource(R.string.ns_settings_bug_report),
                    titleRes = R.string.ns_settings_bug_report,
                    modifier = Modifier.settingRow(AppSettingsRegistry.BUG_REPORT, highlightSetting),
                    showToggle = false,
                    onClick = {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/Nes0x/Nesland/issues"),
                            ),
                        )
                    },
                )
            }
        }

        // Advanced and API subcategory
        NeslandSectionGroup(spacing = 0.dp) {
            ExpandableHeader(
                title = stringResource(R.string.ns_settings_advanced),
                expanded = isAdvancedExpanded,
                onToggle = { isAdvancedExpanded = !isAdvancedExpanded },
                key = AppSettingsRegistry.API,
                iconRes = R.drawable.rounded_extension_24,
            )
            NeslandDisclosure(expanded = isAdvancedExpanded, topGap = NeslandTokens.SectionContentSpacing) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (viewModel.usesAuthToken.value) {
                        var tokenText by remember { mutableStateOf(viewModel.shizukuAuthToken.value) }
                        var isTokenVisible by remember { mutableStateOf(false) }
                        val tokenTitle = stringResource(R.string.ns_settings_shizuku_token)
                        RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    SettingsIconBadge(
                                        iconRes = R.drawable.rounded_key_24,
                                        colorKey = tokenTitle,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            tokenTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        TranslatableText(stringResId = R.string.ns_settings_shizuku_token_desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                OutlinedTextField(
                                    value = tokenText,
                                    onValueChange = { tokenText = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = { TranslatableText(stringResId = R.string.ns_settings_shizuku_token_label) },
                                    visualTransformation = if (isTokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        Row {
                                            IconButton(onClick = { isTokenVisible = !isTokenVisible }) {
                                                Icon(
                                                    painterResource(if (isTokenVisible) R.drawable.rounded_visibility_24 else R.drawable.rounded_visibility_off_24),
                                                    contentDescription = stringResource(if (isTokenVisible) R.string.content_desc_hide_token else R.string.content_desc_show_token),
                                                )
                                            }
                                            IconButton(onClick = { showShizukuHelp = true }) {
                                                Icon(painterResource(R.drawable.rounded_help_24), contentDescription = null)
                                            }
                                        }
                                    },
                                )
                                Button(
                                    onClick = {
                                        viewModel.setShizukuAuthToken(tokenText)
                                        HapticUtil.performUIHaptic(view)
                                        Toast.makeText(context, R.string.external_control_token_saved, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.translationEditTarget(R.string.action_save).fillMaxWidth(),
                                ) { Text(stringResource(R.string.action_save)) }
                            }
                        }
                    }
                    RoundedCardContainer {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_adb_24,
                            title = stringResource(R.string.setting_hidden_debugging_title),
                            titleRes = R.string.setting_hidden_debugging_title,
                            modifier = Modifier.settingRow(AppSettingsRegistry.HIDDEN_DEBUGGING, highlightSetting),
                            isChecked = viewModel.isHiddenDebuggingSupport.value,
                            onCheckedChange = { checked ->
                                viewModel.setHiddenDebuggingSupport(checked)
                                if (checked && !ShellUtils.hasPermission(context)) {
                                    if (ShizukuUtils.isShizukuAvailable()) {
                                        ShizukuUtils.requestPermission()
                                    } else {
                                        Toast.makeText(context, R.string.shizuku_not_running_desc, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onInfoClick = { showHiddenDebuggingHelpSheet = true },
                        )
                        IconToggleItem(
                            iconRes = R.drawable.rounded_data_usage_24,
                            title = stringResource(R.string.setting_use_usage_access_title),
                            titleRes = R.string.setting_use_usage_access_title,
                            modifier = Modifier.settingRow(AppSettingsRegistry.USAGE_ACCESS, highlightSetting),
                            description = stringResource(R.string.setting_use_usage_access_summary),
                            descriptionRes = R.string.setting_use_usage_access_summary,
                            helpText = stringResource(R.string.setting_use_usage_access_desc),
                            helpTextRes = R.string.setting_use_usage_access_desc,
                            isChecked = viewModel.isUseUsageAccess.value,
                            onCheckedChange = { viewModel.setUseUsageAccess(it, context) },
                        )
                    }
                }
            }
        }

        // About
        NeslandSectionGroup {
            NeslandSectionHeader(stringResource(R.string.ns_settings_about))
            AboutSection(
                modifier = Modifier.fillMaxWidth(),
                onAvatarLongClick = {
                    val newState = !isDeveloperModeEnabled
                    viewModel.setDeveloperModeEnabled(newState, context)
                    Toast.makeText(
                        context,
                        context.getString(if (newState) R.string.developer_options_enabled_toast else R.string.developer_options_disabled_toast),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
        }
    }
}
