package pl.nes0x.nesland.integration.builder

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import pl.nes0x.taskerislandintegration.design.HostDropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.ui.IslandHaptics
import com.sameerasw.essentials.ui.core.controls.Switch
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.Gesture
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.ui.preview.IslandPreviewTarget
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.IslandHapticTarget
import pl.nes0x.nesland.integration.api.IslandApiAccess
import pl.nes0x.nesland.integration.host.cardHapticOverrides
import pl.nes0x.nesland.integration.preview.AttachPreview
import pl.nes0x.nesland.integration.preview.BriefPreview
import pl.nes0x.nesland.integration.preview.ExpandedPreview
import pl.nes0x.nesland.integration.preview.ItemPreview
import pl.nes0x.nesland.integration.preview.NeslandCompactPreview
import pl.nes0x.nesland.integration.preview.NeslandEnginePreviewRenderer
import pl.nes0x.nesland.integration.preview.PreviewFeedback
import pl.nes0x.nesland.integration.preview.PreviewInteraction
import pl.nes0x.nesland.integration.preview.PreviewResult
import pl.nes0x.nesland.integration.preview.PreviewSection
import pl.nes0x.nesland.integration.preview.PreviewStage
import pl.nes0x.nesland.integration.preview.PreviewTarget
import pl.nes0x.nesland.integration.preview.dispatchPreviewEvent
import pl.nes0x.taskerislandintegration.builder.BuilderPreviewSurface
import pl.nes0x.taskerislandintegration.builder.actionSummary
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderFeedback
import pl.nes0x.taskerislandintegration.tasker.TaskerEventFilter

private fun PreviewFeedback.label(context: Context): String {
    val event = TaskerEventFilter.fromGesture(gesture)?.let { context.getString(it.label) } ?: gesture
    val commands = actionSummary(context, actions.joinToString("+"))
    val status = checked?.let { context.getString(if (it) R.string.preview_switch_on else R.string.preview_switch_off) }
    return listOfNotNull(event, commands, detail, status).filter(String::isNotBlank).joinToString(" · ")
}

internal data class BuilderPreviewModel(
    val mode: String,
    val configuration: IslandConfiguration,
    val expanded: Boolean,
    val previewEvent: String?,
    val feedback: BuilderFeedback,
    val detailsMaxHeight: Dp,
)

