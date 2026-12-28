package pl.nes0x.nesland.ui.onboarding

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.NotificationEdgeStart
import com.sameerasw.essentials.island.model.NotificationGestures
import com.sameerasw.essentials.island.model.PanelAction
import com.sameerasw.essentials.ui.features.display.sheets.labelRes
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandTokens

/** The horizontal portion of the real notification gesture setting, in preview coordinates. */
internal fun tutorialAccessZoneContains(x: Float, width: Float, percent: Int, right: Boolean): Boolean {
    if (width <= 0f || x < 0f || x > width || percent <= 0) return false
    val zoneWidth = width * percent.coerceAtMost(100) / 100f
    return if (right) x >= width - zoneWidth else x <= zoneWidth
}

/** An inactive real setting still has a useful illustrative demo, without changing preferences. */
internal fun tutorialExampleGestures(gestures: NotificationGestures): NotificationGestures =
    if (gestures.panel != PanelAction.SYSTEM && gestures.edge > 0) gestures
    else gestures.copy(
        panel = if (gestures.panel == PanelAction.SYSTEM) PanelAction.ESSENTIALS else gestures.panel,
        edge = 50,
        right = false,
        edgeStart = NotificationEdgeStart.TOP,
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TutorialAccessBar() {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context) }
    var gestures by remember(settings) { mutableStateOf(NotificationGestures.load(settings)) }
    fun update(value: NotificationGestures) {
        gestures = value
        value.save(settings)
    }

    val example = tutorialExampleGestures(gestures)
    TutorialZonePreview(example, illustrative = example != gestures)
    TutorialCustomization {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(NeslandTokens.CardCorner),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TranslatableText(stringResId = R.string.tutorial_panel_choice, style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NotificationGestures.panels.forEach { panel ->
                        FilterChip(
                            modifier = Modifier.translationEditTarget(panel.labelRes()),
                            selected = gestures.panel == panel,
                            onClick = { update(gestures.copy(panel = panel)) },
                            label = { Text(stringResource(panel.labelRes())) },
                        )
                    }
                }
                if (gestures.panel != PanelAction.SYSTEM) {
                    TranslatableText(stringResId = R.string.tutorial_zone_width, formatArgs = listOf(gestures.edge), style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = gestures.edge.toFloat(),
                        onValueChange = { gestures = gestures.copy(edge = it.toInt()) },
                        onValueChangeFinished = { gestures.save(settings) },
                        valueRange = 0f..100f,
                        steps = 9,
                    )
                    if (gestures.edge in 1..99) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                modifier = Modifier.translationEditTarget(R.string.tutorial_zone_left),
                                selected = !gestures.right,
                                onClick = { update(gestures.copy(right = false)) },
                                label = { Text(stringResource(R.string.tutorial_zone_left)) },
                            )
                            FilterChip(
                                modifier = Modifier.translationEditTarget(R.string.tutorial_zone_right),
                                selected = gestures.right,
                                onClick = { update(gestures.copy(right = true)) },
                                label = { Text(stringResource(R.string.tutorial_zone_right)) },
                            )
                        }
                    }
                    if (gestures.edge > 0) {
                        TranslatableText(stringResId = R.string.panel_edge_start, style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                NotificationEdgeStart.AUTO to R.string.panel_edge_start_auto,
                                NotificationEdgeStart.TOP to R.string.panel_edge_start_top,
                                NotificationEdgeStart.BELOW to R.string.panel_edge_start_below,
                            ).forEach { (start, label) ->
                                FilterChip(
                                    modifier = Modifier.translationEditTarget(label),
                                    selected = gestures.edgeStart == start,
                                    onClick = { update(gestures.copy(edgeStart = start)) },
                                    label = { Text(stringResource(label)) },
                                )
                            }
                        }
                    }
                }
            }
        }
        TranslatableText(stringResId = R.string.tutorial_access_permission, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun TutorialZonePreview(gestures: NotificationGestures, illustrative: Boolean) {
    val below = gestures.startsBelowStatusBar(landscape = false)
    var result by remember(gestures) { mutableStateOf<Boolean?>(null) }
    val reduce = tutorialReducedMotion()
    var replay by remember(gestures) { mutableStateOf(0) }
    val cue = remember { Animatable(0f) }
    // A single short downward cue, only while this example is composed.
    LaunchedEffect(gestures, replay, reduce) { cue.snapTo(0f); if (reduce) cue.snapTo(1f) else cue.animateTo(1f, tween(650)) }
    val swipeLabel = stringResource(R.string.tutorial_zone_a11y)
    Surface(shape = RoundedCornerShape(NeslandTokens.CardCorner), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TutorialExampleHeader(if (illustrative) R.string.tutorial_zone_demo_only else R.string.tutorial_zone_real_preview)
            TutorialStage(
                modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp)
                    .semantics {
                        contentDescription = swipeLabel
                        onClick(label = swipeLabel) { result = true; true }
                    }
                    .pointerInput(gestures) {
                        var inZone = false
                        var distance = 0f
                        detectVerticalDragGestures(
                            onDragStart = { start ->
                                val stripTop = if (below) 30.dp.toPx() else 0f
                                inZone = tutorialAccessZoneContains(start.x, size.width.toFloat(), gestures.edge, gestures.right) &&
                                    start.y in stripTop..(stripTop + 40.dp.toPx())
                                distance = 0f
                            },
                            onVerticalDrag = { change, amount ->
                                distance += amount
                                change.consume()
                            },
                            onDragEnd = { if (distance > 18.dp.toPx()) result = inZone },
                        )
                    },
            ) {
                Box(
                    Modifier.align(if (gestures.right) Alignment.TopEnd else Alignment.TopStart)
                        .offset(y = if (below) 30.dp else 0.dp)
                        .fillMaxWidth(gestures.edge / 100f)
                        .height(30.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                )
                Row(
                    Modifier.fillMaxWidth().height(30.dp).padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TranslatableText(stringResId = R.string.tutorial_sample_time, style = MaterialTheme.typography.labelMedium)
                    TranslatableText(stringResId = R.string.tutorial_sample_battery, style = MaterialTheme.typography.labelMedium)
                }
                if (result == null) {
                    Box(
                        Modifier.align(if (gestures.right) Alignment.TopEnd else Alignment.TopStart)
                            .fillMaxWidth(gestures.edge / 100f)
                            .offset(y = (if (below) 32.dp else 2.dp) + 52.dp * cue.value),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Icon(painterResource(R.drawable.rounded_south_24), null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = result != null,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 42.dp, start = 10.dp, end = 10.dp),
                    enter = slideInVertically(tween(if (reduce) 0 else 220)) { -it / 3 } + fadeIn(tween(if (reduce) 0 else 180)),
                    exit = slideOutVertically(tween(if (reduce) 0 else 160)) { -it / 3 } + fadeOut(tween(if (reduce) 0 else 130)),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(painterResource(R.drawable.rounded_notifications_unread_24), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                                TranslatableText(stringResId = if (result == true) gestures.panel.labelRes() else R.string.panel_android, style = MaterialTheme.typography.titleMedium)
                            }
                            TutorialCue(R.drawable.rounded_notifications_unread_24, R.string.tutorial_sample_notification_title, Modifier.fillMaxWidth())
                            TutorialCue(R.drawable.rounded_schedule_24, R.string.tutorial_sample_notification_second, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            TranslatableText(stringResId = when (result) { null -> R.string.tutorial_zone_active_hint; true -> R.string.tutorial_zone_success; false -> R.string.tutorial_zone_retry }, style = MaterialTheme.typography.bodyMedium)
            if (result != null) FilledTonalButton(onClick = { result = null; replay++ }, modifier = Modifier.translationEditTarget(R.string.tutorial_retry_sample).fillMaxWidth()) { Text(stringResource(R.string.tutorial_retry_sample)) }
        }
    }
}
