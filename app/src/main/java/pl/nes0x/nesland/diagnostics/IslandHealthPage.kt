package pl.nes0x.nesland.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import kotlinx.coroutines.launch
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
import com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.essentials.ui.features.display.*
import com.sameerasw.essentials.ui.modifiers.linkTarget
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.BuildConfig
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.diagnostics.CardDiagnosticsActivity

private val warningColor = Color(0xFFFFB74D)

@Composable
private fun issueTint(severity: MessageSeverity): Color = when (severity) {
    MessageSeverity.Error -> MaterialTheme.colorScheme.error
    MessageSeverity.Warning -> warningColor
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
    var permissions by remember { mutableStateOf<List<String>?>(null) }
    var crashes by remember { mutableStateOf(false) }
    var showBlurDetails by remember { mutableStateOf(false) }
    var checkingAlarm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snapshot = rememberIslandHealth(viewModel, refresh)
    fun reload() { viewModel.check(context); refresh++ }
    fun openAction(issue: IslandIssue) {
        when (issue.action) {
            HealthAction.NONE -> Unit
            HealthAction.PERMISSIONS -> permissions = issue.permissions
            HealthAction.ACCESSIBILITY_SETTINGS -> com.sameerasw.essentials.utils.PermissionUtils.openAccessibilitySettings(context)
            HealthAction.NOTIFICATION_SETTINGS -> runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            HealthAction.SOURCES -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID)
            HealthAction.ALARM -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID, "island_alarm_options_island_alarm_window_title")
            HealthAction.PRIVILEGED_MODE -> Destinations.openFeature(context, AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.PRIVILEGED_MODE)
            HealthAction.TIMER -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID, "island_timer_options_action_select_apps")
            HealthAction.NAVIGATION -> Destinations.openFeature(context, ISLAND_ELEMENTS_FEATURE_ID, "island_navigation_options_hide_while_driving")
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
    permissions?.let { keys ->
        PermissionsBottomSheet(
            onDismissRequest = { permissions = null; reload() },
            featureTitle = stringResource(R.string.health_title),
            permissions = PermissionUIHelper.getPermissionItems(keys, context, viewModel),
        )
    }
    if (crashes) CrashReportsBottomSheet { crashes = false; reload() }
    if (showBlurDetails && snapshot != null) {
        BackdropBlurUnavailableBottomSheet(status = snapshot.blurStatus, onDismissRequest = { showBlurDetails = false; reload() })
    }

    IslandSettingsPage {
        Text(stringResource(R.string.health_description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val health = snapshot?.report
        if (snapshot == null || health == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(R.string.health_checking))
            return@IslandSettingsPage
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryCard(health.errors, R.string.health_errors, MessageSeverity.Error, Modifier.weight(1f))
            SummaryCard(health.warnings, R.string.health_warnings, MessageSeverity.Warning, Modifier.weight(1f))
        }
        if (health.errors == 0 && health.warnings == 0) {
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
            MessageSeverity.Information to R.string.health_limits,
        ).forEach { (severity, heading) ->
            val group = health.issues.filter { it.severity == severity }
            if (group.isNotEmpty()) IslandSettingsSection(heading) {
                group.forEach { issue -> IssueCard(issue) { openAction(issue) } }
            }
        }
        IslandSettingsSection(R.string.health_tools_title) {
            IconToggleItem(iconRes = R.drawable.rounded_refresh_24, title = stringResource(R.string.health_refresh),
                titleRes = R.string.health_refresh, showToggle = false, onClick = ::reload)
            IconToggleItem(iconRes = R.drawable.rounded_content_copy_24, title = stringResource(R.string.health_copy),
                titleRes = R.string.health_copy, description = stringResource(R.string.health_copy_desc),
                descriptionRes = R.string.health_copy_desc, showToggle = false, onClick = {
                    copyHealth(context, snapshot)
                })
            IconToggleItem(iconRes = R.drawable.rounded_monitor_heart_24, title = stringResource(R.string.card_diag_title),
                titleRes = R.string.card_diag_title, description = stringResource(R.string.ux_diagnostics_help),
                showToggle = false, onClick = { context.startActivity(Intent(context, CardDiagnosticsActivity::class.java)) })
            IconToggleItem(iconRes = R.drawable.rounded_filter_alt_24, title = stringResource(R.string.island_rule_check),
                titleRes = R.string.island_rule_check, showToggle = false,
                onClick = { Destinations.openFeature(context, ISLAND_BEHAVIOR_FEATURE_ID) })
            IconToggleItem(iconRes = R.drawable.rounded_timer_24, title = stringResource(R.string.island_timer_diagnostic_title),
                titleRes = R.string.island_timer_diagnostic_title, description = stringResource(R.string.island_timer_diagnostic_desc),
                descriptionRes = R.string.island_timer_diagnostic_desc, showToggle = false, onClick = { copyClockDiagnostics(context) })
            IconToggleItem(iconRes = R.drawable.rounded_alarm_24, title = stringResource(R.string.health_alarm_check),
                titleRes = R.string.health_alarm_check, description = stringResource(if (checkingAlarm) R.string.health_checking else alarmStatusText(snapshot.facts.alarmStatus)),
                showToggle = false, enabled = !checkingAlarm, onClick = {
                    scope.launch {
                        checkingAlarm = true
                        try { NextAlarm.resolveTime(context, tryPrivilegedWhenMissing = true) } finally { checkingAlarm = false }
                    }
                })
            IconToggleItem(iconRes = R.drawable.rounded_bug_report_24, title = stringResource(R.string.crash_reports_title),
                titleRes = R.string.crash_reports_title, description = stringResource(R.string.health_crash_count, snapshot.crashReports),
                showToggle = false, onClick = { crashes = true })
            VisualDiagnosticsCard()
        }
        IslandSettingsSection(R.string.health_checks_title) {
            CheckRow(R.string.island_title, snapshot.facts.enabled)
            CheckRow(R.string.perm_accessibility_title, snapshot.facts.accessibility) { permissions = listOf("ACCESSIBILITY") }
            CheckRow(R.string.health_accessibility_connected, snapshot.facts.accessibilityConnected)
            CheckRow(R.string.perm_notif_listener_title, snapshot.facts.notificationAccess) { permissions = listOf("NOTIFICATION_LISTENER") }
            CheckRow(R.string.health_notification_connected, snapshot.facts.notificationConnected)
            CheckRow(R.string.perm_write_secure_title, snapshot.facts.secureSettings) { permissions = listOf("WRITE_SECURE_SETTINGS") }
            CheckRow(R.string.health_privileged_access, snapshot.facts.privilegedAccess) { permissions = listOf("SHIZUKU") }
            CheckRow(R.string.perm_usage_stats_title, snapshot.facts.usageAccess) { permissions = listOf("USAGE_STATS") }
            CheckRow(R.string.island_show_calls_title, snapshot.callAccess) { permissions = listOf("READ_PHONE_STATE", "READ_CONTACTS") }
            CheckRow(R.string.perm_calendar_title, snapshot.calendarAccess) { permissions = listOf("READ_CALENDAR") }
            CheckRow(R.string.perm_nearby_devices_title, snapshot.bluetoothAccess) { permissions = listOf("BLUETOOTH_CONNECT") }
        }
        IslandSettingsSection(R.string.health_device_title) {
            CheckRow(R.string.island_show_nfc_title, snapshot.hardware.nfcAvailable)
            CheckRow(R.string.health_nfc_access, snapshot.facts.nfcAccess) { permissions = listOf("SHIZUKU") }
            CheckRow(R.string.feat_flashlight_title, snapshot.hardware.flashAvailable?.let { it && !snapshot.hardware.flashlightRestricted })
            CheckRow(R.string.island_show_devices_title, snapshot.hardware.bluetoothAvailable)
            CheckRow(R.string.island_backdrop_blur_title, snapshot.blurStatus == com.sameerasw.essentials.island.ui.IslandBackdropBlurSupport.Status.Available) { showBlurDetails = true }
            CheckRow(R.string.island_haptics_title, snapshot.hapticStatus == null)
        }
        IslandSettingsSection(R.string.health_sources) {
            DiagnosticTextRow(R.string.health_active_source_count, stringResource(R.string.health_fraction, snapshot.activeSources.size, snapshot.facts.configured.size))
            DiagnosticTextRow(R.string.learn_sources_title, snapshot.facts.learnedRules.toString())
            DiagnosticTextRow(R.string.health_providers, stringResource(R.string.health_fraction, snapshot.configuredProviders - snapshot.facts.unverifiedProviders, snapshot.configuredProviders))
            DiagnosticTextRow(R.string.health_blocked_cards, snapshot.facts.blockedCards.toString())
            DiagnosticTextRow(R.string.island_show_timers_title, stringResource(timerStatusText(snapshot.facts.timer)))
            DiagnosticTextRow(R.string.island_show_navigation_title, stringResource(navigationStatusText(snapshot.facts.navigation)))
            DiagnosticTextRow(R.string.island_show_alarm_title, stringResource(alarmStatusText(snapshot.facts.alarmStatus)))
            DiagnosticTextRow(R.string.compatibility_title, stringResource(if (snapshot.facts.paused) R.string.health_paused_short else R.string.health_ready))
            SourceStatusDisclosure(snapshot)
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
private fun IssueCard(issue: IslandIssue, onOpen: () -> Unit) {
    val tint = issueTint(issue.severity)
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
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
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(stringResource(R.string.health_solution), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            Text(stringResource(issue.resolution), style = MaterialTheme.typography.bodyMedium)
            if (issue.action != HealthAction.NONE) OutlinedButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.health_open_solution))
            }
        }
    }
}

