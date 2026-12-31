package pl.nes0x.nesland.ui.onboarding

import android.content.Context
import android.os.PowerManager
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import pl.nes0x.taskerislandintegration.design.HostActionTarget
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.gestures.CompactGestures
import com.sameerasw.essentials.island.service.CameraGeometryResolver
import com.sameerasw.essentials.island.state.*
import com.sameerasw.essentials.island.ui.IslandActions
import com.sameerasw.essentials.island.ui.IslandMotion
import com.sameerasw.essentials.island.ui.IslandMotionProfile
import com.sameerasw.essentials.island.ui.IslandLayoutEnvironment
import com.sameerasw.essentials.island.ui.islandLayoutSpec
import kotlinx.coroutines.flow.conflate
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.preview.IslandPreviewViewportFrame
import pl.nes0x.nesland.integration.preview.IsolatedIslandPreviewViewport
import pl.nes0x.nesland.ui.design.NeslandTokens

internal sealed interface TutorialIslandExample {
    data class Elements(val time: Boolean, val battery: Boolean, val media: Boolean, val overview: Boolean) : TutorialIslandExample
    data class Notifications(val enabled: Boolean, val skipSilent: Boolean) : TutorialIslandExample
    data class Creator(val temperature: Int = 21, val showLine: Boolean = false) : TutorialIslandExample
    data class Preset(
        val elements: Elements,
        val notifications: Boolean,
        val network: Boolean,
        val maxItems: Int,
        val navigation: Boolean = false,
        val calendar: Boolean = false,
        val alarm: Boolean = false,
        val signal: Boolean = false,
        val sound: Boolean = false,
        val extraSamples: Set<String> = emptySet(),
        val playground: Boolean = false,
    ) : TutorialIslandExample
}

/** Choosing to demonstrate disabled examples must not change any preference or draft. */
internal fun TutorialIslandExample.forTutorialSample(sampleOnly: Boolean): TutorialIslandExample =
    if (!sampleOnly) this else when (this) {
        is TutorialIslandExample.Elements -> TutorialIslandExample.Elements(true, true, true, true)
        is TutorialIslandExample.Notifications -> copy(enabled = true)
        is TutorialIslandExample.Creator, is TutorialIslandExample.Preset -> this
    }

