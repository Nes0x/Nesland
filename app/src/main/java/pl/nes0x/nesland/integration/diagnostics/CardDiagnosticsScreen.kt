package pl.nes0x.nesland.integration.diagnostics

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.core.cards.SettingsIconBadge
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import pl.nes0x.nesland.R
import pl.nes0x.islandkit.cards.configuration.validation.modeLabelResource
import pl.nes0x.nesland.integration.cards.CardRegistry
import pl.nes0x.nesland.ui.design.NeslandSectionHeader
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.shell.NeslandDetailDock
import pl.nes0x.nesland.ui.shell.NeslandDetailDockAction
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.ui.navigation.AppNavTransitions
import com.sameerasw.essentials.ui.navigation.BottomBarSpec
import com.sameerasw.essentials.ui.navigation.LocalHostedDetailRoute
import com.sameerasw.essentials.ui.navigation.ProvideBottomBar
import com.sameerasw.essentials.ui.core.sheets.FeatureHelpBottomSheet
import com.sameerasw.essentials.ui.core.sheets.FeatureHelpPage
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.ui.navigation.Destinations
import pl.nes0x.nesland.ui.shell.NeslandTab
import pl.nes0x.nesland.ui.shell.BUILDER_DIAGNOSTICS_LINK

private val ServiceDiagnosticCodes = setOf(
    DiagnosticCode.ISLAND_DISABLED,
    DiagnosticCode.ISLAND_ACCESSIBILITY_DISABLED,
    DiagnosticCode.ISLAND_SERVICE_DISCONNECTED,
    DiagnosticCode.BRIEF_DISABLED,
)

private enum class ToneKind { ACTIVE, WARNING, ERROR, NEUTRAL }

private data class DiagnosticTone(
    val container: Color,
    val content: Color,
    val iconRes: Int,
)