@Composable
private fun CheckRow(label: Int, ready: Boolean?, onClick: (() -> Unit)? = null) {
    val state = when (ready) { true -> R.string.health_ready; false -> R.string.health_unavailable; null -> R.string.health_unknown }
    IconToggleItem(
        title = stringResource(label), titleRes = label,
        description = stringResource(state), descriptionRes = state,
        showToggle = false, onClick = onClick,
        leadingIcon = {
            Icon(painterResource(if (ready == true) R.drawable.rounded_check_24 else R.drawable.rounded_help_24),
                null, tint = if (ready == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        },
        trailingContent = if (onClick != null) { { Icon(painterResource(R.drawable.rounded_chevron_right_24), null) } } else null,
    )
}

@Composable
private fun SourceStatusDisclosure(snapshot: IslandHealthSnapshot) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        IconToggleItem(
            iconRes = R.drawable.rounded_widgets_24, title = stringResource(R.string.health_all_sources),
            titleRes = R.string.health_all_sources, showToggle = false, onClick = { expanded = !expanded },
            trailingContent = { pl.nes0x.nesland.ui.design.NeslandDisclosureChevron(expanded) },
        )
        pl.nes0x.nesland.ui.design.NeslandDisclosure(expanded) {
            val presence by com.sameerasw.essentials.island.state.IslandItemsState.presence.collectAsState()
            islandSourceLabels.entries.sortedBy { it.key !in snapshot.facts.configured }.forEach { (id, label) ->
                val group = when (id) {
                    "calls" -> "call"
                    "live_updates" -> "progress"
                    "network" -> "signal"
                    else -> id
                }
                val state = when {
                    id in snapshot.facts.blockedHardware -> R.string.health_unavailable
                    id !in snapshot.facts.configured -> R.string.health_inactive
                    id !in snapshot.activeSources -> R.string.health_unavailable
                    presence[group] == com.sameerasw.essentials.island.state.IslandPresence.Shown -> R.string.health_shown
                    presence[group] == com.sameerasw.essentials.island.state.IslandPresence.Hidden -> R.string.health_filtered
                    else -> R.string.health_ready
                }
                DiagnosticTextRow(label.title, stringResource(state))
            }
        }
    }
}

@Composable
private fun DiagnosticTextRow(label: Int, value: String) {
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        appendLine("Timer=${f.timer}, navigation=${f.navigation}, flashlight=${f.flashlight}, blur=${snapshot.blurStatus}, alarm=${f.alarmStatus}")
        appendLine("Learned rules=${f.learnedRules}, unverified providers=${f.unverifiedProviders}, blocked custom elements=${f.blockedCards}")
        appendLine("Errors=${snapshot.report.errors}, warnings=${snapshot.report.warnings}, local crash reports=${snapshot.crashReports}")
        snapshot.report.issues.forEach { issue -> appendLine("[${issue.severity}] ${issue.id}: ${context.getString(issue.detail)}") }
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Nesland diagnostics", report))
    Toast.makeText(context, R.string.health_copied, Toast.LENGTH_SHORT).show()
}

private fun copyClockDiagnostics(context: Context) {
    val report = NotificationListener.instance?.clockNotificationsDiagnostic()
    if (report != null) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.island_timer_diagnostic_title), report))
    }
    Toast.makeText(context, if (report == null) R.string.island_status_notification_access_missing
        else R.string.island_timer_diagnostic_copied, Toast.LENGTH_SHORT).show()
}
