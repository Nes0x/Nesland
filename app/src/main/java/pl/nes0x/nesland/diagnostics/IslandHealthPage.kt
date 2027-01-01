package pl.nes0x.nesland.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.plugins.alarm.AlarmReadStatus
import com.sameerasw.essentials.island.plugins.alarm.NextAlarm
import com.sameerasw.essentials.island.plugins.flashlight.IslandFlashlightStatus
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.services.NotificationListener
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.components.VisualDiagnosticsCard
import com.sameerasw.essentials.ui.core.cards.FeatureCard
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import com.sameerasw.essentials.ui.core.cards.MessageSeverityIcon
import com.sameerasw.essentials.ui.core.sheets.CrashReportsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.BackdropBlurUnavailableBottomSheet
import com.sameerasw.essentials.ui.features.display.*
import com.sameerasw.essentials.ui.modifiers.linkTarget
import com.sameerasw.essentials.ui.modifiers.highlight
import pl.nes0x.nesland.ui.design.NeslandDisclosure
import pl.nes0x.nesland.ui.design.NeslandDisclosureChevron
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.BuildConfig
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.diagnostics.CardDiagnosticsActivity

@Composable
private fun issueTint(severity: MessageSeverity): Color = when (severity) {
    MessageSeverity.Error -> MaterialTheme.colorScheme.error
    MessageSeverity.Warning -> MaterialTheme.colorScheme.tertiary
    MessageSeverity.Information -> MaterialTheme.colorScheme.primary
}

@Composable
internal fun IslandHealthRootCard(viewModel: MainViewModel, onOpen: () -> Unit) {
    val snapshot = rememberIslandHealth(viewModel)
    val report = snapshot?.report
    val error = (report?.errors ?: 0) > 0
    val warning = (report?.warnings ?: 0) > 0
    val tint = when {
        error -> issueTint(MessageSeverity.Error)
        warning -> issueTint(MessageSeverity.Warning)
        else -> MaterialTheme.colorScheme.primary
    }
    val description = when {
        snapshot == null -> stringResource(R.string.health_checking)
        error || warning -> stringResource(R.string.health_count, report?.errors ?: 0, report?.warnings ?: 0)
        !snapshot.facts.enabled -> stringResource(R.string.health_island_disabled_short)
        snapshot.facts.paused -> stringResource(R.string.health_paused_short)
        else -> stringResource(R.string.health_no_issues)
    }
    FeatureCard(
        title = R.string.health_title,
        descriptionOverride = description,
        iconRes = when {
            error -> R.drawable.rounded_dangerous_24
            warning -> R.drawable.rounded_warning_24
            else -> R.drawable.rounded_monitor_heart_24
        },
        iconTint = tint,
        containerColor = if (error || warning) lerp(MaterialTheme.colorScheme.surfaceBright, tint, 0.18f) else null,
        hasIconBackground = true,
        showToggle = false, isEnabled = true, onToggle = {},
        whatsNewId = ISLAND_ISSUES_FEATURE_ID,
        modifier = Modifier.linkTarget(DeepLinkTarget.Feature(ISLAND_ISSUES_FEATURE_ID)),
        onClick = onOpen,
    )
}