/** Exactly the live renderer and controller, with only synthetic items in the session. */
@Composable
internal fun TutorialRuntimeIsland(
    example: TutorialIslandExample,
    previewSettings: SettingsRepository? = null,
    previewRevision: Int = 0,
    playgroundMaxHeight: androidx.compose.ui.unit.Dp = 260.dp,
) {
    val context = LocalContext.current
    val settings = remember(context, previewSettings) { previewSettings ?: SettingsRepository(context) }
    val observedRevision by produceState(0, settings) {
        if (!settings.isPreview) settings.observeKeyChanges().conflate().collect { value++ }
    }
    val revision = if (settings.isPreview) previewRevision else observedRevision
    val motion = remember(settings) {
        if (settings.isPreview) IslandMotionProfile(settings.islandAnimationConfig()) else IslandMotion
    }
    if (settings.isPreview) SideEffect { motion.updateConfiguration(settings.islandAnimationConfig()) }
    var sampleOnly by remember(example::class) { mutableStateOf(false) }
    val displayedExample = example.forTutorialSample(sampleOnly)
    val preset = displayedExample as? TutorialIslandExample.Preset
    val playground = preset?.playground == true
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NeslandTokens.CardCorner),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TutorialExampleHeader(if (playground) R.string.playground_preview else if (preset == null) R.string.tutorial_sample_label else R.string.preset_preview_label)
            BoxWithConstraints(
                Modifier.fillMaxWidth(),
            ) {
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.roundToPx() }
                val sampleHeight = if (playground) playgroundMaxHeight else 330.dp
                val heightPx = with(density) { sampleHeight.roundToPx() }
                val geometry = remember(widthPx, density, revision) {
                    val real = CameraGeometryResolver.resolve(context, context.getSystemService(Context.WINDOW_SERVICE) as WindowManager, settings)
                    // The example is embedded in an inset viewport; retain the measured slot and
                    // layout settings, but move the physical screen anchor to its local origin.
                    real.copy(
                        centerX = (real.centerX / real.screenWidth.coerceAtLeast(1) * widthPx).coerceIn(0f, widthPx.toFloat()),
                        centerY = if (playground) (real.centerY / real.screenHeight.coerceAtLeast(1) * heightPx).coerceIn(real.radius, maxOf(real.radius, heightPx * .35f))
                        else real.radius + real.verticalGap + with(density) { 8.dp.toPx() },
                        screenWidth = widthPx,
                        screenHeight = heightPx,
                    )
                }
                val spec = remember(geometry, revision) {
                    settings.islandLayoutSpec(
                        IslandLayoutEnvironment(
                            geometry, density.density, false,
                            context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true,
                        ),
                    ).copy(maxExpandedHeight = sampleHeight - 22.dp, backdropBlur = false)
                }
                val currentGeometry by rememberUpdatedState(geometry)
                val handler = remember(settings) { Handler(Looper.getMainLooper()) }
                val controller = remember(settings) {
                    IslandController(handler.delayScheduler(), publishGlobalItems = false) { currentGeometry.anchor }
                }
                val onExpand = remember(controller) { { key: String -> controller.expand(key, manual = true); Unit } }
                val items = tutorialIslandItems(displayedExample, settings, revision, onExpand)
                val availableOverview = items.any { it.key == TUTORIAL_OVERVIEW_KEY }
                val foreground = items.firstOrNull { it.line != null && it.expanded != null }
                val state by controller.state.collectAsState()
                val primaryKey = TUTORIAL_OVERVIEW_KEY.takeIf { availableOverview }
                val actions = remember(controller, primaryKey, availableOverview, playground) {
                    TutorialIslandActions(controller, primaryKey, availableOverview,
                        previewOffset = { if (playground) currentGeometry.centerX - currentGeometry.screenWidth / 2f else 0f })
                }
                LaunchedEffect(items, revision, spec) {
                    controller.lineStageEnabled = settings.isIslandLineStageEnabled()
                    controller.expandedTimeoutMs = settings.getIslandExpandedTimeoutMs()
                    controller.opensOnExpandedTap = { it.key != TUTORIAL_OVERVIEW_KEY && settings.isIslandTapToOpenExpandedEnabled() }
                    controller.inlinePeekEnabled = settings.isIslandInlinePeekEnabled()
                    controller.maxCells = (if (playground) settings.getIslandMaxItems() else preset?.maxItems ?: settings.getIslandMaxItems()) * 2
                    controller.balanceCompact = spec.balanceCompact
                    controller.chipsEnabled = spec.chips
                    controller.secondaryBubbleEnabled = settings.isIslandSecondaryBubbleEnabled()
                    controller.secondaryBubbleMax = settings.getIslandNotifHubIcons()
                    controller.bubbleOnRight = spec.bubbleOnRight
                    controller.splitBubbles = spec.splitBubbles
                    controller.fallbackTapKey = { primaryKey }
                    controller.setBubbledSources(items.mapNotNull { it.priorityGroup }.filter { settings.isIslandShowInBubble(it) }.toSet())
                    controller.setItems("tutorial", items)
                    controller.relayout()
                }
                DisposableEffect(controller) {
                    onDispose { controller.collapseAnimator = null; controller.setItems("tutorial", emptyList()); handler.removeCallbacksAndMessages(null) }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TutorialStage {
                if (items.isEmpty() && !playground) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TranslatableText(stringResId = R.string.tutorial_sample_disabled, style = MaterialTheme.typography.bodyMedium)
                        HostActionTarget(R.string.tutorial_try_sample) { target ->
                            FilledTonalButton(onClick = { sampleOnly = true }, modifier = target) { Text(stringResource(R.string.tutorial_try_sample)) }
                        }
                    }
                } else {
                    val targetHeight = when {
                        state.stage == IslandStage.Expanded -> sampleHeight
                        preset != null && state.stage != IslandStage.Line -> (spec.compactHeight + 24.dp).coerceAtLeast(88.dp)
                        else -> 176.dp
                    }
                    Box(Modifier.fillMaxWidth()) {
                        IsolatedIslandPreviewViewport(
                            frame = IslandPreviewViewportFrame(state, spec, geometry, targetHeight),
                            actions = actions,
                            registerCollapseAnimator = { controller.collapseAnimator = it },
                            modifier = Modifier.testTag(if (playground) "playground_runtime_island_viewport" else "tutorial_runtime_island_viewport"),
                            motion = motion,
                        )
                        if (preset == null && (state.stage == IslandStage.Hidden || state.stage == IslandStage.Compact)) {
                            val cue = when (displayedExample) {
                                is TutorialIslandExample.Elements -> R.string.tutorial_sample_gestures
                                is TutorialIslandExample.Notifications -> R.string.tutorial_notification_demo_hint
                                is TutorialIslandExample.Creator -> R.string.tutorial_creator_draft_hint
                                is TutorialIslandExample.Preset -> R.string.preset_preview_label
                            }
                            TutorialEntrance(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)) {
                                TutorialCue(R.drawable.rounded_motion_play_24, cue, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                }
                if (playground) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        val target = foreground ?: items.firstOrNull { it.expanded != null }
                        TextButton(onClick = { target?.let { controller.expand(it.key, manual = true) } },
                            enabled = target != null) { Text(stringResource(R.string.tutorial_expand_action)) }
                        TextButton(onClick = {
                            items.firstOrNull { it.line != null }?.let {
                                controller.collapseImmediately()
                                controller.peek(it.key, settings.getIslandPeekDurationMs())
                            }
                        }, enabled = settings.isIslandLineStageEnabled() && items.any { it.line != null }) {
                            Text(stringResource(R.string.tutorial_sample_show_line))
                        }
                        TextButton(onClick = controller::collapse,
                            enabled = state.stage == IslandStage.Expanded || state.stage == IslandStage.Line) {
                            Text(stringResource(R.string.tutorial_collapse_action))
                        }
                    }
                }
                if (items.isNotEmpty() && !playground) {
                    TutorialEntrance(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val stageLabel = when (state.stage) {
                                IslandStage.Hidden, IslandStage.Compact -> R.string.tutorial_stage_compact
                                IslandStage.Line -> R.string.tutorial_stage_line
                                IslandStage.Expanded -> R.string.tutorial_stage_expanded
                            }
                            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween) {
                                TranslatableText(stringResId = stageLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                if (state.stage == IslandStage.Expanded || state.stage == IslandStage.Line) {
                                    HostActionTarget(R.string.tutorial_collapse_action) { target ->
                                        TextButton(onClick = controller::collapse, modifier = target) { Text(stringResource(R.string.tutorial_collapse_action)) }
                                    }
                                }
                            }
                            val target = foreground ?: items.firstOrNull { it.expanded != null && it.key != TUTORIAL_OVERVIEW_KEY }
                            if (target != null && preset == null) {
                                val actionLabel = if (displayedExample is TutorialIslandExample.Notifications) R.string.tutorial_receive_sample else R.string.tutorial_expand_action
                                HostActionTarget(actionLabel, modifier = Modifier.fillMaxWidth()) { actionTarget ->
                                    FilledTonalButton(
                                        onClick = {
                                            controller.collapseImmediately()
                                            if (displayedExample is TutorialIslandExample.Notifications && settings.isIslandLineStageEnabled() && target.line != null) {
                                                controller.peek(target.key, settings.getIslandPeekDurationMs())
                                            } else controller.expand(target.key, manual = true)
                                        },
                                        modifier = actionTarget,
                                    ) {
                                        Icon(painterResource(if (displayedExample is TutorialIslandExample.Notifications) R.drawable.rounded_notifications_unread_24 else R.drawable.rounded_motion_play_24), null, Modifier.size(20.dp))
                                        Spacer(Modifier.size(8.dp))
                                        Text(stringResource(actionLabel))
                                    }
                                }
                            }
                            if (preset == null && foreground != null && settings.isIslandLineStageEnabled() && displayedExample !is TutorialIslandExample.Notifications) {
                                HostActionTarget(R.string.tutorial_sample_show_line, modifier = Modifier.fillMaxWidth()) { actionTarget ->
                                    OutlinedButton(onClick = { controller.collapseImmediately(); controller.peek(foreground.key, settings.getIslandPeekDurationMs()) }, modifier = actionTarget) {
                                        Text(stringResource(R.string.tutorial_sample_show_line))
                                    }
                                }
                            }
                            if (availableOverview && state.focusedKey != TUTORIAL_OVERVIEW_KEY) {
                                HostActionTarget(R.string.tutorial_sample_show_overview, modifier = Modifier.fillMaxWidth()) { actionTarget ->
                                    OutlinedButton(onClick = { controller.expand(TUTORIAL_OVERVIEW_KEY, manual = true) }, modifier = actionTarget) {
                                        Text(stringResource(R.string.tutorial_sample_show_overview))
                                    }
                                }
                            }
                            if (sampleOnly) HostActionTarget(R.string.tutorial_use_my_settings, modifier = Modifier.fillMaxWidth()) { actionTarget ->
                                TextButton(onClick = { sampleOnly = false }, modifier = actionTarget) { Text(stringResource(R.string.tutorial_use_my_settings)) }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

internal class TutorialIslandActions(
    private val controller: IslandController,
    private val primaryKey: String?,
    private val overview: Boolean,
    private val previewOffset: () -> Float = { 0f },
) : IslandActions {
    override val previewHorizontalOffset: Float get() = previewOffset()
    override val isolatedPreview = true
    override val compactGestures: CompactGestures = object : CompactGestures by CompactGestures.None {
        override val hasLongPress = overview
        override val longPressOpensBrief = overview
        override fun longPress() { if (overview) controller.expand(TUTORIAL_OVERVIEW_KEY, manual = true) }
    }
    override fun onTap(itemKey: String?): IslandTapOutcome = controller.onTapOutcome(itemKey ?: primaryKey)
    override fun onLongPress(itemKey: String?) = controller.onLongPress(itemKey)
    override fun onHold(held: Boolean) = controller.setUserHold(held)

    override fun onCollapse() = controller.collapse()
    override fun onDismiss() = controller.dismissFocused()
    override fun onDismissIsland() = controller.collapse()
    override fun onOpenFocused() = controller.collapse()
    override fun onInteraction() = controller.onUserInteraction()
    override fun onTextInputChanged(active: Boolean) = Unit
    override fun onAdvance() = controller.advanceFocused()
    override fun onExpandItem(itemKey: String) = controller.expand(itemKey, manual = true)
}
