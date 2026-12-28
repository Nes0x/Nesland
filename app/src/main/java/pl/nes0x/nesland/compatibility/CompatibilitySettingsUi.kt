package pl.nes0x.nesland.compatibility

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.essentials.domain.model.AppSelection
import com.sameerasw.essentials.domain.model.NotificationApp
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import com.sameerasw.essentials.ui.core.cards.SettingsSectionDescription
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.AppSelectionSheet
import com.sameerasw.essentials.utils.AppUtil
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import pl.nes0x.nesland.ui.design.NeslandNavRow
import pl.nes0x.nesland.ui.design.NeslandSectionHeader
import pl.nes0x.nesland.ui.design.NeslandSelectionConfirmFooter
import pl.nes0x.nesland.ui.design.NeslandSelectionSheetFrame
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.design.SelectionOption
import pl.nes0x.nesland.ui.design.SelectionStyle

internal val compatibilityResumeDelayOptionsMs = listOf(0L, 1_000L, 3_000L, 5_000L)

/** A picker can omit an uninstalled package; changing other selections must not erase its policy. */
internal fun compatibilitySelectedPackages(
    configured: Set<String>,
    selections: List<AppSelection>,
): Set<String> =
    (configured - selections.map { it.packageName }.toSet()) +
        selections.filter { it.isEnabled }.map { it.packageName }