@Composable
internal fun IslandHealthPage(viewModel: MainViewModel) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var crashes by remember { mutableStateOf(false) }
    var showBlurDetails by remember { mutableStateOf(false) }
    var copyingClock by remember { mutableStateOf(false) }
    var checkingAlarm by remember { mutableStateOf(false) }
    var showPerformance by remember { mutableStateOf(false) }
    var showInformation by remember { mutableStateOf(false) }
    var providerToForget by remember { mutableStateOf<ProviderProblem?>(null) }
    var forgettingProvider by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snapshot = rememberIslandHealth(viewModel, refresh)
    fun reload() { viewModel.check(context); refresh++ }
    fun openAction(issue: IslandIssue) {
        when (issue.action) {
            HealthAction.NONE -> Unit
            HealthAction.PERMISSIONS -> Destinations.openFeature(context, AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.PERMISSIONS)
            HealthAction.ACCESSIBILITY_SETTINGS -> com.sameerasw.essentials.utils.PermissionUtils.openAccessibilitySettings(context)
            HealthAction.NOTIFICATION_SETTINGS -> runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            HealthAction.SOURCES -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID)
            HealthAction.PROVIDERS -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID, ISLAND_PROVIDERS_LINK)
            HealthAction.ALARM -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID, "island_alarm_options_island_alarm_window_title")
            HealthAction.PRIVILEGED_MODE -> Destinations.openFeature(context, AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.PRIVILEGED_MODE)
            HealthAction.TIMER -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID, "island_timer_options_action_select_apps")
            HealthAction.NAVIGATION -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID, "island_navigation_options_island_navigation_hide_while_driving_title")
            HealthAction.NFC -> {
                if (runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }.isFailure)
                    runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
            }
            HealthAction.VISUALS -> Destinations.openFeature(context, ISLAND_VISUALS_FEATURE_ID, SettingsRepository.KEY_ISLAND_BACKDROP_BLUR)
            HealthAction.SOUND -> runCatching { context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
            HealthAction.COMPATIBILITY -> Destinations.openFeature(context, AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.COMPATIBILITY)
            HealthAction.NOTIFICATIONS -> Destinations.openFeature(context, ISLAND_NOTIFICATIONS_FEATURE_ID, SettingsRepository.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP)
            HealthAction.CARDS -> context.startActivity(Intent(context, CardDiagnosticsActivity::class.java))
        }
    }
    providerToForget?.let { problem ->
        NeslandDialog(
            onDismissRequest = { if (!forgettingProvider) providerToForget = null },
            title = { Text(stringResource(R.string.health_provider_forget)) },
            text = { Text(stringResource(R.string.health_provider_forget_confirm, problem.label)) },
            confirmButton = {
                NeslandDialogPrimaryButton(enabled = !forgettingProvider, destructive = true, onClick = {
                    forgettingProvider = true
                    scope.launch {
                        try {
                            val removed = withContext(Dispatchers.IO) { runCatching { ProviderHealth.forget(context, problem) }.getOrDefault(false) }
                            Toast.makeText(context, if (removed) R.string.health_provider_forgotten else R.string.health_provider_changed, Toast.LENGTH_SHORT).show()
                            if (!removed) refresh++
                        } finally {
                            forgettingProvider = false
                            providerToForget = null
                        }
                    }
                }) { Text(stringResource(R.string.health_provider_forget)) }
            },
            dismissButton = {
                TextButton(enabled = !forgettingProvider, onClick = { providerToForget = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    if (crashes) CrashReportsBottomSheet { crashes = false; reload() }
    if (showBlurDetails && snapshot != null) {
        BackdropBlurUnavailableBottomSheet(status = snapshot.blurStatus, onDismissRequest = { showBlurDetails = false; reload() })
    }

    IslandSettingsPage {
        val health = snapshot?.report
        if (snapshot == null || health == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(R.string.health_checking))
            return@IslandSettingsPage
        }
        val mainIssues = health.issues.filter { it.severity != MessageSeverity.Information }
        val information = health.issues.filter { it.severity == MessageSeverity.Information }
        if (mainIssues.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryCard(health.errors, R.string.health_errors, MessageSeverity.Error, Modifier.weight(1f))
                SummaryCard(health.warnings, R.string.health_warnings, MessageSeverity.Warning, Modifier.weight(1f))
            }
        } else if (snapshot.facts.enabled && !snapshot.facts.paused) {
            Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.rounded_check_24), null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(stringResource(R.string.health_no_issues), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.health_not_guarantee), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        listOf(
            MessageSeverity.Error to R.string.health_errors,
            MessageSeverity.Warning to R.string.health_warnings,
        ).forEach { (severity, heading) ->
            val group = mainIssues.filter { it.severity == severity }
            if (group.isNotEmpty()) IslandSettingsSection(heading) {
                group.forEach { issue ->
                    if (issue.action == HealthAction.PROVIDERS) {
                        IssueCard(issue, details = {
                            ProviderProblemRows(snapshot.providerProblems, onForget = { providerToForget = it })
                        }) { openAction(issue) }
                    } else IssueCard(issue) { openAction(issue) }
                }
            }
        }
        if (information.isNotEmpty()) {
            if (!snapshot.facts.enabled || snapshot.facts.paused) {
                IslandSettingsSection(R.string.health_limits) {
                    information.forEach { issue -> IssueCard(issue) { openAction(issue) } }
                }
            } else {
                IslandSettingsSection(R.string.health_limits) {
                    IconToggleItem(iconRes = R.drawable.rounded_info_24, title = stringResource(R.string.health_information),
                        titleRes = R.string.health_information, description = stringResource(R.string.health_information_count, information.size),
                        showToggle = false, onClick = { showInformation = !showInformation },
                        trailingContent = { NeslandDisclosureChevron(showInformation) })
                    NeslandDisclosure(showInformation) {
                        information.forEach { issue -> IssueCard(issue) { openAction(issue) } }
                    }
                }
            }
        }
        IslandSettingsSection(R.string.health_tools_title) {
            DiagnosticAction(R.drawable.rounded_refresh_24, R.string.health_refresh, onClick = ::reload)
            DiagnosticAction(R.drawable.rounded_content_copy_24, R.string.health_copy,
                description = stringResource(R.string.health_copy_desc), descriptionRes = R.string.health_copy_desc) { copyHealth(context, snapshot) }
            val alarmDescription = if (checkingAlarm) R.string.health_alarm_checking else alarmStatusText(snapshot.facts.alarmStatus)
            DiagnosticAction(R.drawable.rounded_alarm_24, R.string.health_alarm_check,
                description = stringResource(alarmDescription), descriptionRes = alarmDescription,
                enabled = !checkingAlarm) {
                scope.launch {
                    checkingAlarm = true
                    try { NextAlarm.check(context) } finally { checkingAlarm = false }
                }
            }
            DiagnosticAction(R.drawable.rounded_timer_24, R.string.island_timer_diagnostic_title,
                description = stringResource(R.string.island_timer_diagnostic_desc), descriptionRes = R.string.island_timer_diagnostic_desc,
                enabled = !copyingClock) {
                scope.launch {
                    copyingClock = true
                    try { copyClockDiagnostics(context) } finally { copyingClock = false }
                }
            }
            DiagnosticAction(R.drawable.rounded_monitor_heart_24, R.string.card_diag_title,
                description = stringResource(R.string.ux_diagnostics_summary), descriptionRes = R.string.ux_diagnostics_summary) {
                context.startActivity(Intent(context, CardDiagnosticsActivity::class.java))
            }
            DiagnosticAction(R.drawable.rounded_blur_on_24, R.string.island_backdrop_blur_title,
                description = stringResource(if (snapshot.blurStatus == com.sameerasw.essentials.island.ui.IslandBackdropBlurSupport.Status.Available)
                    R.string.health_ready else R.string.health_unavailable)) { showBlurDetails = true }
            SourceStatusDisclosure(snapshot)
            IconToggleItem(iconRes = R.drawable.rounded_speed_24, title = stringResource(R.string.label_visual_diagnostics),
                titleRes = R.string.label_visual_diagnostics, showToggle = false, onClick = { showPerformance = !showPerformance },
                trailingContent = { NeslandDisclosureChevron(showPerformance) })
            NeslandDisclosure(showPerformance) { VisualDiagnosticsCard() }
        }

        IslandSettingsSection(R.string.health_reports_title) {
            DiagnosticAction(R.drawable.rounded_description_24, R.string.crash_reports_title,
                description = stringResource(R.string.health_crash_count, snapshot.crashReports),
                modifier = Modifier.highlight(AppSettingsRegistry.CRASH_REPORTS)) { crashes = true }
            DiagnosticAction(R.drawable.rounded_bug_report_24, R.string.ns_settings_bug_report,
                description = stringResource(R.string.health_report_bug_desc), descriptionRes = R.string.health_report_bug_desc,
                modifier = Modifier.highlight(AppSettingsRegistry.BUG_REPORT)) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Nes0x/Nesland/issues"))) }
                    .onFailure { Toast.makeText(context, R.string.health_report_open_failed, Toast.LENGTH_SHORT).show() }
            }
        }
    }
}

@Composable
private fun SummaryCard(count: Int, label: Int, severity: MessageSeverity, modifier: Modifier) {
    val tint = issueTint(severity)
    Surface(modifier, shape = MaterialTheme.shapes.large, color = if (count > 0) lerp(MaterialTheme.colorScheme.surfaceContainerHigh, tint, 0.19f) else MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MessageSeverityIcon(severity)
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun IssueCard(issue: IslandIssue, details: (@Composable () -> Unit)? = null, onOpen: () -> Unit) {
    val tint = issueTint(issue.severity)
    Surface(Modifier.fillMaxWidth(),
        color = if (issue.severity == MessageSeverity.Information) MaterialTheme.colorScheme.surfaceContainerHigh
        else lerp(MaterialTheme.colorScheme.surfaceContainerHigh, tint, 0.09f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MessageSeverityIcon(issue.severity)
                Text(stringResource(issue.title), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(issue.detail), style = MaterialTheme.typography.bodyMedium)
            if (issue.affectedSources.isNotEmpty()) {
                Text(issue.affectedSources.mapNotNull { islandSourceLabels[it]?.title }.map { stringResource(it) }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(stringResource(R.string.health_solution), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            Text(stringResource(issue.resolution), style = MaterialTheme.typography.bodyMedium)
            details?.invoke()
            if (issue.action != HealthAction.NONE) OutlinedButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (issue.action == HealthAction.CARDS) R.string.health_open_elements else R.string.health_open_solution))
            }
        }
    }
}

@Composable
private fun ProviderProblemRows(problems: List<ProviderProblem>, onForget: (ProviderProblem) -> Unit) {
    problems.forEach { problem ->
        key(problem.packageName) {
            HorizontalDivider()
            Text(problem.label, style = MaterialTheme.typography.titleSmall)
            if (problem.label != problem.packageName) {
                Text(problem.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(stringResource(when (problem.reason) {
                ProviderProblemReason.Unavailable -> R.string.health_provider_unavailable
                ProviderProblemReason.IdentityUnverified -> R.string.health_provider_identity
            }), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { onForget(problem) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.health_provider_forget))
            }
        }
    }
}

@Composable
private fun DiagnosticAction(
    iconRes: Int,
    titleRes: Int,
    description: String? = null,
    descriptionRes: Int? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    IconToggleItem(
        iconRes = iconRes,
        title = stringResource(titleRes),
        titleRes = titleRes,
        description = description,
        descriptionRes = descriptionRes,
        modifier = modifier,
        showToggle = false,
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun SourceStatusDisclosure(snapshot: IslandHealthSnapshot) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        IconToggleItem(
            iconRes = R.drawable.rounded_widgets_24, title = stringResource(R.string.health_all_sources),
            titleRes = R.string.health_all_sources, description = stringResource(R.string.health_fraction, snapshot.activeSources.size, snapshot.facts.configured.size), showToggle = false, onClick = { expanded = !expanded },
            trailingContent = { NeslandDisclosureChevron(expanded) },
        )
        NeslandDisclosure(expanded) {
            val presence by com.sameerasw.essentials.island.state.IslandItemsState.presence.collectAsState()
            if (snapshot.facts.configured.isEmpty()) {
                DiagnosticTextRow(R.string.health_all_sources, stringResource(R.string.health_no_configured_sources), R.drawable.rounded_widgets_24)
            }
            islandSourceLabels.entries.filter { it.key in snapshot.facts.configured }.sortedBy { it.key !in snapshot.activeSources }.forEach { (id, label) ->
                val groups = if (id == "calls") setOf("call") else
                    com.sameerasw.essentials.island.model.IslandPriorityEntries.all.firstOrNull { it.id == id }?.pluginIds ?: setOf(id)
                val state = when {
                    !snapshot.facts.enabled || snapshot.facts.paused -> R.string.health_inactive
                    id !in snapshot.activeSources -> R.string.health_unavailable
                    groups.any { presence[it] == com.sameerasw.essentials.island.state.IslandPresence.Shown } -> R.string.health_shown
                    groups.any { presence[it] == com.sameerasw.essentials.island.state.IslandPresence.Hidden } -> R.string.health_filtered
                    id == "flashlight" && snapshot.facts.flashlight == IslandFlashlightStatus.ReadOnlyOff ->
                        R.string.island_flashlight_read_only_short
                    id == "timer" -> timerStatusText(snapshot.facts.timer)
                    id == "navigation" -> navigationStatusText(snapshot.facts.navigation)
                    else -> R.string.health_ready
                }
                val readOnly = id == "flashlight" && id in snapshot.activeSources &&
                    (snapshot.facts.flashlight == IslandFlashlightStatus.ReadOnlyOn ||
                        snapshot.facts.flashlight == IslandFlashlightStatus.ReadOnlyOff)
                DiagnosticTextRow(label.title, stringResource(state), label.icon, state == R.string.health_unavailable,
                    detail = if (readOnly) stringResource(R.string.island_flashlight_read_only) else null)
            }
        }
    }
}

@Composable
private fun DiagnosticTextRow(label: Int, value: String, iconRes: Int, unavailable: Boolean = false, detail: String? = null) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(iconRes), contentDescription = null, modifier = Modifier.size(24.dp),
                tint = if (unavailable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, modifier = Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodySmall,
                color = if (unavailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun timerStatusText(status: com.sameerasw.essentials.island.plugins.timer.IslandTimerStatus) = when (status) {
    com.sameerasw.essentials.island.plugins.timer.IslandTimerStatus.Available -> R.string.health_ready
    com.sameerasw.essentials.island.plugins.timer.IslandTimerStatus.Waiting -> R.string.health_waiting
    com.sameerasw.essentials.island.plugins.timer.IslandTimerStatus.Filtered -> R.string.health_filtered
    else -> R.string.health_inactive
}

private fun navigationStatusText(status: com.sameerasw.essentials.island.plugins.navigation.IslandNavigationStatus) = when (status) {
    com.sameerasw.essentials.island.plugins.navigation.IslandNavigationStatus.Available -> R.string.health_ready
    com.sameerasw.essentials.island.plugins.navigation.IslandNavigationStatus.Waiting -> R.string.health_waiting
    com.sameerasw.essentials.island.plugins.navigation.IslandNavigationStatus.HiddenInAndroidAuto -> R.string.health_filtered
    else -> R.string.health_inactive
}

private fun alarmStatusText(status: AlarmReadStatus): Int = when (status) {
    AlarmReadStatus.NOT_CHECKED -> R.string.health_alarm_not_checked
    AlarmReadStatus.FOUND -> R.string.health_alarm_found
    AlarmReadStatus.NO_ALARM -> R.string.health_alarm_no_alarm
    AlarmReadStatus.SHIZUKU_REQUIRED -> R.string.health_alarm_missing_access
    AlarmReadStatus.PROFILE_UNVERIFIED -> R.string.health_alarm_profile
    AlarmReadStatus.NO_CLOCK_APP -> R.string.health_alarm_no_clock
    AlarmReadStatus.READ_FAILED -> R.string.health_alarm_read_failed
    AlarmReadStatus.NO_VERIFIED_ALARM -> R.string.health_alarm_no_verified
}

private fun copyHealth(context: Context, snapshot: IslandHealthSnapshot) {
    val f = snapshot.facts
    val report = buildString {
        appendLine("Nesland ${BuildConfig.VERSION_NAME} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Island enabled=${f.enabled}, compatibility paused=${f.paused}")
        appendLine("Accessibility granted=${f.accessibility}, connected=${f.accessibilityConnected}")
        appendLine("Notification access=${f.notificationAccess}, connected=${f.notificationConnected}")
        appendLine("Privileged access=${f.privilegedAccess}, NFC access=${f.nfcAccess}, secure settings=${f.secureSettings}")
        appendLine("Configured sources=${f.configured.sorted().joinToString()}, available=${snapshot.activeSources.sorted().joinToString()}")
        appendLine("Timer=${f.timer}, navigation=${f.navigation}, flashlight=${f.flashlight}, privileged flashlight off failed=${f.flashlightPrivilegedOffFailed}, blur=${snapshot.blurStatus}, alarm=${f.alarmStatus}")
        appendLine("Learned rules=${f.learnedRules}, unverified providers=${f.unverifiedProviders}, blocked custom elements=${f.blockedCards}")
        appendLine("Errors=${snapshot.report.errors}, warnings=${snapshot.report.warnings}, local crash reports=${snapshot.crashReports}")
        snapshot.report.issues.forEach { issue -> appendLine("[${issue.severity}] ${issue.id}: ${context.getString(issue.detail)}") }
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Nesland diagnostics", report))
    Toast.makeText(context, R.string.health_copied, Toast.LENGTH_SHORT).show()
}

private suspend fun copyClockDiagnostics(context: Context) {
    val report = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        NotificationListener.instance?.clockNotificationsDiagnostic()
    }
    if (report != null) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.island_timer_diagnostic_title), report))
    }
    Toast.makeText(context, if (report == null) R.string.island_status_notification_access_missing
        else R.string.island_timer_diagnostic_copied, Toast.LENGTH_SHORT).show()
}