/** Shows why each saved card is live, staged, hidden or blocked. */
@Composable
fun CardDiagnosticsScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<CardHealth?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    val registryVersion by CardRegistry.version.collectAsState()
    val report = remember(refresh, registryVersion) { CardDiagnosticsProbe.report(context) }

    if (showHelp) {
        FeatureHelpBottomSheet(
            onDismissRequest = { showHelp = false },
            page = FeatureHelpPage(
                title = stringResource(R.string.card_diag_title),
                iconRes = R.drawable.rounded_monitor_heart_24,
                descriptionRes = R.string.ux_diagnostics_help,
                link = DeepLinkTarget.Shell(NeslandTab.BUILDER, BUILDER_DIAGNOSTICS_LINK),
            ),
            extraAction = {
                TextButton(modifier = Modifier.translationEditTarget(R.string.card_diag_refresh), onClick = { refresh++; showHelp = false }) { Text(stringResource(R.string.card_diag_refresh)) }
            },
        )
    }

    val route = LocalHostedDetailRoute.current
    val title = stringResource(R.string.card_diag_title)
    val copyLink = { Destinations.copyLink(context, DeepLinkTarget.Shell(NeslandTab.BUILDER, BUILDER_DIAGNOSTICS_LINK)) }
    if (route != null) ProvideBottomBar(route, BottomBarSpec(title = title, titleRes = R.string.card_diag_title, onBack = onClose, onHelpClick = { showHelp = true }, onCopyLink = copyLink))
    var backProgress by remember { mutableStateOf(0f) }
    PredictiveBackAction(enabled = route == null && !showHelp && pendingDelete == null, onProgress = { backProgress = it }, onBack = onClose)
    val standaloneDock: (@Composable () -> Unit)? = if (route != null) null else {
        {
            NeslandDetailDock(title, onClose, copyLink, titleRes = R.string.card_diag_title, collapsed = backProgress >= AppNavTransitions.BACK_THRESHOLD, action = {
                NeslandDetailDockAction(R.drawable.rounded_help_24, R.string.action_help_guide) { showHelp = true }
            })
        }
    }
    pl.nes0x.nesland.ui.shell.NeslandFloatingPage(dock = standaloneDock) {
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = pl.nes0x.nesland.ui.shell.LocalNeslandDockContentInset.current),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DiagnosticsSection(
                    title = stringResource(R.string.card_diag_summary_title),
                    trailing = {
                        IconButton(onClick = { refresh++ }) {
                            Icon(painterResource(R.drawable.rounded_refresh_24), contentDescription = stringResource(R.string.card_diag_refresh))
                        }
                    },
                ) {
                    RoundedCardContainer(
                        cornerRadius = NeslandTokens.CardCorner,
                        containerColor = MaterialTheme.colorScheme.surfaceBright,
                    ) {
                        SummaryCounters(report.summary)
                    }
                }

                val environmentState = report.state
                DiagnosticsSection(stringResource(R.string.card_diag_services)) {
                    RoundedCardContainer(
                        cornerRadius = NeslandTokens.CardCorner,
                        containerColor = MaterialTheme.colorScheme.surfaceBright,
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            ServiceRow(
                                iconRes = R.drawable.rounded_pill_24,
                                title = stringResource(R.string.card_diag_service_island),
                                statusLabel = stringResource(
                                    if (environmentState.islandEnabled) R.string.card_diag_status_active else R.string.card_diag_status_off,
                                ),
                                tone = toneFor(if (environmentState.islandEnabled) ToneKind.ACTIVE else ToneKind.ERROR),
                                detail = if (environmentState.islandEnabled) null else stringResource(R.string.card_diag_island_off),
                            )
                            ServiceRow(
                                iconRes = R.drawable.rounded_visibility_24,
                                title = stringResource(R.string.card_diag_service_accessibility),
                                statusLabel = stringResource(
                                    if (environmentState.islandAccessibilityEnabled) R.string.card_diag_status_active else R.string.card_diag_status_off,
                                ),
                                tone = toneFor(
                                    when {
                                        environmentState.islandAccessibilityEnabled -> ToneKind.ACTIVE
                                        environmentState.islandEnabled -> ToneKind.WARNING
                                        else -> ToneKind.NEUTRAL
                                    },
                                ),
                                detail = if (environmentState.islandAccessibilityEnabled) null else stringResource(R.string.card_diag_accessibility_off),
                            )
                            ServiceRow(
                                iconRes = R.drawable.rounded_sync_24,
                                title = stringResource(R.string.card_diag_service_cards),
                                statusLabel = stringResource(
                                    if (environmentState.islandServiceConnected) R.string.card_diag_status_active else R.string.card_diag_status_waiting,
                                ),
                                tone = toneFor(
                                    when {
                                        environmentState.islandServiceConnected -> ToneKind.ACTIVE
                                        environmentState.islandEnabled -> ToneKind.WARNING
                                        else -> ToneKind.NEUTRAL
                                    },
                                ),
                                detail = if (environmentState.islandServiceConnected) null else stringResource(R.string.card_diag_service_off),
                            )
                            ServiceRow(
                                iconRes = R.drawable.rounded_notifications_24,
                                title = stringResource(R.string.card_diag_service_brief),
                                statusLabel = stringResource(
                                    if (environmentState.briefEnabled) R.string.card_diag_status_active else R.string.card_diag_status_off,
                                ),
                                tone = toneFor(if (environmentState.briefEnabled) ToneKind.ACTIVE else ToneKind.NEUTRAL),
                                detail = if (environmentState.briefEnabled) null else stringResource(R.string.card_diag_brief_off),
                            )
                        }
                    }
                }

                val environmentWarnings = report.environment.filterNot { it.code in ServiceDiagnosticCodes }
                if (environmentWarnings.isNotEmpty()) {
                    DiagnosticsSection(stringResource(R.string.card_diag_environment)) {
                        RoundedCardContainer(
                            cornerRadius = NeslandTokens.CardCorner,
                            containerColor = MaterialTheme.colorScheme.surfaceBright,
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                environmentWarnings.forEach { DiagnosticNotice(it) }
                            }
                        }
                    }
                }

                DiagnosticsSection(stringResource(R.string.card_diag_cards)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        statusMessage?.let { text -> StatusBanner(text = text, isError = statusError) }
                        if (report.cards.isEmpty()) {
                            EmptyState()
                        } else {
                            report.cards.forEach { card ->
                                CardItem(card = card, onDelete = { pendingDelete = card })
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { card ->
        NeslandDialog(
            severity = MessageSeverity.Warning,
            onDismissRequest = { pendingDelete = null },
            title = { TranslatableText(stringResId = R.string.card_diag_delete_title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(card.name, style = MaterialTheme.typography.titleSmall)
                    TranslatableText(stringResId = R.string.card_diag_delete_desc, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(R.string.action_remove), destructive = true, onClick = {
                    val removed = CardDiagnosticsProbe.remove(context, card.kind, card.key)
                    pendingDelete = null
                    if (removed) {
                        statusMessage = context.getString(R.string.card_diag_deleted, card.name)
                        statusError = false
                        refresh++
                    } else {
                        statusMessage = context.getString(R.string.card_diag_delete_failed)
                        statusError = true
                    }
                }) { Text(stringResource(R.string.action_remove)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.translationEditTarget(R.string.action_cancel), onClick = { pendingDelete = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun DiagnosticsSection(title: String, trailing: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (trailing == null) {
            NeslandSectionHeader(title)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { NeslandSectionHeader(title) }
                trailing()
            }
        }
        content()
    }
}

@Composable
private fun SummaryCounters(summary: DiagnosticsSummary) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryCounter(
                modifier = Modifier.weight(1f),
                state = CardState.LIVE,
                count = summary.live,
                label = stringResource(R.string.card_diag_state_live),
            )
            SummaryCounter(
                modifier = Modifier.weight(1f),
                state = CardState.STAGED,
                count = summary.staged,
                label = stringResource(R.string.card_diag_state_staged),
            )
            SummaryCounter(
                modifier = Modifier.weight(1f),
                state = CardState.HIDDEN,
                count = summary.hidden,
                label = stringResource(R.string.card_diag_state_hidden),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryCounter(
                modifier = Modifier.weight(1f),
                state = CardState.BLOCKED,
                count = summary.blocked,
                label = stringResource(R.string.card_diag_state_blocked),
            )
            SummaryCounter(
                modifier = Modifier.weight(1f),
                state = CardState.EXPIRED,
                count = summary.expired,
                label = stringResource(R.string.card_diag_state_expired),
            )
        }
    }
}

@Composable
private fun SummaryCounter(
    state: CardState,
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painterResource(stateIcon(state)),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = when (state) {
                    CardState.LIVE -> MaterialTheme.colorScheme.primary
                    CardState.STAGED -> MaterialTheme.colorScheme.secondary
                    CardState.HIDDEN -> MaterialTheme.colorScheme.onSurfaceVariant
                    CardState.BLOCKED -> MaterialTheme.colorScheme.error
                    CardState.EXPIRED -> MaterialTheme.colorScheme.tertiary
                },
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ServiceRow(
    iconRes: Int,
    title: String,
    statusLabel: String,
    tone: DiagnosticTone,
    detail: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsIconBadge(iconRes = iconRes, colorKey = title)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusPill(label = statusLabel, tone = tone)
            }
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, tone: DiagnosticTone) {
    Surface(
        shape = NeslandTokens.pillShape(),
        color = tone.container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(tone.iconRes),
                contentDescription = null,
                tint = tone.content,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tone.content,
            )
        }
    }
}

@Composable
private fun CardItem(card: CardHealth, onDelete: () -> Unit) {
    RoundedCardContainer(
        cornerRadius = NeslandTokens.CardCorner,
        containerColor = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val kindLabel = modeLabelResource(card.kind)
                    TranslatableText(stringResId = R.string.card_diag_card_meta, formatArgs = listOf(card.key, if (kindLabel != null) stringResource(kindLabel) else card.kind), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(2.dp))
                    StatusPill(
                        label = stringResource(stateLabel(card.state)),
                        tone = stateTone(card.state),
                    )
                }
            }
            card.diagnostics.forEach { DiagnosticNotice(it) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    modifier = Modifier.translationEditTarget(R.string.action_remove),
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.rounded_delete_24),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_remove))
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(text: String, isError: Boolean) {
    val tone = toneFor(if (isError) ToneKind.ERROR else ToneKind.ACTIVE)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = tone.container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(tone.iconRes),
                contentDescription = null,
                tint = tone.content,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = tone.content,
            )
        }
    }
}