@Composable
internal fun rememberCompatibilityConfig(): CompatibilityConfig {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(CompatibilitySettings.preferencesName, Context.MODE_PRIVATE)
    }
    var config by remember(context) { mutableStateOf(CompatibilitySettings.read(context)) }
    DisposableEffect(context, prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            config = CompatibilitySettings.read(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        config = CompatibilitySettings.read(context)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LifecycleResumeEffect(context) {
        config = CompatibilitySettings.read(context)
        onPauseOrDispose {}
    }
    return config
}

@Composable
internal fun CompatibilitySettingsSheet(
    accessibilityEnabled: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val config = rememberCompatibilityConfig()
    val packages = config.apps.keys
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var delayPackage by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var confirmDisable by rememberSaveable { mutableStateOf(false) }
    var disableRequested by rememberSaveable { mutableStateOf(false) }
    var accessibilityConnected by remember { mutableStateOf(CompatibilityServiceControl.isOwnAccessibilityConnected()) }
    var appRefresh by remember { mutableStateOf(0) }
    var recoveryStatus by remember { mutableStateOf(CompatibilityRecoveryStatus.read(context)) }
    LaunchedEffect(accessibilityEnabled) {
        accessibilityConnected = CompatibilityServiceControl.isOwnAccessibilityConnected()
        if (accessibilityConnected) disableRequested = false
    }
    LifecycleResumeEffect(context) {
        accessibilityConnected = CompatibilityServiceControl.isOwnAccessibilityConnected()
        if (accessibilityConnected) disableRequested = false
        recoveryStatus = CompatibilityRecoveryStatus.read(context)
        appRefresh++
        onPauseOrDispose {}
    }

    val installedApps by produceState<Map<String, NotificationApp>>(emptyMap(), context, packages, appRefresh) {
        value = AppUtil.getAppsByPackageNames(context, packages.toList()).associateBy { it.packageName }
    }
    val orderedApps = remember(config.apps, installedApps) {
        config.apps.entries.sortedWith(compareBy<Map.Entry<String, CompatibilityAppPolicy>> {
            (installedApps[it.key]?.appName ?: it.key).lowercase()
        }.thenBy { it.key })
    }

    NeslandSelectionSheetFrame(
        title = stringResource(R.string.compatibility_title),
        titleRes = R.string.compatibility_title,
        onDismissRequest = onDismiss,
        fullHeight = true,
        footer = {
            NeslandSelectionConfirmFooter(
                confirmLabel = stringResource(R.string.action_done),
                confirmLabelRes = R.string.action_done,
                onConfirm = onDismiss,
            )
        },
    ) {
        item(key = "compatibility_intro") {
            SettingsSectionDescription(
                description = stringResource(R.string.compatibility_intro),
                descriptionRes = R.string.compatibility_intro,
                modifier = Modifier.padding(bottom = NeslandTokens.SectionContentSpacing),
            )
        }
        item(key = "compatibility_manual") {
            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_pause_24,
                    title = stringResource(R.string.compatibility_manual_pause),
                    titleRes = R.string.compatibility_manual_pause,
                    description = stringResource(R.string.compatibility_manual_pause_summary),
                    descriptionRes = R.string.compatibility_manual_pause_summary,
                    isChecked = config.manualPaused,
                    onCheckedChange = { CompatibilitySettings.setManualPaused(context, it) },
                )
            }
        }
        item(key = "compatibility_apps") {
            Column(
                Modifier.fillMaxWidth().padding(top = NeslandTokens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(NeslandTokens.SectionContentSpacing),
            ) {
                NeslandSectionHeader(stringResource(R.string.compatibility_apps_title))
                SettingsSectionDescription(
                    description = stringResource(R.string.compatibility_apps_summary),
                    descriptionRes = R.string.compatibility_apps_summary,
                )
                TranslatableText(stringResId = R.string.compatibility_suspend_accessibility_help,
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                RoundedCardContainer {
                    NeslandNavRow(
                        title = stringResource(R.string.compatibility_choose_apps),
                        titleRes = R.string.compatibility_choose_apps,
                        iconRes = R.drawable.rounded_apps_24,
                        onClick = { pickerOpen = true },
                    )
                }
                if (packages.isEmpty()) {
                    TranslatableText(stringResId = R.string.compatibility_no_apps,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(orderedApps, key = { "compatibility_app:" + it.key }) { (packageName, policy) ->
            // Always read the current policy on an edit; a simultaneous preference update must survive.
            val app = installedApps[packageName]
            CompatibilityAppCard(
                packageName = packageName,
                app = app,
                policy = policy,
                onEnabled = { enabled ->
                    CompatibilitySettings.read(context).apps[packageName]?.let { current ->
                        CompatibilitySettings.setPolicy(context, packageName, current.copy(enabled = enabled, suspendAccessibility = enabled))
                    }
                },
                onDelay = { delayPackage = packageName },
                onRemove = {
                    CompatibilitySettings.setApps(context, CompatibilitySettings.read(context).apps.keys - packageName)
                },
            )
        }
        item(key = "compatibility_accessibility") {
            Column(
                Modifier.fillMaxWidth().padding(vertical = NeslandTokens.SectionContentSpacing),
                verticalArrangement = Arrangement.spacedBy(NeslandTokens.SectionContentSpacing),
            ) {
                NeslandSectionHeader(stringResource(R.string.compatibility_accessibility_title))
                TranslatableText(stringResId = R.string.compatibility_accessibility_summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                RoundedCardContainer {
                    if (config.apps.values.any { it.enabled && it.suspendAccessibility }) {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_settings_accessibility_24,
                            title = stringResource(R.string.compatibility_preserve_other_services),
                            titleRes = R.string.compatibility_preserve_other_services,
                            description = stringResource(R.string.compatibility_preserve_other_services_summary),
                            descriptionRes = R.string.compatibility_preserve_other_services_summary,
                            infoText = stringResource(R.string.compatibility_preserve_other_services_help),
                            infoTextRes = R.string.compatibility_preserve_other_services_help,
                            isChecked = config.preserveOtherServicesOnRecovery,
                            onCheckedChange = { CompatibilitySettings.setPreserveOtherServicesOnRecovery(context, it) },
                        )
                    }
                    if (accessibilityConnected && !disableRequested) {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_settings_accessibility_24,
                            title = stringResource(R.string.compatibility_disable_accessibility),
                            titleRes = R.string.compatibility_disable_accessibility,
                            showToggle = false,
                            onClick = { confirmDisable = true },
                        )
                    }
                    NeslandNavRow(
                        iconRes = R.drawable.rounded_settings_24,
                        title = stringResource(R.string.compatibility_open_accessibility),
                        titleRes = R.string.compatibility_open_accessibility,
                        onClick = { openAccessibilitySettings(context) },
                    )
                }
                if (config.ownAccessibilityDisabled && !config.manualPaused) {
                    TranslatableText(stringResId = when (recoveryStatus) {
                            CompatibilityRecoveryStatus.REQUESTED -> R.string.compatibility_recovery_requested
                            CompatibilityRecoveryStatus.PERMISSION_UNAVAILABLE -> R.string.compatibility_recovery_permission_unavailable
                            CompatibilityRecoveryStatus.CONFLICT -> R.string.compatibility_recovery_conflict
                            CompatibilityRecoveryStatus.WRITE_FAILED -> R.string.compatibility_recovery_write_failed
                            CompatibilityRecoveryStatus.UNCONFIRMED -> R.string.compatibility_recovery_unconfirmed
                            CompatibilityRecoveryStatus.STOPPED -> R.string.compatibility_recovery_stopped
                            else -> R.string.compatibility_automatic_recovery_status
                        }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (accessibilityConnected && config.apps.values.any { it.enabled && it.suspendAccessibility } &&
                    recoveryStatus in setOf(CompatibilityRecoveryStatus.PERMISSION_UNAVAILABLE, CompatibilityRecoveryStatus.CONFLICT, CompatibilityRecoveryStatus.UNCONFIRMED)) {
                    TranslatableText(stringResId = when (recoveryStatus) {
                        CompatibilityRecoveryStatus.PERMISSION_UNAVAILABLE -> R.string.compatibility_recovery_permission_unavailable
                        CompatibilityRecoveryStatus.CONFLICT -> R.string.compatibility_recovery_conflict
                        else -> R.string.compatibility_recovery_unconfirmed
                    }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (disableRequested || !accessibilityConnected) {
                    TranslatableText(stringResId = if (disableRequested) R.string.compatibility_disable_requested else R.string.compatibility_not_connected, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (pickerOpen) {
        AppSelectionSheet(
            title = stringResource(R.string.compatibility_choose_apps),
            onDismissRequest = { pickerOpen = false },
            onLoadApps = { ctx -> CompatibilitySettings.read(ctx).apps.keys.map { AppSelection(it, true) } },
            onSaveApps = { ctx, selections ->
                val updated = compatibilitySelectedPackages(CompatibilitySettings.read(ctx).apps.keys, selections)
                CompatibilitySettings.setApps(ctx, updated)
            },
            includeSelf = false,
            excludePackages = (CompatibilitySettings.excludedPackages + context.packageName).toList(),
            showInvertSelection = false,
            hideSystemAppsByDefault = true,
        )
    }

    delayPackage?.let { packageName ->
        val policy = config.apps[packageName]
        if (policy != null) {
            NeslandChoiceSheet(
                title = stringResource(R.string.compatibility_resume_delay),
                titleRes = R.string.compatibility_resume_delay,
                options = compatibilityResumeDelayOptionsMs.map {
                    SelectionOption(it, compatibilityDelayLabel(it), iconRes = R.drawable.rounded_timer_24)
                },
                selected = setOf(policy.resumeDelayMs),
                style = SelectionStyle.SINGLE,
                onDismissRequest = { delayPackage = null },
                onChoose = { delay ->
                    CompatibilitySettings.read(context).apps[packageName]?.let { current ->
                        CompatibilitySettings.setPolicy(context, packageName, current.copy(resumeDelayMs = delay))
                    }
                    delayPackage = null
                },
            )
        }
    }

    if (confirmDisable) {
        NeslandDialog(
            onDismissRequest = { confirmDisable = false },
            title = { TranslatableText(stringResId = R.string.message_warning_title) },
            text = { TranslatableText(stringResId = R.string.compatibility_disable_confirm) },
            severity = MessageSeverity.Warning,
            dismissButton = { TextButton(modifier = Modifier.translationEditTarget(R.string.action_cancel), onClick = { confirmDisable = false }) { Text(stringResource(R.string.action_cancel)) } },
            confirmButton = {
                NeslandDialogPrimaryButton(
                    modifier = Modifier.translationEditTarget(R.string.compatibility_disable_confirm_button),
                    destructive = true,
                    onClick = {
                        confirmDisable = false
                        disableRequested = true
                        scope.launch {
                            disableRequested = CompatibilityServiceControl.disableOwnAccessibility()
                            if (!disableRequested) {
                                accessibilityConnected = CompatibilityServiceControl.isOwnAccessibilityConnected()
                                Toast.makeText(context, R.string.compatibility_disable_failed, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                ) { Text(stringResource(R.string.compatibility_disable_confirm_button)) }
            },
        )
    }
}

@Composable
private fun CompatibilityAppCard(
    packageName: String,
    app: NotificationApp?,
    policy: CompatibilityAppPolicy,
    onEnabled: (Boolean) -> Unit,
    onDelay: () -> Unit,
    onRemove: () -> Unit,
) {
    RoundedCardContainer(
        modifier = Modifier.fillMaxWidth().padding(top = NeslandTokens.SectionContentSpacing),
    ) {
        IconToggleItem(
            iconRes = R.drawable.rounded_apps_24,
            title = app?.appName ?: packageName,
            isChecked = policy.enabled && policy.suspendAccessibility,
            onCheckedChange = onEnabled,
            leadingIcon = if (app != null) {
                {
                    Image(
                        bitmap = app.icon,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
                    )
                }
            } else null,
        )
        NeslandNavRow(
            iconRes = R.drawable.rounded_timer_24,
            title = stringResource(R.string.compatibility_resume_delay),
            titleRes = R.string.compatibility_resume_delay,
            description = compatibilityDelayLabel(policy.resumeDelayMs),
            onClick = onDelay,
        )
        if (app == null) {
            // The common picker lists installed apps. Give inaccessible packages an explicit remove action.
            IconToggleItem(
                iconRes = R.drawable.rounded_delete_24,
                title = stringResource(R.string.action_remove),
                titleRes = R.string.action_remove,
                showToggle = false,
                onClick = onRemove,
            )
        }
    }
}

@Composable
private fun compatibilityDelayLabel(delay: Long): String =
    if (delay == 0L) stringResource(R.string.compatibility_delay_immediate)
    else stringResource(R.string.compatibility_delay_seconds, delay / 1_000L)

private fun openAccessibilitySettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(context, R.string.compatibility_open_accessibility_failed, Toast.LENGTH_LONG).show() }
}