internal data class BuilderPreviewActions(
    val onExpandedChange: (Boolean) -> Unit,
    val onPreviewEvent: (String) -> Unit,
    val onOpenFeedback: () -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BuilderPreviewPanel(
    model: BuilderPreviewModel,
    actions: BuilderPreviewActions,
    modifier: Modifier = Modifier,
    scrollState: ScrollState,
) {
    val (mode, configuration, expanded, previewEvent, feedback, detailsMaxHeight) = model
    val onExpandedChange = actions.onExpandedChange
    val onPreviewEvent = actions.onPreviewEvent
    val onOpenFeedback = actions.onOpenFeedback
    val context = LocalContext.current
    val hasPreview = mode != CardCommand.MODE
    val simulator = remember(mode, configuration, context) {
        PreviewInteraction(mode, configuration, IslandApiAccess.allowOpen(context))
    }
    var simulation by remember(simulator) { mutableStateOf(simulator.initial()) }
    var testing by remember(simulator) { mutableStateOf(false) }
    var sendEvents by remember(simulator) { mutableStateOf(false) }
    var lifecycleMenu by remember { mutableStateOf(false) }
    var dispatchFeedback by remember(simulator) { mutableStateOf<String?>(null) }
    var expiryRun by remember(simulator) { mutableIntStateOf(0) }
    var timeoutConsumed by remember(simulator) { mutableStateOf(false) }
    val settings = remember(context) { SettingsRepository(context) }
    val haptics = remember(configuration) { configuration.cardHapticOverrides() }

    // The test switch is intentionally transient. No event can leave a closed preview.
    LaunchedEffect(expanded) {
        if (!expanded) {
            sendEvents = false
            testing = false
            simulation = simulator.initial()
            lifecycleMenu = false
            dispatchFeedback = null
            onPreviewEvent("")
        }
    }

    fun resetTest(active: Boolean) {
        simulation = simulator.initial()
        expiryRun++
        timeoutConsumed = false
        testing = active
        lifecycleMenu = false
        if (!active) sendEvents = false
        dispatchFeedback = null
        onPreviewEvent("")
    }

    fun applyResult(result: PreviewResult, restartTimeout: Boolean = true, surfaceLifecycle: Boolean = true) {
        val effective = if (surfaceLifecycle) simulator.withSurfaceLifecycle(simulation, result) else result
        simulation = effective.state
        testing = true
        if (restartTimeout) timeoutConsumed = false
        val live = sendEvents && expanded
        var sent = 0
        if (live) effective.callbacks.forEach { event ->
            runCatching { dispatchPreviewEvent(context.applicationContext, event) }.onSuccess { sent++ }
        }
        dispatchFeedback = when {
            effective.callbacks.isEmpty() -> context.getString(R.string.preview_events_none)
            live -> context.getString(R.string.preview_events_sent, sent, effective.callbacks.size)
            else -> context.getString(R.string.preview_events_simulated, effective.callbacks.size)
        }
        onPreviewEvent(effective.state.feedback.joinToString("\n") { it.label(context) })
    }

    fun tap(target: PreviewTarget, gesture: Gesture = Gesture.TAP) {
        val hapticTarget = when {
            mode == CardKind.OPTION.wire -> IslandHapticTarget.SWITCH
            target == PreviewTarget.LINE -> IslandHapticTarget.LINE
            target == PreviewTarget.BRIEF -> IslandHapticTarget.CARD
            else -> IslandHapticTarget.PILL
        }
        val override = when {
            gesture == Gesture.LONG_PRESS -> haptics.longPress
            mode == CardKind.OPTION.wire -> haptics.switch
            target == PreviewTarget.LINE -> haptics.line
            target == PreviewTarget.BRIEF -> haptics.card
            else -> haptics.pill
        }
        if (gesture == Gesture.LONG_PRESS) IslandHaptics.longPress(context, hapticTarget, override)
        else IslandHaptics.tap(context, hapticTarget, override)
        applyResult(simulator.tap(simulation, target, gesture))
        if (!expanded) onExpandedChange(true)
    }

    val compactGesture: (IslandPreviewTarget, Gesture) -> Unit = { target, gesture ->
        tap(if (target == IslandPreviewTarget.LINE) PreviewTarget.LINE else PreviewTarget.PILL, gesture)
    }
    val surfaceAction: (String, String, String, String) -> Unit = { gesture, actions, identifier, value ->
        val origin = if (!testing && gesture !in setOf("tap", "card_tap", "shown")) {
            simulation.copy(stage = if (mode == CardKind.ATTACH.wire) PreviewStage.ATTACH else PreviewStage.EXPANDED)
        } else simulation
        if (mode == CardKind.BRIEF.wire && gesture in setOf("tap", "card_tap")) {
            IslandHaptics.tap(context, IslandHapticTarget.CARD, haptics.card)
        }
        applyResult(simulator.control(origin, gesture, actions, identifier, value), surfaceLifecycle = gesture != "shown" && (testing || gesture in setOf("tap", "card_tap")))
    }

    LaunchedEffect(simulator, expanded, testing, simulation.stage, simulation.revision) {
        if (!expanded || !testing || timeoutConsumed) return@LaunchedEffect
        val timeout = when (simulation.stage) {
            PreviewStage.LINE -> simulator.peekMs
            PreviewStage.EXPANDED -> if (mode == CardKind.ITEM.wire) simulator.timeoutMs ?: settings.getIslandExpandedTimeoutMs() else 0L
            else -> 0L
        }
        if (timeout > 0) {
            kotlinx.coroutines.delay(timeout)
            if (simulation.stage == PreviewStage.LINE) {
                simulation = simulator.initial()
            } else {
                timeoutConsumed = true
                applyResult(simulator.lifecycle(simulation, CardEvent.TIMEOUT), restartTimeout = false)
            }
        }
    }
    LaunchedEffect(expanded, testing, simulator, expiryRun) {
        if (expanded && testing && simulator.expireMs != null) {
            kotlinx.coroutines.delay(simulator.expireMs)
            if (simulation.stage != PreviewStage.REMOVED) applyResult(simulator.lifecycle(simulation, CardEvent.EXPIRE))
        }
    }

    val previewConfiguration = remember(simulator, simulation.checked) { simulator.configurationFor(simulation) }
    BuilderPreviewSurface(
        modifier = modifier,
        hasPreview = hasPreview,
        expanded = expanded,
        onToggle = { onExpandedChange(!expanded) },
        feedback = feedback,
        onFeedback = onOpenFeedback,
        compact = { slot ->
            NeslandCompactPreview(
                mode = mode,
                configuration = configuration,
                modifier = slot,
                onCompactGesture = compactGesture,
                onOtherTap = { tap(if (mode == CardKind.BRIEF.wire) PreviewTarget.BRIEF else PreviewTarget.ATTACH) },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = detailsMaxHeight)
                .verticalScroll(scrollState)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    modifier = Modifier.translationEditTarget(R.string.preview_all_views),
                    selected = !testing,
                    onClick = { if (testing) resetTest(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.preview_all_views)) }
                SegmentedButton(
                    modifier = Modifier.translationEditTarget(R.string.preview_test_interaction),
                    selected = testing,
                    onClick = { if (!testing) resetTest(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.preview_test_interaction)) }
            }
            TranslatableText(
                stringResId = if (testing) R.string.preview_test_hint else R.string.preview_gallery_hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (testing) {
                when (simulation.stage) {
                    PreviewStage.PILL -> ItemPreview(mode, previewConfiguration, compactGesture, surfaceAction, showLine = false,
                        onDismiss = if (simulator.dismissible) ({ applyResult(simulator.lifecycle(simulation, CardEvent.DISMISS)) }) else null)
                    PreviewStage.LINE -> ItemPreview(mode, previewConfiguration, compactGesture, surfaceAction, showPill = false,
                        onDismiss = if (simulator.dismissible) ({ applyResult(simulator.lifecycle(simulation, CardEvent.DISMISS)) }) else null)
                    PreviewStage.EXPANDED -> ExpandedPreview(mode, previewConfiguration, surfaceAction)
                    PreviewStage.BRIEF -> PreviewSection(R.string.card_studio_preview_card) {
                        BriefPreview(previewConfiguration, surfaceAction)
                    }
                    PreviewStage.ATTACH -> {
                        AttachPreview(previewConfiguration)
                        ExpandedPreview(mode, previewConfiguration, surfaceAction)
                    }
                    PreviewStage.REMOVED -> TranslatableText(stringResId = R.string.preview_item_removed, style = MaterialTheme.typography.bodyMedium)
                }
                if (mode == CardKind.OPTION.wire) TranslatableText(
                    stringResId = if (simulation.checked) R.string.preview_switch_on else R.string.preview_switch_off,
                    style = MaterialTheme.typography.labelMedium,
                )
            } else {
                NeslandEnginePreviewRenderer.Component(
                    mode = mode,
                    configuration = previewConfiguration,
                    includeSurface = true,
                    showCaption = false,
                    compact = false,
                    capsulePreview = false,
                    onCompactGesture = compactGesture,
                    onAction = surfaceAction,
                )
            }
            if (testing) {
                val lastAction = previewEvent?.takeIf { it.isNotBlank() }
                if (lastAction != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TranslatableText(stringResId = R.string.preview_result_title, style = MaterialTheme.typography.labelLarge)
                            Text(lastAction, style = MaterialTheme.typography.bodyMedium)
                            dispatchFeedback?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            TranslatableText(stringResId = R.string.preview_send_events, style = MaterialTheme.typography.labelLarge)
                            TranslatableText(
                                stringResId = if (sendEvents) R.string.preview_send_events_warning else R.string.preview_simulation_only,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (sendEvents) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = sendEvents, onCheckedChange = { sendEvents = it }, modifier = Modifier.testTag("builder_preview_live_events"))
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box {
                        FilledTonalButton(modifier = Modifier.translationEditTarget(R.string.preview_test_events), onClick = { lifecycleMenu = true }) { Text(stringResource(R.string.preview_test_events)) }
                        DropdownMenu(expanded = lifecycleMenu, onDismissRequest = { lifecycleMenu = false }) {
                            val events = buildList {
                                if (mode == CardKind.ITEM.wire) {
                                    add(CardEvent.OPEN)
                                    if (simulator.dismissible) add(CardEvent.DISMISS)
                                    if (simulator.hasExpanded) add(CardEvent.TIMEOUT)
                                }
                                if (simulator.hasExpanded) { add(CardEvent.SHOWN); add(CardEvent.HIDDEN) }
                                add(CardEvent.EXPIRE)
                            }
                            events.forEach { event ->
                                val label = when (event) {
                                    CardEvent.OPEN -> R.string.preview_trigger_open
                                    CardEvent.DISMISS -> R.string.preview_trigger_dismiss
                                    CardEvent.TIMEOUT -> R.string.preview_trigger_timeout
                                    CardEvent.SHOWN -> R.string.preview_trigger_shown
                                    CardEvent.HIDDEN -> R.string.preview_trigger_hidden
                                    else -> R.string.preview_trigger_expire
                                }
                                HostDropdownMenuItem(labelRes = label, onDismiss = { lifecycleMenu = false }, onClick = {
                                    lifecycleMenu = false
                                    applyResult(simulator.lifecycle(simulation, event), surfaceLifecycle = event != CardEvent.SHOWN && event != CardEvent.HIDDEN)
                                })
                            }
                        }
                    }
                    OutlinedButton(modifier = Modifier.translationEditTarget(R.string.preview_restart), onClick = { resetTest(true) }) { Text(stringResource(R.string.preview_restart)) }
                }
            }
        }
    }
}