@Composable
private fun EmptyState() {
    RoundedCardContainer(
        cornerRadius = NeslandTokens.CardCorner,
        containerColor = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsIconBadge(
                iconRes = R.drawable.rounded_widgets_24,
                colorKey = "diagnostic_empty",
                iconSize = 24.dp,
            )
            TranslatableText(stringResId = R.string.card_diag_empty,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            TranslatableText(stringResId = R.string.card_diag_empty_desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DiagnosticNotice(diagnostic: CardDiagnostic) {
    val context = LocalContext.current
    val tone = when (diagnostic.severity) {
        DiagnosticSeverity.ERROR -> toneFor(ToneKind.ERROR)
        DiagnosticSeverity.WARNING -> toneFor(ToneKind.WARNING)
        DiagnosticSeverity.INFO -> toneFor(ToneKind.NEUTRAL)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = tone.container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(tone.iconRes),
                contentDescription = null,
                tint = tone.content,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = diagnosticText(context, diagnostic),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = tone.content,
            )
        }
    }
}

@Composable
private fun toneFor(kind: ToneKind): DiagnosticTone = when (kind) {
    ToneKind.ACTIVE -> DiagnosticTone(
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
        iconRes = R.drawable.rounded_check_circle_24,
    )
    ToneKind.WARNING -> DiagnosticTone(
        container = MaterialTheme.colorScheme.tertiaryContainer,
        content = MaterialTheme.colorScheme.onTertiaryContainer,
        iconRes = R.drawable.rounded_warning_24,
    )
    ToneKind.ERROR -> DiagnosticTone(
        container = MaterialTheme.colorScheme.errorContainer,
        content = MaterialTheme.colorScheme.onErrorContainer,
        iconRes = R.drawable.rounded_cancel_24,
    )
    ToneKind.NEUTRAL -> DiagnosticTone(
        container = MaterialTheme.colorScheme.surfaceContainerHighest,
        content = MaterialTheme.colorScheme.onSurfaceVariant,
        iconRes = R.drawable.rounded_info_24,
    )
}

private fun stateIcon(state: CardState): Int = when (state) {
    CardState.LIVE -> R.drawable.rounded_check_circle_24
    CardState.STAGED -> R.drawable.rounded_schedule_24
    CardState.HIDDEN -> R.drawable.rounded_visibility_off_24
    CardState.BLOCKED -> R.drawable.rounded_cancel_24
    CardState.EXPIRED -> R.drawable.rounded_timer_24
}

private fun stateLabel(state: CardState): Int = when (state) {
    CardState.LIVE -> R.string.card_diag_state_live
    CardState.STAGED -> R.string.card_diag_state_staged
    CardState.HIDDEN -> R.string.card_diag_state_hidden
    CardState.BLOCKED -> R.string.card_diag_state_blocked
    CardState.EXPIRED -> R.string.card_diag_state_expired
}

@Composable
private fun stateTone(state: CardState): DiagnosticTone = when (state) {
    CardState.LIVE -> toneFor(ToneKind.ACTIVE)
    CardState.STAGED -> DiagnosticTone(
        container = MaterialTheme.colorScheme.secondaryContainer,
        content = MaterialTheme.colorScheme.onSecondaryContainer,
        iconRes = R.drawable.rounded_schedule_24,
    )
    CardState.HIDDEN -> DiagnosticTone(
        container = MaterialTheme.colorScheme.surfaceContainerHighest,
        content = MaterialTheme.colorScheme.onSurfaceVariant,
        iconRes = R.drawable.rounded_visibility_off_24,
    )
    CardState.BLOCKED -> toneFor(ToneKind.ERROR)
    CardState.EXPIRED -> toneFor(ToneKind.WARNING)
}

fun diagnosticText(context: Context, diagnostic: CardDiagnostic): String {
    val resource = when (diagnostic.code) {
        DiagnosticCode.ISLAND_DISABLED -> R.string.card_diag_island_off
        DiagnosticCode.ISLAND_ACCESSIBILITY_DISABLED -> R.string.card_diag_accessibility_off
        DiagnosticCode.ISLAND_SERVICE_DISCONNECTED -> R.string.card_diag_service_off
        DiagnosticCode.BRIEF_DISABLED -> R.string.card_diag_brief_off
        DiagnosticCode.EXPIRED -> R.string.card_diag_expired
        DiagnosticCode.NO_VISIBLE_CONTENT -> R.string.card_diag_no_content
        DiagnosticCode.HIDDEN_COMPACT_ONLY -> R.string.card_diag_compact_only
        DiagnosticCode.OPEN_APP_BLOCKED -> R.string.card_diag_open_blocked
        DiagnosticCode.ATTACHMENT_NOT_DISPLAYED -> R.string.card_diag_attach
        DiagnosticCode.DUPLICATE_KEY -> R.string.card_diag_duplicate
        DiagnosticCode.ESSENTIALS_SIDE_BY_SIDE -> R.string.card_diag_essentials
        DiagnosticCode.ESSENTIALS_ACCESSIBILITY_ACTIVE -> R.string.card_diag_essentials_accessibility
        DiagnosticCode.TASKER_INTEGRATION_SIDE_BY_SIDE -> R.string.card_diag_tasker_integration
    }
    return if (diagnostic.arguments.isEmpty()) context.getString(resource)
    else context.getString(resource, *diagnostic.arguments.toTypedArray())
}
