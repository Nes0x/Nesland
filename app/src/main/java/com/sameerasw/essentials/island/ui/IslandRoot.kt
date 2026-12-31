package com.sameerasw.essentials.island.ui

import java.util.HashMap
import kotlinx.coroutines.CoroutineScope
import android.view.View
import android.content.Context
import android.graphics.Paint
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableFloatState
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.sameerasw.essentials.island.plugins.brief.rememberSettledItems
import com.sameerasw.essentials.island.service.islandDrawViewport
import com.sameerasw.essentials.island.state.CameraGeometry
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import com.sameerasw.essentials.island.state.IslandItemsState
import com.sameerasw.essentials.translation.TranslatableText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshotFlow
import kotlin.math.hypot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.sameerasw.essentials.island.state.IslandCollapseAnimator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import pl.nes0x.nesland.R
import androidx.compose.ui.unit.Dp
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.sameerasw.essentials.island.plugins.brief.BriefCarouselItem
import com.sameerasw.essentials.island.model.IslandShade
import com.sameerasw.essentials.island.model.IslandTapOutcome
import com.sameerasw.essentials.island.model.SideBubblePriority
import pl.nes0x.nesland.haptics.IslandHapticOverrides
import pl.nes0x.nesland.haptics.IslandHapticTarget
import com.sameerasw.essentials.island.plugins.brief.BriefMore
import com.sameerasw.essentials.island.plugins.brief.BriefMoreRow
import com.sameerasw.essentials.island.plugins.brief.BriefPlugin
import com.sameerasw.essentials.island.plugins.media.MediaPlugin
import com.sameerasw.essentials.island.ui.components.LocalIslandIconColor
import com.sameerasw.essentials.island.ui.components.LocalIslandContentColors
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntSizeAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.platform.LocalConfiguration
import com.sameerasw.essentials.data.repository.SettingsRepository
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import com.sameerasw.essentials.island.gestures.CompactGestures
import com.sameerasw.essentials.island.gestures.IslandSlideFeedback
import com.sameerasw.essentials.island.gestures.SlideFeedback
import com.sameerasw.essentials.island.ui.components.SlideFeedbackCompact
import com.sameerasw.essentials.island.model.IslandAttachment
import com.sameerasw.essentials.island.model.IslandAttachments
import com.sameerasw.island.sdk.IslandAnchor
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.ExpandedSurfaceStyle
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateMapOf
import com.sameerasw.essentials.island.plugins.media.particles.MediaVisualGeometry
import com.sameerasw.essentials.island.plugins.media.particles.MediaCameraGeometry
import com.sameerasw.essentials.island.plugins.media.particles.GeminiParticlePill
import com.sameerasw.essentials.island.plugins.media.particles.ParticleFieldStyle
import com.sameerasw.essentials.island.plugins.media.MediaSurface
import com.sameerasw.essentials.island.ui.components.islandAccent
import com.sameerasw.essentials.island.model.IslandShake
import com.sameerasw.essentials.island.model.OutlineEffect
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import com.sameerasw.essentials.island.model.SideBubble
import com.sameerasw.essentials.island.state.CompactCellWidths
import com.sameerasw.essentials.island.state.CompactSideLimits
import com.sameerasw.essentials.island.model.StackIcon
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.plugins.notifications.NotificationsPlugin
import com.sameerasw.essentials.island.state.IslandUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlin.math.roundToInt

interface IslandActions {
    val isolatedPreview: Boolean get() = false
    val previewHorizontalOffset: Float get() = 0f
    val rejections: Flow<Unit> get() = emptyFlow()
    fun onTap(itemKey: String?): IslandTapOutcome
    fun onLongPress(itemKey: String?)
    fun onCollapse()
    fun onDismiss(): Boolean
    fun onDismissIsland() {}
    fun onOpenFocused()
    fun onItemOpenRequested(itemKey: String) {}
    fun onItemTapped(itemKey: String) {}
    fun onItemHeld(itemKey: String) {}
    fun onInteraction()
    fun onHold(held: Boolean) {}
    fun onTextInputChanged(active: Boolean)
    fun onAdvance(): Boolean
    fun onExpandItem(itemKey: String) {}
    val compactGestures: CompactGestures get() = CompactGestures.None
}

private val LocalLineInset = compositionLocalOf { 0.dp to 0.dp }
private val LocalLineLeading = compositionLocalOf<LineLeading?> { null }

private data class ContentKey(val stage: IslandStage, val itemKey: String?)

private enum class SwipeIntent { Hide, Dismiss }

// The window never moves; the surface is always horizontally centred in it (= on the camera).
// Only the surface's width/height/corner animate, read in layout/draw so frames don't recompose.
internal fun readableOnDark(color: Color): Color {
    var result = color
    var steps = 0
    while (result.luminance() < 0.4f && steps < 10) {
        result = androidx.compose.ui.graphics.lerp(result, Color.White, 0.12f)
        steps++
    }
    return result
}


private const val SURFACE_PULSE_DURATION_MS = 1450

/** Holds the island state with explicit types so the content lambda captures one value. */
private class IslandRootRenderer(
    val motion: IslandMotionProfile,
    val stage: IslandStage,
    val actions: IslandActions,
    val activeOwner: String?,
    val liquidField: LiquidField,
    val density: Density,
    val queueShown: Boolean,
    val spec: IslandLayoutSpec,
    val focusedItem: IslandItem?,
    val attachment: IslandAttachment?,
    val attachmentShown: Boolean,
    val attachmentPresence: Animatable<Float, AnimationVector1D>,
    val collapse: IslandDrag,
    val squash: Animatable<Float, AnimationVector1D>,
    val dismissPull: IslandDrag,
    val cameraSlotPx: Int,
    val shiftHold: FloatArray,
    val lineShift: Animatable<Float, AnimationVector1D>,
    val hasCompactCells: Boolean,
    val splitSlot: IslandBubbleSlot,
    val slots: List<IslandBubbleSlot>,
    val bubbleGapPx: Int,
    val slackAnim: Animatable<Float, AnimationVector1D>,
    val compactPresence: Animatable<Float, AnimationVector1D>,
    val suppressShift: Boolean,
    val mainSlot: IslandBubbleSlot,
    val surfaceTopPx: Int,
    val attachmentGapPx: Int,
    val bubbleOnlyLayout: Boolean,
    val ownsShell: Boolean,
    val bubbleSizePx: Int,
    val compactHeightPx: Float,
    val state: IslandUiState,
    val minSurfaceHeight: Int,
    val fallbackCompact: IntSize,
    val sweepAlpha: Animatable<Float, AnimationVector1D>,
    val collapsingStage: Boolean,
    val shake: Animatable<Float, AnimationVector1D>,
    val jelly: CompactJellyState,
    val jellyRangePx: Float,
    val gulp: Animatable<Float, AnimationVector1D>,
    val surfaceLiquid: LiquidBody,
    val vanish: Animatable<Float, AnimationVector1D>,
    val shadowFactor: State<Float>,
    val shadowIntensity: State<Float>,
    val expandedCornerPx: Float,
    val shadowPaint: Paint,
    val shadowBlurCache: ShadowBlurCache,
    val effectShadow: Animatable<Float, AnimationVector1D>,
    val layeredSurface: Boolean,
    val pulse: Animatable<Float, AnimationVector1D>,
    val pulseAccent: Color?,
    val pulsePaint: Paint,
    val pulseBlur: BlurMaskFilter?,
    val sweep: Animatable<Float, AnimationVector1D>,
    val seamCornerPx: Float,
    val surfaceShape: Shape,
    val key: ContentKey,
    val minSurfaceWidth: Int,
    val previewCompactSize: IntArray,
    val holdSize: IntArray,
    val expandedHeight: IntArray,
    val outsetPx: Float,
    val growTarget: IntArray,
    val growFrom: IntArray,
    val growFlags: BooleanArray,
    val openingStage: Boolean,
    val transitionStyle: IslandAnimationStyle,
    val shellTransitionStyle: IslandAnimationStyle,
    val scope: CoroutineScope,
    val context: Context,
    val wiggle: Animatable<Float, AnimationVector1D>,
    val view: View,
    val dismissOffset: IslandDrag,
    val dropOffset: IslandDrag,
    val carouselProgress: Animatable<Float, AnimationVector1D>,
    val showCameraRing: Boolean,
    val lastItems: HashMap<String, IslandItem>,
    val reportedAccents: SnapshotStateMap<String, Color>,
    val cameraGeometry: CameraGeometry?,
    val targetSpec: IslandLayoutSpec,
    val surfacePulse: Animatable<Float, AnimationVector1D>,
    val lightOpeningPulse: Animatable<Float, AnimationVector1D>,
    val queueBelow: Animatable<Float, AnimationVector1D>,
    val queueBond: LiquidBond,
    val edgeShift: MutableFloatState,
    val liveSurfaceHeight: MutableIntState,
    val pillReveal: Animatable<Float, AnimationVector1D>,
    val liveSurfaceWidth: MutableIntState,
    val queueWidthAnim: Animatable<Float, AnimationVector1D>,
    val growProgress: MutableFloatState,
    val animatedOutlineColor: State<Color>?,
    val outlineAlphaState: State<Float>,
    val fullStack: List<StackIcon>,
    val stackReversed: Boolean,
    val foreignStack: List<StackIcon>,
    val foreignStackOwner: IslandItem?,
    val notificationStack: Boolean,
    val dismissThresholdPx: Float,
    val backdropSlot: IslandBackdropSlot,
    val contentAlpha: Animatable<Float, AnimationVector1D>,
    val inlineQueue: LineLeading,
    val layerSizes: HashMap<Any, IntSize>,
    val contentMotion: Animatable<Float, AnimationVector1D>,
    val contentShiftPx: Float,
    val contentOriginX: Float,
    val carouselSnapshot: GraphicsLayer,
    val outgoingMotion: Animatable<Float, AnimationVector1D>,
    val outgoingAlpha: Animatable<Float, AnimationVector1D>,
    val morphOrigin: FloatArray,
    val morph: IslandMorph,
    val inlineLineQueue: Boolean,
    val backdropSink: IslandBackdropSlot,
    val lineInsets: Pair<Dp, Dp>,
    val mainCompact: CompactBubble,
    val splitCompact: CompactBubble,
    val compactSlack: MutableIntState,
    val compactBaseWidth: MutableIntState,
    val compactNeed: MutableIntState,
    val compactNeedSplit: MutableIntState,
    val previewNearSide: MutableIntState,
    val iconColorState: State<Color>,
    windowWidthState: MutableState<Int>,
    visualRootCoordinatesState: MutableState<LayoutCoordinates?>,
    currentStateState: State<IslandUiState>,
    splitBlendState: State<Float>,
    balanceState: State<Float>,
    bondState: State<Float>,
    collapseStepState: State<Float>,
    shadowAccentState: State<Color>,
    liveNotificationReversedState: State<Boolean>,
    visualBoundsState: MutableState<Rect>,
    visibleState: MutableState<Boolean>,
    queueMostlyBelowState: State<Boolean>,
    surfaceSizeState: MutableState<IntSize>,
    attachmentSizeState: MutableState<IntSize>,
    lastQueuedIconsState: MutableState<List<StackIcon>>,
    pillSizeState: MutableState<IntSize>,
    lastFullStackState: MutableState<List<StackIcon>>,
    lastStackReversedState: MutableState<Boolean>,
    lastNotificationStackState: MutableState<Boolean>,
    lastBriefPillState: MutableState<Boolean>,
    lastBriefMoreState: MutableState<List<BriefCarouselItem>>,
    bubbleOnlyLiveState: State<Boolean>,
    compactSizeState: MutableState<IntSize>,
    lastSweepColorState: MutableState<Color>,
    visualExpandedSizeState: MutableState<IntSize>,
    bubblesResizingState: State<Boolean>,
    compactSettledState: MutableState<Boolean>,
    dragCommittedState: MutableState<Boolean>,
    compactLongPressedState: MutableState<Boolean>,
    swipeIntentState: MutableState<SwipeIntent?>,
    carouselDragState: MutableState<Boolean>,
    carouselStartState: MutableFloatState,
    carouselDirState: MutableFloatState,
    carouselReadyState: MutableState<Boolean>,
    carouselActiveState: MutableState<Boolean>,
    quietContentChangeState: MutableState<Boolean>,
    dismissCommittedState: MutableState<Boolean>,
    pinnedRevealState: MutableState<IslandItem?>,
    lastKeyState: MutableState<ContentKey>,
    outgoingState: MutableState<ContentKey?>,
    showDismissRevealState: State<Boolean>,
    revealDirectionState: State<Float>,
    targetState: MutableState<IntSize>,
    showPreviewState: State<Boolean>,
) {
    var windowWidth by windowWidthState
    var visualRootCoordinates by visualRootCoordinatesState
    val currentState by currentStateState
    val splitBlend by splitBlendState
    val balance by balanceState
    val bond by bondState
    val collapseStep by collapseStepState
    val shadowAccent by shadowAccentState
    val liveNotificationReversed by liveNotificationReversedState
    var visualBounds by visualBoundsState
    var visible by visibleState
    val queueMostlyBelow by queueMostlyBelowState
    var surfaceSize by surfaceSizeState
    var attachmentSize by attachmentSizeState
    var lastQueuedIcons by lastQueuedIconsState
    var pillSize by pillSizeState
    var lastFullStack by lastFullStackState
    var lastStackReversed by lastStackReversedState
    var lastNotificationStack by lastNotificationStackState
    var lastBriefPill by lastBriefPillState
    var lastBriefMore by lastBriefMoreState
    val bubbleOnlyLive by bubbleOnlyLiveState
    var compactSize by compactSizeState
    var lastSweepColor by lastSweepColorState
    var visualExpandedSize by visualExpandedSizeState
    val bubblesResizing by bubblesResizingState
    var compactSettled by compactSettledState
    var dragCommitted by dragCommittedState
    var compactLongPressed by compactLongPressedState
    var swipeIntent by swipeIntentState
    var carouselDrag by carouselDragState
    var carouselStart by carouselStartState
    var carouselDir by carouselDirState
    var carouselReady by carouselReadyState
    var carouselActive by carouselActiveState
    var quietContentChange by quietContentChangeState
    var dismissCommitted by dismissCommittedState
    var pinnedReveal by pinnedRevealState
    var lastKey by lastKeyState
    var outgoing by outgoingState
    val showDismissReveal by showDismissRevealState
    val revealDirection by revealDirectionState
    var target by targetState
    val showPreview by showPreviewState
    fun collapseMix(): Float = if (collapsingStage) collapseStep else 0f
    fun outlineFor(fade: Float): Color? = animatedOutlineColor?.value
        ?.takeIf { outlineAlphaState.value > 0f && fade > 0f }
        ?.let { it.copy(alpha = it.alpha * outlineAlphaState.value * fade) }
    // Always observe the geometry state, even in the first frame before growth is measured.
    fun growGate(start: Float, span: Float): Float = islandContentGrowGate(growProgress.floatValue, start, span)
    fun entranceAlpha(fade: Float): Float = if (openingStage) {
        islandOpeningContentAlpha(fade, growProgress.floatValue, transitionStyle)
    } else fade * islandExpandedContentGrowGate(growProgress.floatValue)
    fun leaveGate(end: Float): Float = islandOutgoingContentGate(growProgress.floatValue, end)
    fun pillGate(): Float = if (currentState.stage == IslandStage.Expanded) growGate(0.5f, 0.5f) else 1f
    fun rejectTap(
        target: IslandHapticTarget = IslandHapticTarget.PILL,
        override: pl.nes0x.nesland.haptics.IslandHapticOverride? = null,
    ) {
        // One rejection cue per rejected tap, not one per wiggle step.
        IslandHaptics.wiggle(context, target = target, override = override)
        scope.launch {
            val px = with(density) { 4.dp.toPx() }
            for ((i, x) in listOf(-px, px, -px * 0.5f, 0f).withIndex()) {
                wiggle.animateTo(x, motion.motionTween(durationMillis = if (i == 0) 60 else 80))
            }
        }
    }
    fun handleTap(itemKey: String?) {
        val stageBefore = currentState.stage
        val item = if (stageBefore == IslandStage.Compact) currentState.items[itemKey] else currentState.focused
        val overrides = item?.interactions?.haptics ?: IslandHapticOverrides.Empty
        val target = when (stageBefore) {
            IslandStage.Line -> IslandHapticTarget.LINE
            IslandStage.Expanded -> IslandHapticTarget.CARD
            else -> item?.interactions?.hapticTarget ?: IslandHapticTarget.PILL
        }
        val override = when (stageBefore) {
            IslandStage.Line -> overrides.line
            IslandStage.Expanded -> overrides.background
            IslandStage.Compact -> if (target == IslandHapticTarget.SWITCH) overrides.switch ?: overrides.pill else overrides.pill
            IslandStage.Hidden -> null
        }
        when (actions.onTap(itemKey)) {
            IslandTapOutcome.Rejected -> rejectTap(target, override)
            IslandTapOutcome.Handled -> IslandHaptics.tap(context, target = target, override = override)
            IslandTapOutcome.Expanded -> IslandHaptics.expand(context, override = override)
            IslandTapOutcome.Collapsed -> IslandHaptics.collapse(context, override = override)
        }
    }
    fun handleLongPress(itemKey: String?) {
        val target = if (currentState.stage == IslandStage.Compact) currentState.items[itemKey] else currentState.focused
        val longOverride = target?.interactions?.haptics?.longPress
        target?.stack?.firstNotNullOfOrNull { it.onLongPress }?.let { showPanel ->
            IslandHaptics.longPress(context, target = IslandHapticTarget.NOTIFICATION, override = longOverride)
            showPanel()
            return
        }
        val gestures = actions.compactGestures
        if (currentState.stage == IslandStage.Compact && gestures.hasLongPress) {
            compactLongPressed = true
            if (gestures.longPressOpensBrief) {
                IslandHaptics.openClick(context, target = IslandHapticTarget.PILL, override = longOverride)
            } else {
                IslandHaptics.commit(context, target = IslandHapticTarget.HOLD, override = longOverride)
            }
            gestures.longPress()
            return
        }
        IslandHaptics.longPress(context, override = longOverride)
        actions.onLongPress(itemKey)
    }
    fun edgeCorrection(layerStage: IslandStage): Float =
        edgeShift.floatValue - if (layerStage == IslandStage.Expanded) outsetPx else 0f
    fun bubblesProgress(): Float = slots.maxOf { it.catchUp.value }.coerceIn(0f, 1f)
    fun hideLift(): Float = if (spec.landscape) squash.value.coerceIn(0f, 1f) * (surfaceTopPx + compactHeightPx * 1.5f) else 0f
    fun shadowPresence(): Float = (1f - maxOf(dismissPull.value, squash.value, vanish.value)).coerceIn(0f, 1f)
    fun balanceSign(): Float = if (spec.balanceCompact && spec.growDirection == 0) 1f - 2f * mainSlot.side() else 1f
    fun slotProgress(slot: IslandBubbleSlot): Float =
        if (spec.growDirection == 0 && (hasCompactCells || stage == IslandStage.Hidden)) {
            slot.catchUp.value.coerceIn(0f, 1f)
        } else {
            0f
        }
    fun restingShiftPx(): Float {
        if (suppressShift) return 0f
        if (spec.balanceCompact && spec.growDirection == 0 && slotProgress(splitSlot) > 0.001f) {
            val balance = slots.sumOf { splitBubbleContributionPx((bubbleGapPx + it.widthLive()).toFloat(), slotProgress(it), it.side()).toDouble() }
            return balance.toFloat() * splitBlend
        }
        if (spec.growDirection != 0) return 0f
        val preview = if (hasCompactCells && stage != IslandStage.Hidden) compactReveal(collapse.value) else 0f
        return compactOffsetPx(
            slackAnim.value, maxOf(preview, compactPresence.value),
            (bubbleGapPx + mainSlot.widthLive()).toFloat(), slotProgress(mainSlot), mainSlot.side(), balance,
        )
    }
    fun shellMotionStyle() = shellTransitionStyle
    fun widthProgress(): Float = if (shellMotionStyle() == IslandAnimationStyle.Smooth)
        ((squash.value - 0.2f) / 0.8f).coerceIn(0f, 1f)
    else islandClosingAxis(squash.value, true, shellMotionStyle())
    fun centering(): Float {
        val collapsing = if (currentState.arrangement.visibleItems.isEmpty()) collapse.value else 0f
        return 1f - maxOf(dismissPull.value, widthProgress(), collapsing).coerceIn(0f, 1f)
    }
    fun sideShiftPx(width: Int): Int {
        if (currentState.stage == IslandStage.Hidden) return (shiftHold[0] * (1f - widthProgress())).roundToInt()
        shiftHold[0] = (lineShift.value * (1f - collapse.value.coerceIn(0f, 1f)) + restingShiftPx()) * centering()
        val shift = shiftHold[0].roundToInt()
        if (currentState.stage != IslandStage.Compact || spec.growDirection != 0 || cameraSlotPx == 0) return shift
        val nearSide = if (actions.isolatedPreview) previewNearSide.intValue else CompactCellWidths.nearSide
        return clampCompactCameraShiftPx(shift, width, cameraSlotPx, nearSide)
    }
    fun visibleWidth(): Int =
        if ((collapse.value > 0f || squash.value > 0f || dismissPull.value > 0f) && liveSurfaceWidth.intValue > 0) liveSurfaceWidth.intValue else surfaceSize.width
    fun surfaceShiftFor(width: Int) = compactSurfaceShift(width, cameraSlotPx, spec.growDirection, dismissPull.value)
    fun surfaceLeft(width: Int): Int = windowWidth / 2 - width / 2 + surfaceShiftFor(width) +
        sideShiftPx(width)
    fun bondedGapPx(): Int = (bubbleGapPx * (1f - bond) - compactHeightPx * 0.08f * bond).roundToInt()
    fun lerpSide(slot: IslandBubbleSlot, left: Int, right: Int): Int = (left + (right - left) * slot.side()).roundToInt()
    fun bubbleX(slot: IslandBubbleSlot, width: Int): Int =
        lerpSide(slot, surfaceLeft(width) - bondedGapPx() - slot.widthLive(), surfaceLeft(width) + width + bondedGapPx())
    fun cameraBubbleX(slot: IslandBubbleSlot): Int =
        lerpSide(slot, windowWidth / 2 - slot.widthLive() + bubbleSizePx / 2, windowWidth / 2 - bubbleSizePx / 2)
    fun liveBubbleX(slot: IslandBubbleSlot, width: Int): Int {
        if (stage == IslandStage.Compact) slot.anchorWidth = width
        val anchorW = if (slot.tucking && slot.anchorWidth > 0 && collapse.value <= 0f) slot.anchorWidth else width
        val endX = bubbleX(slot, anchorW)
        val startX = when {
            slot.tucking && slot.absorbing -> endX
            slot.tucking || stage == IslandStage.Hidden -> cameraBubbleX(slot)
            else -> lerpSide(slot, surfaceLeft(width), surfaceLeft(width) + width - slot.widthLive())
        }
        val x = (startX + (endX - startX) * slot.catchUp.value.coerceIn(0f, SPLIT_OVERSHOOT)).roundToInt()
        return when {
            slot.side() >= 1f -> maxOf(x, windowWidth / 2 - bubbleSizePx / 2)
            slot.side() <= 0f -> minOf(x, windowWidth / 2 + bubbleSizePx / 2 - slot.widthLive())
            else -> x
        }
    }
    fun pulledBubbleX(slot: IslandBubbleSlot, x: Int): Int = lerp(x, cameraBubbleX(slot), dismissPull.value.coerceIn(0f, 1f))
    fun bubbleOnlyX(slot: IslandBubbleSlot): Float {
        val partner = if (slot === mainSlot) splitSlot else mainSlot
        val centered = windowWidth / 2f - slot.widthLive() / 2f
        val aside = if (slot.right) windowWidth / 2f + bubbleGapPx / 2f else windowWidth / 2f - bubbleGapPx / 2f - slot.widthLive()
        return centered + (aside - centered) * partner.catchUp.value.coerceIn(0f, 1f)
    }
    /** Center an embedded preview using the same live geometry as its rendered children. */
    fun previewCenterTranslation(): Float {
        if (windowWidth <= 0) return 0f
        val width = liveSurfaceWidth.intValue.takeIf { it > 0 } ?: visibleWidth()
        if (width <= 0) return 0f
        val center = surfaceLeft(width) + width / 2f
        val mainWidth = width * if (bubbleOnlyLayout) shellAlpha() else 1f
        val frame = IslandPreviewHorizontalBounds(windowWidth.toFloat(), center - mainWidth / 2f, center + mainWidth / 2f)
        slots.forEach { slot ->
            if (slot.frame != null && slot.present) {
                val start = if (bubbleOnlyLayout) bubbleOnlyX(slot)
                    else pulledBubbleX(slot, liveBubbleX(slot, width)).toFloat()
                val presence = if (slot.tucking && slot.absorbing) {
                    ((slot.catchUp.value - 0.65f) / 0.35f).coerceIn(0f, 1f)
                } else slot.catchUp.value.coerceIn(0f, 1f)
                frame.include(start, slot.widthLive().toFloat(), presence)
            }
        }
        if (lastQueuedIcons.isNotEmpty()) {
            frame.include(queueX(width).toFloat(), queueWidthLive().toFloat(),
                (1f - 2f * queueBelow.value).coerceIn(0f, 1f) * (1f - collapse.value).coerceIn(0f, 1f))
        }
        if (attachmentSize.width > 0) {
            frame.include(center - attachmentSize.width / 2f, attachmentSize.width.toFloat(), attachmentSeam())
        }
        return frame.translation() + if (stage == IslandStage.Compact) actions.previewHorizontalOffset.coerceIn(-windowWidth * .30f, windowWidth * .30f) else 0f
    }

    fun dragDismiss(pulled: Float, range: Float, base: Float): Boolean {
        val progress = (pulled / range).coerceIn(0f, 1f)
        if (jelly.press.targetValue != 0f) scope.launch { jelly.press.animateTo(0f, motion.release()) }
        dismissPull.snapTo(collapseEased(base + progress))
        return progress > COLLAPSE_COMMIT
    }
    fun releaseDismiss(crossed: Boolean, velocity: Float, range: Float) {
        val pullVelocity = velocity / range
        val commit = crossed || pullVelocity > 2f
        scope.launch {
            if (commit) {
                IslandHaptics.collapse(context)
                dismissPull.settleCollapse(true, pullVelocity)
                actions.onDismissIsland()
            } else {
                dismissPull.settleCollapse(false, pullVelocity)
            }
        }
    }
    fun attachmentSeam(): Float = attachmentPresence.value.coerceIn(0f, 1f)
    fun attachmentDrop(): Float = if (attachmentSize.height > 0) (attachmentSize.height + attachmentGapPx) * attachmentSeam() else 0f
    fun queueWidthLive(): Int = queueWidthAnim.value.roundToInt()
    fun queueX(width: Int): Int =
        if (spec.growDirection > 0) surfaceLeft(width) + width + bubbleGapPx else surfaceLeft(width) - bubbleGapPx - queueWidthLive()
    fun hasDetachedSurface(): Boolean {
        val owner = activeOwner ?: return false
        return when (key.stage) {
            IslandStage.Expanded, IslandStage.Line -> key.itemKey == owner
            IslandStage.Compact, IslandStage.Hidden -> true
        }
    }
    fun detachedAmount(): Float = if (hasDetachedSurface()) {
        visualExpansionAmount(
            IntSize(liveSurfaceWidth.intValue, liveSurfaceHeight.intValue),
            IntSize(compactSize.width.coerceAtLeast(minSurfaceWidth), compactSize.height.coerceAtLeast(minSurfaceHeight)),
            visualExpandedSize,
        )
    } else {
        0f
    }
    fun shellAlpha(): Float = when {
        !visible || !ownsShell -> 0f
        bubbleOnlyLayout -> 1f - bubblesProgress()
        else -> 1f
    }
    fun mediaCamera(): MediaCameraGeometry {
        val cameraCenter = cameraGeometry?.let {
            Offset(it.centerX - islandDrawViewport(it).left, it.centerY)
        } ?: Offset(windowWidth / 2f, with(density) { (targetSpec.surfaceTop + targetSpec.compactHeight / 2).toPx() })
        val cameraRadius = cameraGeometry?.let { if (it.hasCamera) it.radius else 0f }
            ?: with(density) { targetSpec.cameraDiameter.toPx() / 2f }
        return MediaCameraGeometry(cameraCenter, cameraRadius)
    }

    fun mediaGeometry(): MediaVisualGeometry {
        val bounds = visualBounds
        val seam = attachmentSeam()
        val corner = surfaceCornerPx(bounds.height, compactHeightPx, expandedCornerPx, seam, seamCornerPx)
        return MediaVisualGeometry(bounds, corner, seamCorner(corner, seamCornerPx, seam))
    }

    fun mediaAlpha(): Float = if (hasDetachedSurface() && !visualBounds.isEmpty) shellAlpha() else 0f
    fun mediaPulse(): Float = if (layeredSurface) surfacePulse.value else 0f
}

@Composable
fun IslandRoot(
    state: IslandUiState,
    targetSpec: IslandLayoutSpec,
    actions: IslandActions,
    onTargetBoundsChanged: (IntRect) -> Unit,
    registerCollapseAnimator: (IslandCollapseAnimator?) -> Unit = {},
    showCameraRing: Boolean = false,
    cameraGeometry: CameraGeometry? = null,
    motion: IslandMotionProfile = IslandMotion,
) {
    val wallpaperAccent = rememberIslandWallpaperAccent(targetSpec.iconMaterialYou)
    fun iconFor(accent: Color?): Color = resolveIslandIconColor(targetSpec, wallpaperAccent, accent)
    val compactAccent = state.items[MediaPlugin.ITEM_KEY]?.accent
        ?: state.arrangement.visibleItems.firstNotNullOfOrNull { key -> state.items[key]?.accent }
    val activeAccent = iconFor(state.items[state.focusedKey]?.accent ?: compactAccent)
    // Share the final tint, not animation frames, with remote panels and previews.
    if (!actions.isolatedPreview) SideEffect { IslandColorBridge.publishProviderAccent(activeAccent.toArgb()) }
    if (!actions.isolatedPreview && IslandColorBridge.enabled) {
        LaunchedEffect(activeAccent) { IslandColorBridge.publish(activeAccent.toArgb()) }
    }
    IslandRootContent(
        state, targetSpec, actions, onTargetBoundsChanged, registerCollapseAnimator, showCameraRing, cameraGeometry,
        iconTarget = activeAccent,
        collapsedIconTarget = iconFor(compactAccent),
        motion = motion,
    )
}

@Composable
private fun IslandRootContent(
    state: IslandUiState,
    targetSpec: IslandLayoutSpec,
    actions: IslandActions,
    onTargetBoundsChanged: (IntRect) -> Unit,
    registerCollapseAnimator: (IslandCollapseAnimator?) -> Unit = {},
    showCameraRing: Boolean = false,
    cameraGeometry: CameraGeometry? = null,
    iconTarget: Color = Color.White,
    collapsedIconTarget: Color = iconTarget,
    motion: IslandMotionProfile = IslandMotion,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val stage = state.stage
    val key = ContentKey(stage, state.focusedKey)
    val currentStateState = rememberUpdatedState(state)
    val currentState by currentStateState
    val inspection = LocalInspectionMode.current
    val focusedLayered = state.items[state.focusedKey]?.expandedSurfaceStyle == ExpandedSurfaceStyle.Layered

    val bondCandidate = targetSpec.bondEdge && stage == IslandStage.Compact
    var bonded by remember { mutableStateOf(false) }
    LaunchedEffect(bondCandidate) {
        if (bondCandidate) {
            delay(BOND_DELAY_MS)
            bonded = true
        } else {
            bonded = false
        }
    }
    val bondState = animateFloatAsState(if (bonded) 1f else 0f, motion.motionSpring(Spring.DampingRatioNoBouncy, 220f), label = "islandBond")
    val bond by bondState
    val presence by animateFloatAsState(targetSpec.cameraPresence, motion.motionSpring(Spring.DampingRatioNoBouncy, 300f), label = "cameraPresence")
    val spec = if (presence == 1f && bond == 0f) {
        targetSpec
    } else {
        targetSpec.copy(
            cameraPresence = if (targetSpec.bondRemoveGap) presence * (1f - bond) else presence,
            cameraDiameter = targetSpec.cameraDiameter * (1f + (targetSpec.bondScale - 1f) * bond),
            verticalGap = targetSpec.verticalGap + (3.5.dp - targetSpec.verticalGap) * bond,
            cameraGap = when {
                targetSpec.bondKeepGap -> targetSpec.cameraGap
                targetSpec.bondRemoveGap -> targetSpec.cameraGap * (1f - bond)
                else -> targetSpec.cameraGap * (1f - 0.2f * bond)
            },
            contentGap = targetSpec.contentGap * (1f - 0.2f * bond),
        )
    }

    val lastItems = remember { HashMap<String, IslandItem>() }
    remember(state.items) { lastItems.putAll(state.items) }

    val compactHeightPx = with(density) { spec.compactHeight.toPx() }
    val surfaceTopPx = with(density) { spec.surfaceTop.roundToPx() }
    val expandedCornerPx = with(density) { spec.expandedCorner.toPx() }
    val seamCornerPx = with(density) { IslandAttachment.SEAM_CORNER.toPx() }
    val attachmentPresence = remember { Animatable(0f) }
    val surfaceShape = remember(compactHeightPx, expandedCornerPx, seamCornerPx) {
        object : Shape {
            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
                seamedSurfaceOutline(size, compactHeightPx, expandedCornerPx, seamCornerPx, attachmentPresence.value)
        }
    }

    val collapse = remember { IslandDrag() }
    val collapsingStage = stage == IslandStage.Expanded || stage == IslandStage.Line
    // Stepped, and only read where a colour depends on it, so a collapse does not recompose the island every frame
    val collapseStepState = rememberStepped { collapse.value }
    val collapseStep by collapseStepState
    fun collapseMix(): Float = if (collapsingStage) collapseStep else 0f
    val collapsedPastHalf by remember { derivedStateOf { collapse.value >= 0.5f } }
    val justCollapsed = !collapsingStage && collapsedPastHalf

    val iconAnim = remember { androidx.compose.animation.Animatable(iconTarget) }
    LaunchedEffect(iconTarget) {
        if (justCollapsed) iconAnim.snapTo(iconTarget) else iconAnim.animateTo(iconTarget)
    }
    // Only the content provider needs the animated tint, not the root's layout and source model.
    val iconColorState = remember(justCollapsed, iconTarget, collapsedIconTarget, collapsingStage, collapseStepState) {
        derivedStateOf {
            when {
                justCollapsed -> iconTarget
                iconAnim.value == collapsedIconTarget -> collapsedIconTarget
                else -> lerp(iconAnim.value, collapsedIconTarget, collapseMix())
            }
        }
    }

    val outlineHidden = spec.outlineHiddenWhenExpanded && stage == IslandStage.Expanded
    val outlineAlphaTarget = if (outlineHidden) 0f else 1f
    val outlineAlphaAnim = remember { Animatable(outlineAlphaTarget) }
    LaunchedEffect(outlineAlphaTarget) {
        if (justCollapsed) {
            outlineAlphaAnim.snapTo(outlineAlphaTarget)
        } else {
            outlineAlphaAnim.animateTo(outlineAlphaTarget, if (outlineHidden) motion.contentOut() else motion.contentIn())
        }
    }
    val outlineShownState = rememberStepped { outlineAlphaAnim.value }
    val outlineAlphaState = remember(justCollapsed, outlineAlphaTarget, stage, collapseStepState, outlineShownState) {
        derivedStateOf {
            val outlineShown = outlineShownState.value
            when {
                justCollapsed -> outlineAlphaTarget
                // Draw the outline back in over the second half of the shrink.
                stage == IslandStage.Expanded && outlineShown < 1f ->
                    outlineShown + (1f - outlineShown) * ((collapseMix() - 0.5f) / 0.5f).coerceIn(0f, 1f)
                else -> outlineShown
            }
        }
    }

    val pulseAccent = state.items[state.focusedKey]?.accent
    val pulsePaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val pulseBlur = remember(spec.pulseBlur, density) {
        with(density) { spec.pulseBlur.toPx() }.takeIf { it > 0f }?.let { BlurMaskFilter(it * 0.866f, BlurMaskFilter.Blur.NORMAL) }
    }
    val compactOutline = state.items[MediaPlugin.ITEM_KEY]?.accent
        ?: state.arrangement.visibleItems.firstNotNullOfOrNull { key -> state.items[key]?.let { it.outlineAccent ?: it.accent } }
    val shadowPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val shadowBlurCache = remember { ShadowBlurCache() }
    val shadowFactor = animateFloatAsState(
        when {
            !spec.shadow -> 0f
            spec.shadowWhen == SettingsRepository.ISLAND_SHADOW_WHEN_COMPACT -> if (stage == IslandStage.Expanded) 0f else 1f
            spec.shadowWhen == SettingsRepository.ISLAND_SHADOW_WHEN_EXPANDED -> if (stage == IslandStage.Expanded) 1f else 0f
            else -> 1f
        },
        animationSpec = motion.profileTween(750),
        label = "islandShadowFactor",
    )
    val glowInDark = spec.shadowInvertDark &&
        (LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
    val shadowIntensity = animateFloatAsState(if (glowInDark) 0.3f else 1f, animationSpec = motion.profileTween(750), label = "islandShadowIntensity")
    val shadowAccentState = animateColorAsState(
        when {
            spec.shadowDynamic -> pulseAccent ?: compactOutline ?: if (glowInDark) Color.White else Color.Black
            glowInDark -> Color.White
            else -> Color.Black
        },
        label = "islandShadowColor",
    )
    val dynamicOutline: Color? = if (spec.outlineDynamic) {
        val focused = state.items[state.focusedKey]
        (focused?.outlineAccent ?: focused?.accent) ?: compactOutline
    } else {
        null
    }
    val animatedOutlineColor: State<Color>? = spec.outlineColor?.let { base ->
        val target = dynamicOutline ?: base
        val collapsedTarget = (if (spec.outlineDynamic) compactOutline else null) ?: base
        val outlineAnim = remember { androidx.compose.animation.Animatable(target) }
        LaunchedEffect(target) {
            if (justCollapsed) outlineAnim.snapTo(target) else outlineAnim.animateTo(target)
        }
        remember(justCollapsed, target, collapsedTarget, collapsingStage, collapseStepState) {
            derivedStateOf {
                when {
                    justCollapsed -> target
                    outlineAnim.value == collapsedTarget -> collapsedTarget
                    else -> lerp(outlineAnim.value, collapsedTarget, collapseMix())
                }
            }
        }
    }
    val pulse = remember { Animatable(0f) }
    val surfacePulse = remember { Animatable(0f) }
    val quietContentChangeState = remember { mutableStateOf(false) }
    var quietContentChange by quietContentChangeState
    LaunchedEffect(state.focusedKey, state.items[state.focusedKey]?.contentId, spec.pulseShadow) {
        pulse.snapTo(0f)
        surfacePulse.snapTo(0f)
        if (quietContentChange) {
            quietContentChange = false
            return@LaunchedEffect
        }
        if (state.focusedKey == null || state.focusedKey == NotificationsPlugin.ITEM_KEY) return@LaunchedEffect
        if (spec.pulseShadow) {
            launch {
                pulse.animateTo(1f, motion.motionTween(250, easing = LinearEasing))
                pulse.animateTo(0f, motion.motionTween((spec.pulseDurationMs - 250).coerceAtLeast(100), easing = LinearEasing))
            }
        }
        val blurPulse = spec.transparency && spec.progressiveBlur &&
            (spec.exactProgressiveBlur || spec.progressiveBlurStrength > 0f)
        val particles = spec.neuralExpressive && (spec.neuralExpressiveAlways || state.focused?.expandedParticles == true)
        if (focusedLayered && (blurPulse || particles)) {
            surfacePulse.animateTo(1f, motion.motionTween(250, easing = LinearEasing))
            surfacePulse.animateTo(0f, motion.motionTween(SURFACE_PULSE_DURATION_MS - 250, easing = LinearEasing))
        }
    }
    val shakeMode = state.items.values.firstNotNullOfOrNull { it.shake }?.takeIf { stage != IslandStage.Expanded }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(shakeMode) {
        if (shakeMode == null || inspection) {
            shake.snapTo(0f)
            return@LaunchedEffect
        }
        val px = with(density) { 2.5.dp.toPx() }
        suspend fun buzz() = repeat(2) { burst ->
            if (burst > 0) delay(140)
            repeat(7) { shake.animateTo(if (it % 2 == 0) px else -px, motion.motionTween(28, easing = LinearEasing)) }
            shake.animateTo(0f, motion.motionTween(28, easing = LinearEasing))
        }
        if (shakeMode == IslandShake.Once) {
            buzz()
        } else {
            while (true) {
                buzz()
                delay(900)
            }
        }
    }
    val outlineEffect = state.items.values.firstNotNullOfOrNull { it.outlineEffect }
    val sweep = remember { Animatable(0f) }
    val sweepAlpha = remember { Animatable(0f) }
    val lastSweepColorState = remember { mutableStateOf(Color.Transparent) }
    var lastSweepColor by lastSweepColorState
    if (outlineEffect != null) lastSweepColor = outlineEffect.color
    val effectShadow = remember { Animatable(0f) }
    LaunchedEffect(outlineEffect) {
        if (inspection) {
            sweepAlpha.snapTo(0f)
            effectShadow.snapTo(0f)
            return@LaunchedEffect
        }
        when (outlineEffect?.style) {
            null -> {
                launch { effectShadow.animateTo(0f, motion.motionTween(400)) }
                sweepAlpha.animateTo(0f, motion.motionTween(700))
            }
            OutlineEffect.Style.Trace -> {
                sweep.snapTo(0f)
                sweepAlpha.snapTo(1f)
                if (outlineEffect.shadow) effectShadow.snapTo(1f)
                sweep.animateTo(1f, motion.motionTween(1600))
                sweepAlpha.animateTo(0.2f, motion.motionTween(180))
                sweepAlpha.animateTo(1f, motion.motionTween(260))
            }
            OutlineEffect.Style.Pulse -> {
                sweep.snapTo(1f)
                sweepAlpha.snapTo(0f)
                repeat(3) {
                    sweepAlpha.animateTo(1f, motion.motionTween(450))
                    sweepAlpha.animateTo(0.15f, motion.motionTween(450))
                }
                sweepAlpha.animateTo(1f, motion.motionTween(450))
            }
        }
        if (outlineEffect?.shadow == true) {
            if (outlineEffect.style == OutlineEffect.Style.Pulse) effectShadow.animateTo(1f, motion.motionTween(250, easing = LinearEasing))
            effectShadow.animateTo(0f, motion.motionTween((spec.pulseDurationMs - 250).coerceAtLeast(100), easing = LinearEasing))
        }
    }
    val minSurfaceWidth = with(density) { (if (spec.cameraPresence <= 0f) spec.cellSize + spec.cellSpacing * 2 else spec.cameraDiameter).roundToPx() }
    val minSurfaceHeight = with(density) { spec.compactHeight.roundToPx() }
    val fallbackCompact = with(density) {
        IntSize((spec.cameraSlotWidth + spec.compactHeight * 2).roundToPx(), spec.compactHeight.roundToPx())
    }

    val surfaceSizeState = remember { mutableStateOf(IntSize.Zero) }
    var surfaceSize by surfaceSizeState
    val growFrom = remember { IntArray(2) }
    val growTarget = remember { IntArray(2) }
    val growFlags = remember { BooleanArray(2) }
    val growProgress = remember { mutableFloatStateOf(NO_SURFACE_GROWTH) }
    val growKey = remember { arrayOfNulls<ContentKey>(1) }
    if (growKey[0] != key) {
        val prior = growKey[0]
        growFlags[1] = prior != null && prior.stage != IslandStage.Hidden && stage.rank > prior.stage.rank
        growKey[0] = key
        Snapshot.withoutReadObservation {
            growFrom[0] = surfaceSize.width
            growFrom[1] = surfaceSize.height
        }
        growFlags[0] = false
        growProgress.floatValue = NO_SURFACE_GROWTH
    }
    val backdropSlot = remember { IslandBackdropSlot() }
    val backdropSink = remember { IslandBackdropSlot() }
    val layeredSurface = stage == IslandStage.Expanded && focusedLayered
    // A manually opened layered card must also demonstrate the light effect.
    // Keep this pulse separate from the original pulse, particles and notification timing.
    val lightOpeningPulse = remember { Animatable(0f) }
    val lightPulseEnabled = layeredSurface && spec.transparency && spec.progressiveBlur && !spec.exactProgressiveBlur &&
        spec.progressiveBlurStrength > 0f
    LaunchedEffect(lightPulseEnabled, state.focusedKey) {
        lightOpeningPulse.snapTo(0f)
        if (lightPulseEnabled) {
            lightOpeningPulse.animateTo(1f, motion.motionTween(250, easing = LinearEasing))
            lightOpeningPulse.animateTo(0f, motion.motionTween(SURFACE_PULSE_DURATION_MS - 250, easing = LinearEasing))
        }
    }
    val visualRootCoordinatesState = remember { mutableStateOf<LayoutCoordinates?>(null) }
    var visualRootCoordinates by visualRootCoordinatesState
    val visualBoundsState = remember { mutableStateOf(Rect.Zero) }
    var visualBounds by visualBoundsState
    val visualExpandedSizeState = remember { mutableStateOf(IntSize.Zero) }
    var visualExpandedSize by visualExpandedSizeState
    val contentAlpha = remember { Animatable(1f) }
    val contentMotion = remember { Animatable(0f) }
    val wiggle = remember { Animatable(0f) }
    val context = LocalContext.current
    // Written while the expanded content is measured, so the surface reads it in the same frame (no stale height
    // from a previously expanded card).
    val expandedHeight = remember { IntArray(1) }
    val edgeShift = remember { mutableFloatStateOf(0f) }
    var previousStage by remember { mutableStateOf(IslandStage.Hidden) }
    // The first measure already starts animateContentSize, before the launch effect runs.
    val transitionStyle = remember(key) {
        islandTransitionPhase(previousStage, stage)?.let(motion::styleFor) ?: motion.style
    }
    val lastKeyState = remember { mutableStateOf(key) }
    var lastKey by lastKeyState
    val outgoingState = remember { mutableStateOf<ContentKey?>(null) }
    var outgoing by outgoingState
    val outgoingAlpha = remember { Animatable(0f) }
    val outgoingMotion = remember { Animatable(0f) }
    val morph = remember { IslandMorph() }
    val morphOrigin = remember { FloatArray(2) }
    val contentShiftPx = with(density) { ISLAND_CONTENT_SHIFT_DP.dp.toPx() }
    // Hidden: the width shrinks to a circle first, then the circle shrinks to nothing, so it never turns oval.
    var shellTransitionStyle by remember { mutableStateOf(motion.styleFor(if (stage == IslandStage.Hidden) IslandAnimationPhase.Disappear else IslandAnimationPhase.Appear)) }
    val squash = remember { Animatable(if (stage != IslandStage.Hidden && shellTransitionStyle != IslandAnimationStyle.Smooth) 1f else 0f) }
    val dismissPull = remember { IslandDrag() }
    val vanish = remember { Animatable(0f) }
    val holdSize = remember { IntArray(2) }
    val previewCompactSize = remember { IntArray(2) }
    val dismissOffset = remember { IslandDrag() }
    val dropOffset = remember { IslandDrag() }
    val carouselSnapshot = rememberGraphicsLayer()
    val carouselProgress = remember { Animatable(0f) }
    val carouselDragState = remember { mutableStateOf(false) }
    var carouselDrag by carouselDragState
    val pinnedRevealState = remember { mutableStateOf<IslandItem?>(null) }
    var pinnedReveal by pinnedRevealState
    val carouselActiveState = remember { mutableStateOf(false) }
    var carouselActive by carouselActiveState
    val carouselReadyState = remember { mutableStateOf(false) }
    var carouselReady by carouselReadyState
    val carouselDirState = remember { mutableFloatStateOf(0f) }
    var carouselDir by carouselDirState
    val carouselStartState = remember { mutableFloatStateOf(0f) }
    var carouselStart by carouselStartState
    val targetState = remember { mutableStateOf(IntSize.Zero) }
    var target by targetState
    val compactSizeState = remember { mutableStateOf(IntSize.Zero) }
    var compactSize by compactSizeState
    val windowWidthState = remember { mutableStateOf(0) }
    var windowWidth by windowWidthState
    val visibleState = remember { mutableStateOf(stage != IslandStage.Hidden) }
    var visible by visibleState
    val dragCommittedState = remember { mutableStateOf(false) }
    var dragCommitted by dragCommittedState
    // Set when a swipe threw the card away; the next transition must not replay it as outgoing content.
    val dismissCommittedState = remember { mutableStateOf(false) }
    var dismissCommitted by dismissCommittedState
    val showPreviewState = remember { derivedStateOf { collapse.value > 0f } }
    val showPreview by showPreviewState
    val swipeIntentState = remember { mutableStateOf<SwipeIntent?>(null) }
    var swipeIntent by swipeIntentState
    val showDismissRevealState = remember { derivedStateOf { dismissOffset.value != 0f && !carouselDrag && !carouselActive } }
    val showDismissReveal by showDismissRevealState
    val revealDirectionState = remember { derivedStateOf { if (dismissOffset.value >= 0f) 1f else -1f } }
    val revealDirection by revealDirectionState
    val dismissThresholdPx = with(density) { 48.dp.toPx() }
    val jelly = rememberCompactJellyState()
    val jellyRangePx = with(density) { 90.dp.toPx() }
    val compactLongPressedState = remember { mutableStateOf(false) }
    var compactLongPressed by compactLongPressedState
    val compactSettledState = remember { mutableStateOf(false) }
    var compactSettled by compactSettledState
    var sizeFromStage by remember { mutableStateOf(stage) }

    LaunchedEffect(stage) {
        compactSettled = false
        if (stage == IslandStage.Compact) {
            if (sizeFromStage == IslandStage.Hidden) compactSettled = true
            sizeFromStage = stage
            delay(motion.COLLAPSE_MS.toLong())
            compactSettled = true
        } else {
            sizeFromStage = stage
        }
    }

    LaunchedEffect(key) {
        if (inspection) return@LaunchedEffect
        if (stage != IslandStage.Hidden) {
            visible = true
        }
        if (stage != IslandStage.Compact) {
            if (stage != IslandStage.Hidden) launch { dismissPull.animateTo(0f, motion.release()) }
            launch { jelly.press.animateTo(0f, CompactJellyState.JellySpring) }
            launch { jelly.releaseStretch(0f, 0f) }
        }
        if (dismissCommitted) {
            dismissOffset.snapTo(0f)
        } else if (dismissOffset.value != 0f) {
            scope.launch { dismissOffset.animateTo(0f, motion.release()) }
        }
        if (dragCommitted && (stage == IslandStage.Expanded || stage == IslandStage.Line)) {
            dragCommitted = false
        }
        if (!dragCommitted && collapse.value != 0f) {
            launch { collapse.animateTo(0f, motion.collapseFloat()) }
        }
        morph.end()
        if (dragCommitted) {
            previousStage = stage
            lastKey = key
            outgoing = null
            launch { contentAlpha.animateTo(1f, motion.motionTween(durationMillis = 180)) }
            launch { contentMotion.animateTo(0f, motion.contentSpring()) }
            delay(motion.COLLAPSE_MS + motion.wall(400L))
            if (dragCommitted) {
                dragCommitted = false
                collapse.animateTo(0f, motion.settle())
            }
            return@LaunchedEffect
        }
        val growing = stage.rank >= previousStage.rank
        val motionStyle = transitionStyle
        previousStage = stage
        val leaving = lastKey
        val thrownAway = dismissCommitted
        dismissCommitted = false
        val handOver = leaving != key && leaving.stage != IslandStage.Hidden && !thrownAway
        if (!handOver) outgoing = null
        val morphing = motionStyle == IslandAnimationStyle.Smooth && handOver && leaving.itemKey != null && leaving.itemKey == key.itemKey &&
            setOf(leaving.stage, key.stage) == setOf(IslandStage.Line, IslandStage.Expanded)
        if (morphing) {
            outgoingAlpha.snapTo(contentAlpha.value)
            outgoingMotion.snapTo(0f)
            contentMotion.snapTo(0f)
            contentAlpha.snapTo(0f)
            outgoing = leaving
            morph.begin(leaving, key)
            morph.progress.snapTo(0f)
            lastKey = key
            launch { outgoingAlpha.animateTo(0f, motion.phaseTween(motionStyle, durationMillis = 140)) }
            launch { contentAlpha.animateTo(1f, motion.phaseTween(motionStyle, durationMillis = 220, delayMillis = 80)) }
            morph.progress.animateTo(1f, motion.phaseSpring(motionStyle, 0.9f, 300f))
            morph.end()
            if (outgoing == leaving) outgoing = null
            return@LaunchedEffect
        }
        // Snap before lastKey is published: until then the pending frame override below keeps drawing the handover.
        if (handOver) {
            outgoingAlpha.snapTo(contentAlpha.value)
            outgoingMotion.snapTo(contentMotion.value)
        }
        // Shrinking content mirrors the outgoing layer: it rises from below while fading in, once that layer is mostly gone.
        contentMotion.snapTo(if (growing) -1f else 1f)
        contentAlpha.snapTo(0f)
        if (handOver) {
            outgoing = leaving
            launch {
                launch { outgoingMotion.animateTo(if (growing) 1f else -1f, motion.phaseSpring(motionStyle, Spring.DampingRatioNoBouncy, 380f)) }
                val fadeDuration = when {
                    key.stage == IslandStage.Hidden -> 320
                    growing && stage.rank > leaving.stage.rank -> 160
                    else -> 90
                }
                outgoingAlpha.animateTo(0f, motion.phaseTween(motionStyle, durationMillis = fadeDuration))
                if (outgoing == leaving) outgoing = null
            }
        }
        lastKey = key
        animateIslandContentEntrance(contentAlpha, contentMotion, growing, handOver,
            synchronizedOpening = handOver && stage.rank > leaving.stage.rank, style = motionStyle)
    }
    // Net upward lift of the expanded surface: scale outset, capped so it never rises above the screen, minus the user offset.
    val outsetPx = with(density) {
        minOf(spec.expandedOutset.toPx(), spec.surfaceTop.toPx()) - spec.expandedOffsetY.toPx()
    }
    val cameraSlotPx = with(density) { spec.cameraSlotWidth.roundToPx() }
    val layerSizes = remember { HashMap<Any, IntSize>() }
    val contentOriginX = when {
        spec.growDirection > 0 -> 0f
        spec.growDirection < 0 -> 1f
        else -> 0.5f
    }

    // Non-gesture collapses replay the swipe path: scrub progress to 1, then hand over to compact.
    DisposableEffect(registerCollapseAnimator) {
        registerCollapseAnimator(scope.islandCollapseAnimator(collapse, dismissOffset) { dragCommitted = true })
        onDispose { registerCollapseAnimator(null) }
    }

    val bubbleSizePx = with(density) { spec.compactHeight.roundToPx() }
    val compactSlack = remember { mutableIntStateOf(0) }
    // Only the feedback content needs every volume or brightness step.
    val slideFeedback = if (actions.isolatedPreview) null else IslandSlideFeedback.state.collectAsState()
    val noVisibleItems = state.arrangement.visibleItems.isEmpty()
    val feedbackTakeover by remember(slideFeedback, noVisibleItems) {
        derivedStateOf {
            val feedback = slideFeedback?.value
            feedback is SlideFeedback.Level || feedback is SlideFeedback.Sound || (feedback != null && noVisibleItems)
        }
    }
    val suppressShift = feedbackTakeover && stage == IslandStage.Compact
    val slackTarget = if (suppressShift) 0 else compactSlack.intValue
    val compactBaseWidth = remember { mutableIntStateOf(0) }
    val compactNeed = remember { mutableIntStateOf(-1) }
    val compactNeedSplit = remember { mutableIntStateOf(-1) }
    val previewNearSide = remember { mutableIntStateOf(0) }
    val hasCompactCells = state.arrangement.before.isNotEmpty() || state.arrangement.after.isNotEmpty()
    val bubbleOnlyLayout = !hasCompactCells && spec.cameraPresence <= 0f
    // A standalone bubble has its own surface. Its exit cannot create a new empty shell.
    var lastShell by remember { mutableStateOf(false) }
    val ownsShell = islandOwnsShell(stage, bubbleOnlyLayout, feedbackTakeover, lastShell)
    SideEffect { lastShell = ownsShell }
    val bubbleRight = spec.growDirection > 0 || (spec.growDirection == 0 && spec.bubbleOnRight)
    val notificationItem = state.items[NotificationsPlugin.ITEM_KEY]
    val notificationSeparateBubble = notificationItem?.sideBubble != null && state.sideBubble != null
    val currentNotificationReversed = compactNotificationStackReversed(spec.growDirection, bubbleRight, notificationSeparateBubble)
    // Keep the physical direction from the compact view even when expanding changes bubble placement.
    var compactNotificationReversed by remember { mutableStateOf<Boolean?>(null) }
    if (notificationItem == null) compactNotificationReversed = null
    else if (stage == IslandStage.Compact) compactNotificationReversed = currentNotificationReversed
    val notificationReversed = compactNotificationReversed ?: currentNotificationReversed
    val liveNotificationReversedState = rememberUpdatedState(notificationReversed)
    val liveNotificationReversed by liveNotificationReversedState

    @Composable
    fun rememberBubbleSlot(
        id: String,
        bubble: SideBubble?,
        bubbleKey: String?,
        right: Boolean,
        need: Int,
        current: () -> SideBubble?,
    ): IslandBubbleSlot {
        val slot = remember { IslandBubbleSlot(id, right, bubbleSizePx) }
        if (bubble != null && bubbleKey != null) {
            slot.frame = BubbleFrame(bubbleKey, bubble)
        }
        val data = slot.data
        slot.right = right
        slot.shown = bubble != null && bubbleKey != null && stage == IslandStage.Compact
        LaunchedEffect(bubble == null) {
            if (bubble == null) {
                snapshotFlow { !slot.present }.first { it }
                slot.frame = null
            }
        }
        if (stage == IslandStage.Line || stage == IslandStage.Expanded) slot.tucking = true
        LaunchedEffect(slot.shown, stage, bubble == null) {
            if (inspection) {
                slot.catchUp.snapTo(if (slot.shown) 1f else 0f)
                return@LaunchedEffect
            }
            if (slot.shown) {
                if (slot.tucking && !bubbleOnlyLayout) {
                    slot.absorbing = false
                    delay(motion.BUBBLE_POP_DELAY_MS.toLong())
                    slot.catchUp.animateTo(1f, motion.splitBubble())
                } else {
                    withTimeoutOrNull(motion.COLLAPSE_MS * 2L) {
                        snapshotFlow { surfaceSize.width to compactSize.width }
                            .first { (live, target) -> target > 0 && abs(live - target) <= 6 }
                    }
                    slot.catchUp.animateTo(1f, motion.splitBubble())
                }
                slot.tucking = false
                slot.absorbing = false
            } else {
                slot.catchUp.animateTo(
                    0f,
                    when (stage) {
                        IslandStage.Hidden -> motion.squash()
                        IslandStage.Line, IslandStage.Expanded -> motion.phaseSpring(motion.styleFor(IslandAnimationPhase.Disappear), 0.84f, 380f)
                        else -> motion.hideBubble()
                    },
                )
                if (stage == IslandStage.Compact) {
                    slot.tucking = false
                    slot.absorbing = false
                }
            }
        }
        LaunchedEffect(stage, bubbleOnlyLayout, bubble == null) {
            val scrubsBubble = bubbleOnlyLayout || stage == IslandStage.Line
            if (inspection || bubble == null || !scrubsBubble || (stage != IslandStage.Line && stage != IslandStage.Expanded)) return@LaunchedEffect
            var driven = false
            snapshotFlow { collapse.value }.collect { c ->
                if (c > 0.001f && current() != null) {
                    driven = true
                    slot.catchUp.snapTo(compactReveal(c))
                } else if (driven) {
                    driven = false
                    slot.catchUp.snapTo(0f)
                }
            }
        }
        val bubbleMaxIcons = data?.maxIcons?.let { chosen ->
            val gap = with(density) { spec.contentGap.toPx() }
            val needLeft = need
            val defaultRoom = with(density) { spec.lineWidth.toPx() - cameraSlotPx } / 2f
            val limit = if (actions.isolatedPreview) Int.MAX_VALUE else if (right) CompactSideLimits.right.intValue else CompactSideLimits.left.intValue
            val sideRoom = if (limit == Int.MAX_VALUE) defaultRoom else minOf(defaultRoom, limit.toFloat())
            val room = if (needLeft >= 0) {
                sideRoom - needLeft - gap
            } else {
                defaultRoom * 2f - maxOf(fallbackCompact.width, compactBaseWidth.intValue) - gap
            }
            val icons = data?.icons.orEmpty()
            val overflow = data?.overflow ?: com.sameerasw.essentials.island.model.QueueOverflow.Number
            fun drawnPx(max: Int): Float = with(density) {
                (stackOverlapWidth(icons.size, spec.compactHeight, overlapSlots(icons, max), overflow) +
                    overlapExtraWidth(icons, spec.compactHeight, max, overflow)).toPx()
            }
            val lowest = if (icons.size > 1) 2 else 1
            val fit = remember(icons, overflow, room, spec.compactHeight, density) { (8 downTo lowest).firstOrNull { drawnPx(it) <= room } ?: 0 }
            val cap = if (chosen > 0) chosen else fit
            minOf(cap, fit)
        } ?: OVERLAP_MAX
        val sideBubbleWidth = data
            ?.takeIf { it.content == null && it.icons.isNotEmpty() }
            ?.let {
                val overflow = overlapOverflow(bubbleMaxIcons, it.overflow)
                stackOverlapWidth(it.icons.size, spec.compactHeight, overlapSlots(it.icons, bubbleMaxIcons), overflow) +
                    overlapExtraWidth(it.icons, spec.compactHeight, bubbleMaxIcons, overflow)
            }
            ?: spec.compactHeight
        val widthPx = with(density) { sideBubbleWidth.roundToPx() }
        slot.maxIcons = bubbleMaxIcons
        slot.widthPx = widthPx
        LaunchedEffect(widthPx) {
            if (inspection) slot.widthAnim.snapTo(widthPx.toFloat()) else slot.widthAnim.animateTo(widthPx.toFloat(), motion.showBubble())
        }
        LaunchedEffect(right) {
            val to = if (right) 1f else 0f
            if (inspection || spec.growDirection != 0) slot.sideAnim.snapTo(to) else slot.sideAnim.animateTo(to, motion.expressiveSlowSpatial())
        }
        return slot
    }

    val mainSlot = rememberBubbleSlot("sideBubble", state.sideBubble, state.sideBubbleKey, bubbleRight, compactNeed.intValue) { currentState.sideBubble }
    val splitSlot = rememberBubbleSlot("splitBubble", state.splitBubble, state.splitBubbleKey, !bubbleRight, compactNeedSplit.intValue) { currentState.splitBubble }
    val slots = listOf(mainSlot, splitSlot)
    val bubblesResizingState = remember {
        derivedStateOf { listOf(mainSlot, splitSlot).any { !it.tucking && (it.catchUp.isRunning || it.widthAnim.isRunning) } }
    }
    val bubblesResizing by bubblesResizingState
    fun bubblesProgress(): Float = slots.maxOf { it.catchUp.value }.coerceIn(0f, 1f)
    val liquidField = remember(motion) { LiquidField(motion) }
    liquidField.reach = with(density) { (spec.contentGap + 4.dp).toPx() } * 2.2f
    val bubbleOnlyLiveState = rememberUpdatedState(bubbleOnlyLayout)
    val bubbleOnlyLive by bubbleOnlyLiveState
    val shellLive by rememberUpdatedState(ownsShell)
    val liveCompactHeight by rememberUpdatedState(compactHeightPx)
    val liveExpandedCorner by rememberUpdatedState(expandedCornerPx)
    val surfaceBond = remember {
        LiquidBond(
            id = "surface",
            radius = { surfaceCornerPx(it.height, liveCompactHeight, liveExpandedCorner) },
            presence = {
                if (!visible || !shellLive || (bubbleOnlyLive && bubblesProgress() > 0.02f)) 0f else (1f - vanish.value).coerceIn(0f, 1f)
            },
        )
    }
    val surfaceLiquid = rememberLiquidBody(bond = surfaceBond, field = liquidField, motion = motion) {
        collapse.surfaceCollapseStyle ?: when {
            squash.isRunning || vanish.isRunning -> shellTransitionStyle
            contentMotion.isRunning || growProgress.floatValue.let { it >= 0f && it < 1f } -> transitionStyle
            else -> motion.style
        }
    }
    LaunchedEffect(stage == IslandStage.Hidden) {
        if (inspection) return@LaunchedEffect
        if (stage != IslandStage.Hidden) {
            vanish.snapTo(0f)
            launch { dismissPull.animateTo(0f, motion.sizeFloat()) }
            if (squash.value <= 0f || squash.value >= 1f) shellTransitionStyle = motion.styleFor(IslandAnimationPhase.Appear)
            squash.animateTo(0f, motion.phaseSpring(shellTransitionStyle, 0.84f, 380f))
            return@LaunchedEffect
        }
        if (squash.value <= 0f || squash.value >= 1f) shellTransitionStyle = motion.styleFor(IslandAnimationPhase.Disappear)
        if (dismissPull.value >= DISMISS_TUCKED && !spec.landscape) squash.snapTo(1f) else squash.animateTo(1f, motion.phaseSpring(shellTransitionStyle, Spring.DampingRatioNoBouncy, 380f))
        withTimeoutOrNull(motion.HIDE_BUBBLE_MS.toLong()) {
            snapshotFlow { bubblesProgress() }.first { it <= 0.02f }
        }
        if (visible) vanish.animateTo(1f, motion.phaseTween(shellTransitionStyle, VANISH_MS))
        visible = false
        dismissPull.snapTo(0f)
    }
    val bubbleGapPx = with(density) { (spec.contentGap + 4.dp).roundToPx() }
    val bubblesBesideCells = spec.growDirection == 0 && (hasCompactCells || stage == IslandStage.Hidden)
    @Composable
    fun rememberCompactBubble(slot: IslandBubbleSlot): CompactBubble = remember(slot, bubblesBesideCells, bubbleGapPx) {
        CompactBubble(
            progress = { if (bubblesBesideCells) slot.catchUp.value.coerceIn(0f, 1f) else 0f },
            side = slot::side,
            extent = { bubbleGapPx + slot.widthLive() },
        )
    }
    val mainCompact = rememberCompactBubble(mainSlot)
    val splitCompact = rememberCompactBubble(splitSlot)
    val splitBlendState = animateFloatAsState(
        if (feedbackTakeover && stage == IslandStage.Compact) 0f else 1f,
        motion.motionSpring(Spring.DampingRatioNoBouncy, 300f),
        label = "splitBlend",
    )
    val splitBlend by splitBlendState
    val slackAnim = remember { Animatable(slackTarget.toFloat()) }
    LaunchedEffect(slackTarget) {
        if (inspection) slackAnim.snapTo(slackTarget.toFloat()) else slackAnim.animateTo(slackTarget.toFloat(), motion.smoothSpatial())
    }
    val balanceState = animateFloatAsState(
        if (spec.balanceCompact) 1f else 0f,
        motion.motionSpring(Spring.DampingRatioNoBouncy, 300f),
        label = "compactBalance",
    )
    val balance by balanceState
    val compactVisible = hasCompactCells && stage == IslandStage.Compact
    val compactPresence = remember { Animatable(if (compactVisible) 1f else 0f) }
    LaunchedEffect(compactVisible) {
        // Hold the preview position while collapse resets after the handoff.
        if (compactVisible && collapse.value >= 0.7f) compactPresence.snapTo(1f)
        else compactPresence.animateTo(if (compactVisible) 1f else 0f, motion.motionSpring(Spring.DampingRatioNoBouncy, 300f))
    }
    val lineShift = remember { Animatable(0f) }
    val shiftHold = remember { FloatArray(1) }
    val liveSurfaceHeight = remember { mutableIntStateOf(0) }
    val liveSurfaceWidth = remember { mutableIntStateOf(0) }
    val focusedItem = state.focused
    val attachmentsAll = if (actions.isolatedPreview) emptyMap() else IslandAttachments.all.collectAsState().value
    val attachment = remember(attachmentsAll, focusedItem?.attachmentAnchor, focusedItem?.attachmentTitle) {
        focusedItem?.attachmentAnchor?.let { IslandAttachments.resolve(attachmentsAll, it, focusedItem.attachmentTitle) }
    }
    val attachmentShown = stage == IslandStage.Expanded && attachment != null
    val attachmentSizeState = remember { mutableStateOf(IntSize.Zero) }
    var attachmentSize by attachmentSizeState
    val attachmentGapPx = with(density) { IslandAttachment.SEAM_GAP.roundToPx() }
    LaunchedEffect(attachmentShown) {
        attachmentPresence.animateTo(if (attachmentShown) 1f else 0f, motion.expressiveDefaultSpatial())
    }
    val itemEntries = if (actions.isolatedPreview) emptyList() else IslandItemsState.entries.collectAsState().value
    val liveFocused = stage == IslandStage.Expanded && itemEntries.any { it.item.key == focusedItem?.key }
    val liveCarouselEntries = remember(itemEntries, actions) {
        itemEntries.filter { !it.hiddenFromIsland && it.item.compactVisible && it.item.compact.isNotEmpty() }.map { entry ->
            val item = entry.item
            BriefCarouselItem(
                item.key,
                                {
                    if (item.expanded != null) actions.onExpandItem(item.key)
                    else item.onOpen?.let { open ->
                        actions.onItemOpenRequested(item.key)
                        open()
                    }
                },
                item.accent,
            ) {
                item.compact.forEach { it.content() }
            }
        }
    }
    val liveItems = rememberSettledItems(liveCarouselEntries)
    val briefFocused = stage == IslandStage.Expanded && focusedItem?.key == BriefPlugin.ITEM_KEY
    val foreignStackOwner = if (focusedItem != null && focusedItem.key != NotificationsPlugin.ITEM_KEY &&
        focusedItem.stack.isEmpty() && !liveFocused && (!briefFocused || actions.isolatedPreview || BriefMore.notificationsVisible)
    ) {
        state.items.values.firstOrNull { it.key != focusedItem.key && it.stack.isNotEmpty() && !it.expandedQueueOnly }
    } else {
        null
    }
    val foreignStack = foreignStackOwner?.stack.orEmpty()
    val fallbackStack = remember(foreignStack) {
        foreignStack.map { StackIcon(it.key, current = false, onSelect = it.onSelect, onLongPress = it.onLongPress, animateVisibility = it.animateVisibility, groupSize = it.groupSize, onGroupTap = it.onGroupTap, content = it.content) }
    }
    val fullStack = focusedItem?.stack?.takeIf { it.isNotEmpty() } ?: fallbackStack
    val queuedIcons = when {
        stage == IslandStage.Expanded && focusedItem?.hideExpandedQueue == true -> emptyList()
        stage != IslandStage.Expanded && focusedItem?.expandedQueueOnly == true -> emptyList()
        foreignStack.isNotEmpty() -> fullStack
        else -> focusedItem?.queued ?: fullStack.filterNot { it.current }
    }
    val briefMore = when {
        briefFocused && !actions.isolatedPreview -> BriefMore.items
        liveFocused -> liveItems.filterNot { it.key == focusedItem?.key }
        else -> emptyList()
    }
    // A single group can contain several browsable messages even when no popup is waiting.
    val showStack = if (stage == IslandStage.Expanded && focusedItem?.key == NotificationsPlugin.ITEM_KEY) {
        fullStack.size > 1 || fullStack.singleOrNull()?.let { it.groupSize > 1 || !it.current } == true
    } else queuedIcons.isNotEmpty()
    val pillWanted = showStack || briefMore.isNotEmpty()
    val inlineLineQueue = spec.queueInline && stage == IslandStage.Line && queuedIcons.isNotEmpty()
    val queueShown = (stage == IslandStage.Expanded || (stage == IslandStage.Line && !spec.queueInline)) && pillWanted
    val notificationStack = focusedItem?.key == NotificationsPlugin.ITEM_KEY || foreignStackOwner?.key == NotificationsPlugin.ITEM_KEY
    val stackReversed = if (notificationStack) notificationReversed else bubbleRight
    val lastFullStackState = remember { mutableStateOf(emptyList<StackIcon>()) }
    var lastFullStack by lastFullStackState
    val lastStackReversedState = remember { mutableStateOf(stackReversed) }
    var lastStackReversed by lastStackReversedState
    val lastNotificationStackState = remember { mutableStateOf(notificationStack) }
    var lastNotificationStack by lastNotificationStackState
    val lastBriefMoreState = remember { mutableStateOf(emptyList<BriefCarouselItem>()) }
    var lastBriefMore by lastBriefMoreState
    val lastBriefPillState = remember { mutableStateOf(false) }
    var lastBriefPill by lastBriefPillState
    if (queueShown) {
        lastBriefPill = briefFocused || liveFocused
        lastFullStack = fullStack
        lastBriefMore = briefMore
        lastStackReversed = stackReversed
        lastNotificationStack = notificationStack
    }
    val pillSizeState = remember { mutableStateOf(IntSize.Zero) }
    var pillSize by pillSizeState
    val lastQueuedIconsState = remember { mutableStateOf(emptyList<StackIcon>()) }
    var lastQueuedIcons by lastQueuedIconsState
    if (queueShown) lastQueuedIcons = queuedIcons
    val queueWidth = spec.compactHeight
    val queueWidthPx = with(density) { queueWidth.roundToPx() }
    val queueWidthAnim = remember { Animatable(queueWidthPx.toFloat()) }
    LaunchedEffect(queueWidthPx) {
        if (inspection) queueWidthAnim.snapTo(queueWidthPx.toFloat()) else queueWidthAnim.animateTo(queueWidthPx.toFloat(), motion.smoothSpatial())
    }
    val inlineQueueIcons = queuedIcons
    val inlineSelection by rememberUpdatedState(queuedIcons.firstOrNull()?.onSelect.takeIf { inlineLineQueue })
    val inlineQueue = LineLeading(
        width = stackOverlapWidth(inlineQueueIcons.size, spec.cellSize),
    ) {
        val tapToAdvance = Modifier.pointerInput(Unit) {
            detectTapGestures {
                IslandHaptics.tap(context, target = IslandHapticTarget.LINE, override = currentState.focused?.interactions?.haptics?.line)
                if (currentState.stage != IslandStage.Line) return@detectTapGestures
                if (currentState.focused?.queue != null) actions.onAdvance() else inlineSelection?.invoke()
            }
        }
        IslandStackOverlap(inlineQueueIcons, spec.cellSize, modifier = tapToAdvance)
    }
    val lineInsetActive = queueShown && stage == IslandStage.Line
    val lineInset = if (lineInsetActive) queueWidth + spec.contentGap else 0.dp
    val lineInsets = if (spec.growDirection > 0) 0.dp to lineInset else lineInset to 0.dp
    val condensedLineActive = spec.growDirection == 0 && stage == IslandStage.Line && focusedItem?.line?.condensed == true
    LaunchedEffect(lineInsetActive, spec.growDirection, condensedLineActive, queueWidthPx) {
        val shift = if (lineInsetActive && spec.growDirection == 0 && !condensedLineActive) {
            (queueWidthPx + bubbleGapPx) / 2f
        } else {
            0f
        }
        if (inspection) lineShift.snapTo(shift) else lineShift.animateTo(shift, motion.smoothSpatial())
    }
    val queueBelow = remember { Animatable(0f) }
    val queueMostlyBelowState = remember { derivedStateOf { queueBelow.value > 0.5f } }
    val queueMostlyBelow by queueMostlyBelowState
    
    val pillReveal = remember { Animatable(0f) }
    if (!actions.isolatedPreview) {
        LaunchedEffect(IslandExpandedQueue.hidden) {
            IslandExpandedQueue.lift.animateTo(if (IslandExpandedQueue.hidden) 1f else 0f, motion.float())
        }
    }
    LaunchedEffect(queueShown) {
        when {
            queueShown -> pillReveal.animateTo(1f, motion.collapseFloat())
            collapse.value > 0.5f -> pillReveal.snapTo(0f)
            else -> pillReveal.animateTo(0f, motion.collapseFloat())
        }
    }
    LaunchedEffect(stage) {
        if (inspection) {
            queueBelow.snapTo(if (stage == IslandStage.Expanded) 1f else 0f)
            return@LaunchedEffect
        }
        when (stage) {
            IslandStage.Expanded ->
                if (pillReveal.value > 0.5f) queueBelow.animateTo(1f, motion.float()) else queueBelow.snapTo(1f)
            IslandStage.Line -> if (pillReveal.value > 0.5f) queueBelow.animateTo(0f, motion.float()) else queueBelow.snapTo(0f)
            else -> Unit
        }
    }

    val targetNearSide = if (splitSlot.shown && hasCompactCells && spec.balanceCompact) {
        if (actions.isolatedPreview) previewNearSide.intValue else CompactCellWidths.nearSide
    } else 0
    LaunchedEffect(
        target, windowWidth, stage, queueShown, pillSize, lineInsetActive, mainSlot.shown, hasCompactCells,
        bubbleOnlyLayout, condensedLineActive, queueWidthPx, mainSlot.widthPx, slackTarget, bubbleRight, spec.balanceCompact, attachmentShown, attachmentSize,
        splitSlot.shown, splitSlot.widthPx, feedbackTakeover, targetNearSide,
    ) {
        if (target == IntSize.Zero || windowWidth == 0) return@LaunchedEffect
        val g = if (stage == IslandStage.Expanded) outsetPx.roundToInt() else 0
        val shift = when {
            spec.growDirection != 0 || condensedLineActive || suppressShift -> 0
            lineInsetActive -> (queueWidthPx + bubbleGapPx) / 2
            splitSlot.shown && hasCompactCells && spec.balanceCompact -> if (feedbackTakeover) 0 else {
                val balance = slots.filter { it.shown }.sumOf { (bubbleGapPx + it.widthPx) * if (it.right) -1 else 1 } / 2
                clampCompactCameraShiftPx(balance, target.width, cameraSlotPx, targetNearSide)
            }
            (mainSlot.shown || (!spec.balanceCompact && stage == IslandStage.Compact)) && hasCompactCells -> {
                val difference = if (spec.balanceCompact) bubbleGapPx + mainSlot.widthPx else slackTarget
                if (bubbleRight && spec.balanceCompact) -difference / 2 else difference / 2
            }
            else -> 0
        }
        val left = windowWidth / 2 - target.width / 2 + compactSurfaceShift(target.width, cameraSlotPx, spec.growDirection, dismissPull.value) + shift
        val top = (surfaceTopPx - g).coerceAtLeast(0)
        var bounds = IntRect(left, top, left + target.width, maxOf(top, surfaceTopPx - g) + target.height)
        if (queueShown && stage == IslandStage.Line) {
            val bx = if (spec.growDirection > 0) left + target.width + bubbleGapPx else left - bubbleGapPx - queueWidthPx
            bounds = IntRect(minOf(bounds.left, bx), bounds.top, maxOf(bounds.right, bx + queueWidthPx), maxOf(bounds.bottom, surfaceTopPx + bubbleSizePx))
        }
        val shownSlots = slots.filter { it.shown }
        if (bubbleOnlyLayout && shownSlots.isNotEmpty()) {
            val xs = shownSlots.map {
                val bx = when {
                    shownSlots.size < 2 -> windowWidth / 2 - it.widthPx / 2
                    it.right -> windowWidth / 2 + bubbleGapPx / 2
                    else -> windowWidth / 2 - bubbleGapPx / 2 - it.widthPx
                }
                bx to bx + it.widthPx
            }
            bounds = IntRect(xs.minOf { it.first }, surfaceTopPx, xs.maxOf { it.second }, surfaceTopPx + bubbleSizePx)
        } else {
            shownSlots.forEach {
                val bx = if (it.right) left + target.width + bubbleGapPx else left - bubbleGapPx - it.widthPx
                bounds = IntRect(minOf(bounds.left, bx), bounds.top, maxOf(bounds.right, bx + it.widthPx), maxOf(bounds.bottom, surfaceTopPx + bubbleSizePx))
            }
        }
        if (queueShown && stage == IslandStage.Expanded && pillSize != IntSize.Zero) {
            val pillLeft = left + (target.width - pillSize.width) / 2
            bounds = IntRect(
                minOf(bounds.left, pillLeft),
                bounds.top,
                maxOf(bounds.right, pillLeft + pillSize.width),
                bounds.bottom + with(density) { 2.dp.roundToPx() } + pillSize.height,
            )
        }
        if (attachmentShown && attachmentSize != IntSize.Zero) {
            val ax = left + (target.width - attachmentSize.width) / 2
            bounds = IntRect(
                minOf(bounds.left, ax),
                bounds.top,
                maxOf(bounds.right, ax + attachmentSize.width),
                bounds.bottom + attachmentGapPx + attachmentSize.height,
            )
        }
        onTargetBoundsChanged(bounds)
    }

    LaunchedEffect(stage) {
        if (!actions.isolatedPreview && stage == IslandStage.Expanded) IslandShade.close()
    }
    val gulp = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (actions.isolatedPreview) return@LaunchedEffect
        snapshotFlow { !IslandShade.isOpen && IslandShade.pull >= GULP_AT }.collect { swallowed ->
            if (swallowed) launch { gulp.animateTo(0f, motion.motionSpring(0.32f, 420f), initialVelocity = GULP_VELOCITY) }
        }
    }

    val queuePresence = animateFloatAsState(if (queueShown) 1f else 0f, motion.expressiveFastEffects(), label = "queuePresence")
    val queueBond = remember {
        LiquidBond("queue", presence = {
            queuePresence.value * (1f - queueBelow.value * 2f).coerceIn(0f, 1f) * (1f - collapse.value).coerceIn(0f, 1f)
        })
    }

    var surfaceOwner by remember { mutableStateOf<String?>(null) }
    val activeOwner = if (layeredSurface) state.focusedKey else surfaceOwner
    SideEffect { if (layeredSurface) surfaceOwner = state.focusedKey }
    val reportedAccents = remember { mutableStateMapOf<String, Color>() }
    // Cache only current elements and the layers still needed during a handover.
    // Previously every dismissed item and its content callbacks remained reachable indefinitely.
    LaunchedEffect(state.items.keys, key, lastKey, outgoing, activeOwner) {
        val retainedLayers = setOfNotNull(key, lastKey, outgoing)
        val retainedItems = state.items.keys + retainedLayers.mapNotNull { it.itemKey } + listOfNotNull(activeOwner)
        lastItems.keys.retainAll(retainedItems.toSet())
        layerSizes.keys.retainAll(retainedLayers)
        reportedAccents.keys.filterNot { it in retainedItems }.forEach { reportedAccents.remove(it) }
    }
    LaunchedEffect(surfaceOwner, key, state.items.keys) {
        val owner = surfaceOwner ?: return@LaunchedEffect
        val replaced = (stage == IslandStage.Expanded || stage == IslandStage.Line) && key.itemKey != owner
        if (!replaced && (stage == IslandStage.Expanded || stage == IslandStage.Line) && owner in state.items) return@LaunchedEffect
        if (!replaced) {
            snapshotFlow { !visible || liveSurfaceHeight.intValue <= compactSize.height.coerceAtLeast(minSurfaceHeight) + 1 }
                .first { it }
        }
        if (surfaceOwner == owner) surfaceOwner = null
    }

    val renderer = IslandRootRenderer(
        motion = motion,
        stage = stage,
        actions = actions,
        activeOwner = activeOwner,
        liquidField = liquidField,
        density = density,
        queueShown = queueShown,
        spec = spec,
        focusedItem = focusedItem,
        attachment = attachment,
        attachmentShown = attachmentShown,
        attachmentPresence = attachmentPresence,
        collapse = collapse,
        squash = squash,
        dismissPull = dismissPull,
        cameraSlotPx = cameraSlotPx,
        shiftHold = shiftHold,
        lineShift = lineShift,
        hasCompactCells = hasCompactCells,
        splitSlot = splitSlot,
        slots = slots,
        bubbleGapPx = bubbleGapPx,
        slackAnim = slackAnim,
        compactPresence = compactPresence,
        suppressShift = suppressShift,
        mainSlot = mainSlot,
        surfaceTopPx = surfaceTopPx,
        attachmentGapPx = attachmentGapPx,
        bubbleOnlyLayout = bubbleOnlyLayout,
        ownsShell = ownsShell,
        bubbleSizePx = bubbleSizePx,
        compactHeightPx = compactHeightPx,
        state = state,
        minSurfaceHeight = minSurfaceHeight,
        fallbackCompact = fallbackCompact,
        sweepAlpha = sweepAlpha,
        collapsingStage = collapsingStage,
        shake = shake,
        jelly = jelly,
        jellyRangePx = jellyRangePx,
        gulp = gulp,
        surfaceLiquid = surfaceLiquid,
        vanish = vanish,
        shadowFactor = shadowFactor,
        shadowIntensity = shadowIntensity,
        expandedCornerPx = expandedCornerPx,
        shadowPaint = shadowPaint,
        shadowBlurCache = shadowBlurCache,
        effectShadow = effectShadow,
        layeredSurface = layeredSurface,
        pulse = pulse,
        pulseAccent = pulseAccent,
        pulsePaint = pulsePaint,
        pulseBlur = pulseBlur,
        sweep = sweep,
        seamCornerPx = seamCornerPx,
        surfaceShape = surfaceShape,
        key = key,
        minSurfaceWidth = minSurfaceWidth,
        previewCompactSize = previewCompactSize,
        holdSize = holdSize,
        expandedHeight = expandedHeight,
        outsetPx = outsetPx,
        growTarget = growTarget,
        growFrom = growFrom,
        growFlags = growFlags,
        openingStage = growFlags[1],
        transitionStyle = transitionStyle,
        shellTransitionStyle = shellTransitionStyle,
        scope = scope,
        context = context,
        wiggle = wiggle,
        view = view,
        dismissOffset = dismissOffset,
        dropOffset = dropOffset,
        carouselProgress = carouselProgress,
        showCameraRing = showCameraRing,
        lastItems = lastItems,
        reportedAccents = reportedAccents,
        cameraGeometry = cameraGeometry,
        targetSpec = targetSpec,
        surfacePulse = surfacePulse,
        lightOpeningPulse = lightOpeningPulse,
        queueBelow = queueBelow,
        queueBond = queueBond,
        edgeShift = edgeShift,
        liveSurfaceHeight = liveSurfaceHeight,
        pillReveal = pillReveal,
        liveSurfaceWidth = liveSurfaceWidth,
        queueWidthAnim = queueWidthAnim,
        growProgress = growProgress,
        animatedOutlineColor = animatedOutlineColor,
        outlineAlphaState = outlineAlphaState,
        fullStack = fullStack,
        stackReversed = stackReversed,
        foreignStack = foreignStack,
        foreignStackOwner = foreignStackOwner,
        notificationStack = notificationStack,
        dismissThresholdPx = dismissThresholdPx,
        backdropSlot = backdropSlot,
        contentAlpha = contentAlpha,
        inlineQueue = inlineQueue,
        layerSizes = layerSizes,
        contentMotion = contentMotion,
        contentShiftPx = contentShiftPx,
        contentOriginX = contentOriginX,
        carouselSnapshot = carouselSnapshot,
        outgoingMotion = outgoingMotion,
        outgoingAlpha = outgoingAlpha,
        morphOrigin = morphOrigin,
        morph = morph,
        inlineLineQueue = inlineLineQueue,
        backdropSink = backdropSink,
        lineInsets = lineInsets,
        mainCompact = mainCompact,
        splitCompact = splitCompact,
        compactSlack = compactSlack,
        compactBaseWidth = compactBaseWidth,
        compactNeed = compactNeed,
        compactNeedSplit = compactNeedSplit,
        previewNearSide = previewNearSide,
        iconColorState = iconColorState,
        windowWidthState = windowWidthState,
        visualRootCoordinatesState = visualRootCoordinatesState,
        currentStateState = currentStateState,
        splitBlendState = splitBlendState,
        balanceState = balanceState,
        bondState = bondState,
        collapseStepState = collapseStepState,
        shadowAccentState = shadowAccentState,
        liveNotificationReversedState = liveNotificationReversedState,
        visualBoundsState = visualBoundsState,
        visibleState = visibleState,
        queueMostlyBelowState = queueMostlyBelowState,
        surfaceSizeState = surfaceSizeState,
        attachmentSizeState = attachmentSizeState,
        lastQueuedIconsState = lastQueuedIconsState,
        pillSizeState = pillSizeState,
        lastFullStackState = lastFullStackState,
        lastStackReversedState = lastStackReversedState,
        lastNotificationStackState = lastNotificationStackState,
        lastBriefPillState = lastBriefPillState,
        lastBriefMoreState = lastBriefMoreState,
        bubbleOnlyLiveState = bubbleOnlyLiveState,
        compactSizeState = compactSizeState,
        lastSweepColorState = lastSweepColorState,
        visualExpandedSizeState = visualExpandedSizeState,
        bubblesResizingState = bubblesResizingState,
        compactSettledState = compactSettledState,
        dragCommittedState = dragCommittedState,
        compactLongPressedState = compactLongPressedState,
        swipeIntentState = swipeIntentState,
        carouselDragState = carouselDragState,
        carouselStartState = carouselStartState,
        carouselDirState = carouselDirState,
        carouselReadyState = carouselReadyState,
        carouselActiveState = carouselActiveState,
        quietContentChangeState = quietContentChangeState,
        dismissCommittedState = dismissCommittedState,
        pinnedRevealState = pinnedRevealState,
        lastKeyState = lastKeyState,
        outgoingState = outgoingState,
        showDismissRevealState = showDismissRevealState,
        revealDirectionState = revealDirectionState,
        targetState = targetState,
        showPreviewState = showPreviewState,
    )
    IslandRootBody(renderer)
}

@Composable
private fun IslandMediaLayer(renderer: IslandRootRenderer, owner: String, glowSource: MovingGlowSource?) {
    with(renderer) {
        val ownerItem = state.items[owner] ?: lastItems[owner]
        val glow by animateColorAsState(
            spec.glowColor ?: reportedAccents[owner] ?: ownerItem?.accent ?: islandAccent(),
            label = "islandSurfaceGlow",
        )
        // Keep draw caches independent. A pulse changes neither the camera mask nor the shell.
        val geometryState = remember(renderer) { derivedStateOf { mediaGeometry() } }
        val cameraState = remember(renderer) { derivedStateOf { mediaCamera() } }
        val geometry = remember(geometryState) { { geometryState.value } }
        val camera = remember(cameraState) { { cameraState.value } }
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = mediaAlpha()
                compositingStrategy = CompositingStrategy.ModulateAlpha
            },
        ) {
            if (spec.backdropBlur) {
                IslandBackdropBlur(
                    frame = {
                        val shape = geometry()
                        IslandVisualFrame(shape.bounds, shape.cornerRadius, mediaAlpha(), shape.bottomCornerRadius)
                    },
                    radiusPx = with(density) { spec.backdropBlurRadius.toPx() },
                    modifier = Modifier.matchParentSize(),
                )
            }
            MediaSurface(
                glow, spec.expandedCorner,
                {
                    val original = mediaPulse()
                    if (layeredSurface && spec.progressiveBlur && !spec.exactProgressiveBlur) {
                        maxOf(original, lightOpeningPulse.value)
                    } else original
                },
                geometry, camera, Modifier.matchParentSize(),
                transparent = spec.transparency,
                transparencyIntensity = spec.transparencyIntensity,
                progressiveBlur = spec.progressiveBlur,
                glowIntensity = spec.glowIntensity,
                glowSize = spec.glowSize,
                glowRim = spec.glowRim,
                exactProgressiveBlur = spec.exactProgressiveBlur,
                glowSource = glowSource,
                featherStrength = spec.progressiveBlurStrength,
                featherReachDp = spec.progressiveBlurReachDp,
            )
            if (spec.neuralExpressive && (spec.neuralExpressiveAlways || ownerItem?.expandedParticles == true)) {
                val particles = remember(spec.reducedVisualCost) {
                    if (spec.reducedVisualCost) ParticleFieldStyle(minDistance = 9.dp) else ParticleFieldStyle()
                }
                GeminiParticlePill(
                    modifier = Modifier.matchParentSize(),
                    color = glow,
                    cornerRadius = spec.expandedCorner,
                    activation = { mediaPulse() },
                    geometry = geometry,
                    protectedCamera = camera,
                    style = particles,
                    maxFps = if (spec.reducedVisualCost) 30 else 0,
                )
            }
        }
    }
}

@Composable
private fun IslandRootBody(renderer: IslandRootRenderer) {
    with(renderer) {
    LaunchedEffect(actions) { actions.rejections.collect { rejectTap() } }
    val iconColor by iconColorState
    CompositionLocalProvider(
        LocalLiquidField provides liquidField,
        LocalDismissPull provides remember { { dismissPull.value } },
        LocalIslandCellSize provides spec.cellSize,
        LocalBubbleIconFraction provides (0.72f + ((6.dp - spec.contentGap) * 2) / spec.compactHeight).coerceIn(0.5f, 0.82f),
        LocalIslandIconColor provides iconColor,
        LocalIslandContentColors provides targetSpec.iconDynamic,
        LocalIslandTextColor provides if (targetSpec.themedText) pastelOf(iconColor) else null,
    ) {
    Box(
        Modifier
            .fillMaxSize()
            .then(if (actions.isolatedPreview) Modifier.graphicsLayer { translationX = previewCenterTranslation() } else Modifier)
            .onSizeChanged { windowWidth = it.width }
            .onGloballyPositioned { visualRootCoordinates = it }
            .pointerInput(stage) {
                if (stage != IslandStage.Expanded) return@pointerInput
                detectTapGestures { actions.onCollapse() }
            },
    ) {
        val mediaAttachment = attachment?.anchor == IslandAnchor.MEDIA
        val glowSource = if (attachmentShown && focusedItem?.attachmentActive == true) {
            val visibleGlow by remember(renderer) {
                derivedStateOf {
                    (attachmentPresence.value > 0f && collapse.value < 0.5f) ||
                        (mediaAttachment && mediaAlpha() > 0f)
                }
            }
            rememberMovingGlowSource(attachment, focusedItem.attachmentPositionMs, visibleGlow, spec)
        } else null
        activeOwner?.let { IslandMediaLayer(renderer, it, glowSource.takeIf { mediaAttachment }) }
        LiquidBridges(liquidField)
        val pillGapPx = with(density) { 8.dp.roundToPx() }
        AnimatedVisibility(
            visible = queueShown,
            enter = if (stage == IslandStage.Expanded) EnterTransition.None else fadeIn(motion.contentIn()),
            exit = if (stage == IslandStage.Expanded || queueMostlyBelow) {
                fadeOut(motion.motionTween(1, delayMillis = 460))
            } else {
                fadeOut(motion.contentOut())
            },
        ) {
            // AnimatedVisibility retains the last frame for its exit. Release provider callbacks with it.
            DisposableEffect(Unit) {
                onDispose {
                    lastFullStack = emptyList()
                    lastBriefMore = emptyList()
                    lastQueuedIcons = emptyList()
                }
            }
            Box(Modifier.fillMaxSize()) {
                val t = { queueBelow.value.coerceIn(0f, 1f) }
                fun Modifier.queueSlot(fromScale: Float, toScale: Float, slides: Boolean = false, alphaOf: (Float) -> Float) =
                    layout { measurable, constraints ->
                        val p = measurable.measure(Constraints())
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            val w = visibleWidth()
                            val sideX = queueX(w) + queueWidthLive() / 2f
                            val sideY = surfaceTopPx + bubbleSizePx / 2f
                            val belowX = surfaceLeft(w) + w / 2f
                            val belowY = surfaceTopPx - edgeShift.floatValue + liveSurfaceHeight.intValue + attachmentDrop() + pillGapPx + p.height / 2f
                            val k = t()
                            val cx = sideX + (belowX - sideX) * k
                            val cy = sideY + (belowY - sideY) * k
                            val reveal = if (slides) {
                                minOf(pillReveal.value, pillGate(), 1f - collapse.value).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                            val hiddenY = surfaceTopPx - edgeShift.floatValue + liveSurfaceHeight.intValue / 2f
                            val lift = if (slides && !actions.isolatedPreview) IslandExpandedQueue.lift.value else 0f
                            val y = (if (slides) hiddenY + (cy - hiddenY) * reveal else cy) - lift * (p.height / 2f + pillGapPx)
                            val fit = if (slides && p.width > 0 && p.height > 0) {
                                minOf(1f, w * 0.9f / p.width, liveSurfaceHeight.intValue * 0.9f / p.height)
                            } else {
                                1f
                            }
                            p.placeWithLayer((cx - p.width / 2f).roundToInt(), (y - p.height / 2f).roundToInt()) {
                                val s = (fromScale + (toScale - fromScale) * k) * (fit + (1f - fit) * reveal) * (1f - 0.5f * lift)
                                scaleX = s
                                scaleY = s
                                alpha = (if (slides) alphaOf(k) else alphaOf(k) * (1f - collapse.value).coerceIn(0f, 1f)) * (1f - lift)
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                            }
                        }
                    }
                val queueModifier = Modifier
                    .queueSlot(1f, 0.6f) { k -> (1f - k * 2f).coerceIn(0f, 1f) }
                    .pillShadow(spec, { shadowAccent }, { shadowFactor.value * shadowPresence() }, { shadowIntensity.value })
                    .pointerInput(queueShown) {
                        detectTapGestures {
                            if (currentState.stage != IslandStage.Line || !queueShown) return@detectTapGestures
                            IslandHaptics.tap(context, target = IslandHapticTarget.LINE, override = currentState.focused?.interactions?.haptics?.line)
                            if (currentState.focused?.queue != null) {
                                actions.onAdvance()
                            } else {
                                lastQueuedIcons.firstOrNull()?.onSelect?.invoke()
                            }
                        }
                    }
                if (lastQueuedIcons.isNotEmpty()) IslandQueueCount(
                    count = lastQueuedIcons.size,
                    animateCount = lastQueuedIcons.all { it.animateVisibility },
                    size = spec.compactHeight,
                    outlineColor = outlineFor(1f),
                    outlineThickness = spec.outlineThickness,
                    modifier = queueModifier,
                    bond = queueBond,
                )
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(baseDensity.density * spec.carouselScale, baseDensity.fontScale)) {
                    val slot = Modifier
                        .queueSlot(0.5f, 1f, slides = true) { k -> ((k - 0.3f) / 0.7f).coerceIn(0f, 1f) }
                        .onSizeChanged { pillSize = it }
                    val stackPill: @Composable (Modifier) -> Unit = { modifier ->
                        IslandStackPill(
                            icons = if (queueShown) fullStack else lastFullStack,
                            iconSize = 30.dp,
                            interactive = stage == IslandStage.Expanded && (actions.isolatedPreview || !IslandExpandedQueue.hidden),
                            outlineColor = outlineFor(1f),
                            outlineThickness = spec.outlineThickness,
                            accent = focusedItem?.queueAccent,
                            reversed = if (queueShown) stackReversed else lastStackReversed,
                            onClearAll = if (foreignStack.isNotEmpty()) foreignStackOwner?.onClearAll else focusedItem?.onClearAll,
                            onSnoozeAll = if (foreignStack.isNotEmpty()) null else focusedItem?.onSnoozeAll,
                            onInteraction = actions::onInteraction,
                            preserveNotificationOrder = if (queueShown) notificationStack else lastNotificationStack,
                            onExpandAll = if (
                                !actions.isolatedPreview && stage == IslandStage.Expanded &&
                                (foreignStackOwner?.key ?: focusedItem?.key) == NotificationsPlugin.ITEM_KEY
                            ) {
                                {
                                    actions.onCollapse()
                                    IslandShade.dispatch(IslandShade.gestures.panel, surfaceTopPx - edgeShift.floatValue + liveSurfaceHeight.intValue + pillGapPx)
                                }
                            } else {
                                null
                            },
                            modifier = modifier,
                        )
                    }
                    val shadow = Modifier.pillShadow(spec, { shadowAccent }, { shadowFactor.value * shadowPresence() }, { shadowIntensity.value })
                    if (!lastBriefPill) {
                        stackPill(slot.then(shadow))
                    } else {
                        Box(slot) {
                            BriefMoreRow(
                                items = lastBriefMore,
                                maxWidth = with(LocalDensity.current) { (spec.expandedWidth.value * baseDensity.density).toDp() },
                                shadow = shadow,
                                outlineColor = outlineFor(1f),
                                outlineThickness = spec.outlineThickness,
                                onInteraction = actions::onInteraction,
                                stack = if (lastFullStack.isEmpty()) null else ({ stackPill(Modifier) }),
                            )
                        }
                    }
                }
            }
        }
        IslandAttachmentSlot(
            attachment = attachment,
            shown = attachmentShown,
            presence = { attachmentPresence.value },
            widthPx = with(density) { (spec.expandedWidth + spec.expandedOutset * 2).roundToPx() },
            centerX = { val w = visibleWidth(); surfaceLeft(w) + w / 2f },
            top = { surfaceTopPx - edgeShift.floatValue + liveSurfaceHeight.intValue + attachmentGapPx },
            collapse = { collapse.value },
            outlineColor = { outlineFor(1f) },
            outlineThickness = spec.outlineThickness,
            onSizeChanged = { attachmentSize = it },
            glow = { spec.glowColor ?: focusedItem?.let { reportedAccents[it.key] ?: it.accent } ?: islandAccent() },
            spec = spec,
            glowSource = glowSource,
            positionMs = focusedItem?.attachmentPositionMs,
            onTextInput = actions::onTextInputChanged,
        )
        val bondedSlots = slots.filter { it.data != null && it.mostlyShown }
        if (bond > 0.001f && bondedSlots.isNotEmpty()) {
            Box(
                Modifier
                    .layout { measurable, constraints ->
                        val w = visibleWidth()
                        val surfaceStart = surfaceLeft(w)
                        var left = if (bubbleOnlyLayout) Int.MAX_VALUE else surfaceStart
                        var right = if (bubbleOnlyLayout) Int.MIN_VALUE else surfaceStart + w
                        bondedSlots.forEach {
                            val bubbleStart = when {
                                bubbleOnlyLayout -> bubbleOnlyX(it).roundToInt()
                                else -> pulledBubbleX(it, if (it.tucking) liveBubbleX(it, w) else bubbleX(it, w))
                            }
                            left = minOf(left, bubbleStart)
                            right = maxOf(right, bubbleStart + it.widthLive())
                        }
                        val body = measurable.measure(Constraints.fixed((right - left).coerceAtLeast(0), compactHeightPx.roundToInt()))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            body.place(left, surfaceTopPx - (surfaceTopPx * bond + hideLift()).roundToInt())
                        }
                    }
                    .graphicsLayer { alpha = bond }
                    .drawBehind {
                        val r = size.height / 2f
                        drawRoundRect(Color.Black, cornerRadius = CornerRadius(r))
                        drawRect(Color.Black, size = Size(size.width, r))
                        val f = compactHeightPx * 0.4f
                        val leftFillet = Path().apply {
                            moveTo(-f, 0f)
                            lineTo(0f, 0f)
                            lineTo(0f, f)
                            arcTo(Rect(Offset(-f, f), f), 0f, -90f, false)
                            close()
                        }
                        val rightFillet = Path().apply {
                            moveTo(size.width + f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, f)
                            arcTo(Rect(Offset(size.width + f, f), f), 180f, 90f, false)
                            close()
                        }
                        drawPath(leftFillet, Color.Black)
                        drawPath(rightFillet, Color.Black)
                    },
            )
        }
        @Composable
        fun BubbleLayer(slot: IslandBubbleSlot) {
            val frame = slot.frame
            if (frame != null && slot.present) {
                val bubbleData = frame.bubble
                val interactive = slot.shown && !slot.tucking
                val dragX = remember { IslandDrag() }
                val shadowIn = remember { Animatable(0f) }
                val settled by remember(slot) { derivedStateOf { slot.catchUp.value > 0.99f } }
                LaunchedEffect(settled) {
                    shadowIn.animateTo(if (settled) 1f else 0f, motion.motionTween(durationMillis = if (settled) 1200 else 150))
                }
                val liveBubble by rememberUpdatedState(bubbleData)
                // Do not guess the owner of a merged activity bubble or an animating stale slot.
                fun visibleBubbleKey(): String? = frame.owner.takeIf {
                    currentState.sideBubbleKey == it || currentState.splitBubbleKey == it
                }
                val hold = remember { Animatable(0f) }
                LaunchedEffect(bubbleData) { if (dragX.value != 0f) dragX.snapTo(0f) }
                val bubbleBond = remember {
                    LiquidBond(slot.id, presence = {
                        when {
                            bubbleOnlyLive || slot.tucking || !slot.shown || currentState.stage == IslandStage.Hidden -> slot.catchUp.value.coerceIn(0f, 1f)
                            slot.catchUp.isRunning -> 1f
                            else -> 0f
                        }
                    })
                }
                val bubbleLiquid = rememberLiquidBody(LiquidSpec.Droplet, bubbleBond, liquidField, motion = motion) {
                    motion.styleFor(if (slot.shown) IslandAnimationPhase.Appear else IslandAnimationPhase.Disappear)
                }
                val towardCamera = if (slot.right) -1f else 1f
                val maxDrag = with(density) { 56.dp.toPx() }
                val threshold = with(density) { 28.dp.toPx() }
                Box(Modifier.fillMaxSize()) {
                    if (slot.tucking && slot.absorbing && !bubbleOnlyLayout) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    val m = islandFusionProgress((1f - slot.catchUp.value).coerceIn(0f, 1f), motion.styleFor(IslandAnimationPhase.Disappear))
                                    val w = visibleWidth()
                                    val h = liveSurfaceHeight.intValue.toFloat()
                                    if (w <= 0 || h <= 0f) return@drawBehind
                                    val fromL = if (bubbleOnlyLayout) {
                                        bubbleOnlyX(slot)
                                    } else {
                                        bubbleX(slot, slot.anchorWidth.takeIf { it > 0 && collapse.value <= 0f } ?: w).toFloat()
                                    }
                                    val fromT = surfaceTopPx - surfaceTopPx * bond
                                    val toL = surfaceLeft(w).toFloat()
                                    val toT = surfaceTopPx - edgeShift.floatValue - surfaceTopPx * bond
                                    val l = fromL + (toL - fromL) * m
                                    val t = fromT + (toT - fromT) * m
                                    val r = fromL + slot.widthLive() + (toL + w - fromL - slot.widthLive()) * m
                                    val b = fromT + bubbleSizePx + (toT + h - fromT - bubbleSizePx) * m
                                    val corner = bubbleSizePx / 2f + (surfaceCornerPx(h, compactHeightPx, expandedCornerPx) - bubbleSizePx / 2f) * m
                                    drawRoundRect(Color.Black, Offset(l, t), Size(r - l, b - t), CornerRadius(corner))
                                },
                        )
                    }
                    CompositionLocalProvider(
                        LocalBubbleIconFraction provides (0.72f + ((6.dp - spec.contentGap) * 2) / spec.compactHeight).coerceIn(0.5f, 0.82f),
                    ) {
                    IslandSideBubble(
                        frame = frame,
                        interactive = interactive,
                        size = spec.compactHeight,
                        outlineColor = outlineFor(1f),
                        outlineThickness = spec.outlineThickness,
                        maxIcons = slot.maxIcons,
                        overflow = bubbleData.overflow,
                        spread = { slot.catchUp.value.coerceAtMost(1f) * (1f - dismissPull.value.coerceIn(0f, 1f)) },
                        gatherToEnd = spec.growDirection <= 0,
                        side = if (spec.growDirection == 0) slot::side else null,
                        sideTarget = slot.right,
                        travel = { (visibleWidth() + bondedGapPx() * 2 + slot.widthLive()).toFloat() },
                        modifier = Modifier
                            .offset {
                                if (bubbleOnlyLayout) {
                                    IntOffset((bubbleOnlyX(slot) + dragX.value).roundToInt(), surfaceTopPx - (surfaceTopPx * bond + hideLift()).roundToInt())
                                } else {
                                    IntOffset(pulledBubbleX(slot, liveBubbleX(slot, visibleWidth())) + dragX.value.roundToInt(), surfaceTopPx - (surfaceTopPx * bond + hideLift()).roundToInt())
                                }
                            }
                            .liquid(bubbleLiquid) { dismissPull.value <= 0f }
                            .graphicsLayer {
                                val absorbing = slot.tucking && slot.absorbing
                                val motionStyle = motion.styleFor(if (slot.shown) IslandAnimationPhase.Appear else IslandAnimationPhase.Disappear)
                                val fades = bubbleOnlyLayout || stage == IslandStage.Hidden || slot.tucking || !slot.shown
                                val appear = when {
                                    absorbing -> ((slot.catchUp.value - 0.65f) / 0.35f).coerceIn(0f, 1f)
                                    fades -> slot.catchUp.value.coerceIn(0f, 1f)
                                    else -> 1f
                                }
                                alpha = (1f - (abs(dragX.value) / maxDrag).coerceIn(0f, 0.8f)) *
                                    (if (absorbing) appear else islandBubbleAppearanceAlpha(appear, motionStyle))
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                                val appearScale = islandBubbleAppearanceScale(appear, slot.catchUp.value,
                                    fades = fades && !absorbing && dismissPull.value <= 0f,
                                    settling = !absorbing && slot.catchUp.isRunning && dismissPull.value <= 0f, style = motionStyle)
                                scaleX = appearScale
                                scaleY = appearScale
                                val bubbleW = slot.widthLive().coerceAtLeast(1).toFloat()
                                val gatherX = (bubbleSizePx / 2f / bubbleW).coerceIn(0f, 1f)
                                val leftOrigin = if (spec.growDirection <= 0) 1f - gatherX else gatherX
                                transformOrigin = TransformOrigin(leftOrigin + (gatherX - leftOrigin) * slot.side(), 0.5f)
                                if (dismissPull.value >= DISMISS_TUCKED) alpha = 0f
                            }
                            .islandRevealMask(style = { motion.styleFor(if (slot.shown) IslandAnimationPhase.Appear else IslandAnimationPhase.Disappear) }) { 1f - slot.catchUp.value.coerceIn(0f, 1f) }
                            .pillShadow(spec, { shadowAccent }, { shadowFactor.value * shadowPresence() }, { shadowIntensity.value * shadowIn.value })
                            .notificationIconPull(!actions.isolatedPreview && interactive && bubbleData.priority == SideBubblePriority.NOTIFICATION)
                            // Watched before the icons see it, so the hold works anywhere on the bubble
                            .pointerInput(interactive, frame.owner) {
                                if (!interactive) return@pointerInput
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    if (actions.isolatedPreview || liveBubble.icons.any { it.onLongPress != null } || liveBubble.priority != SideBubblePriority.NOTIFICATION || IslandShade.host == null) {
                                        return@awaitEachGesture
                                    }
                                    var opened = false
                                    val holding = scope.launch {
                                        awaitNotificationHold(
                                            onRumble = { IslandHaptics.holdRumbleStart(context, it, target = IslandHapticTarget.HOLD) },
                                            animate = { hold.animateTo(1f, tween(HOLD_MS, easing = FastOutSlowInEasing)) },
                                        )
                                        opened = true
                                        IslandHaptics.holdRumbleStop(context)
                                        IslandHaptics.longPress(context, target = IslandHapticTarget.NOTIFICATION)
                                        visibleBubbleKey()?.let(actions::onItemHeld)
                                        IslandShade.dispatch(IslandShade.gestures.hold, (surfaceTopPx + bubbleSizePx).toFloat())
                                        hold.animateTo(0f, motion.expressiveDefaultSpatial())
                                    }
                                    try {
                                        while (true) {
                                            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                                            if (opened) change.consume()
                                            if (!change.pressed) break
                                            if (!opened && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                                        }
                                    } finally {
                                        if (!opened) {
                                            holding.cancel()
                                            IslandHaptics.holdRumbleStop(context)
                                            scope.launch { hold.animateTo(0f, motion.expressiveFastSpatial()) }
                                        }
                                    }
                                }
                            }
                            .pointerInput(interactive, frame.owner, bubbleData.icons.any { it.onLongPress != null }) {
                                if (!interactive) return@pointerInput
                                detectTapGestures(onLongPress = liveBubble.icons.firstNotNullOfOrNull { it.onLongPress }?.let {
                                    { _ ->
                                        IslandHaptics.longPress(context, target = IslandHapticTarget.NOTIFICATION)
                                        visibleBubbleKey()?.let(actions::onItemHeld)
                                        liveBubble.icons.firstNotNullOfOrNull { it.onLongPress }?.invoke()
                                    }
                                }) {
                                    IslandHaptics.tap(context, target = IslandHapticTarget.NOTIFICATION)
                                    visibleBubbleKey()?.let(actions::onItemTapped)
                                    slot.absorbing = true
                                    liveBubble.onOpen()
                                    scope.launch {
                                        delay(motion.COLLAPSE_MS.toLong())
                                        if (!slot.tucking) slot.absorbing = false
                                    }
                                }
                            }
                            .pointerInput(spec.swipeDismiss, towardCamera, stage, interactive, frame.owner) {
                                if (!interactive) return@pointerInput
                                val collapseRange = 120.dp.toPx()
                                val tracker = VelocityTracker()
                                val itemDirection = if (spec.swipeDismiss) -towardCamera else towardCamera
                                var dismissBase = 0f
                                var islandSwipe: Boolean? = null
                                var travelled = 0f
                                var crossed = false
                                var onLive = false
                                var onWide = false
                                var cycling: Boolean? = null
                                detectHorizontalDragGestures(
                                    onDragStart = { start ->
                                        val icons = liveBubble.icons
                                        val fromCamera = if (slot.right) start.x else size.width - start.x
                                        val frontFactor = icons.firstOrNull()?.widthFactor ?: 1f
                                        val liveWidth = frontFactor + 0.55f * (liveBubble.liveCount - 1)
                                        onWide = liveBubble.liveCount > 1 && frontFactor > 1f && fromCamera <= frontFactor * size.height
                                        onLive = liveBubble.onCycle != null && fromCamera <= liveWidth * size.height
                                        cycling = null
                                        tracker.resetTracking()
                                        dismissBase = collapseUneased(dismissPull.value)
                                        islandSwipe = null
                                        travelled = 0f
                                        crossed = false
                                    },
                                    onHorizontalDrag = { change, amount ->
                                        if (onLive) {
                                            cycling = true
                                            change.consume()
                                            travelled -= amount * towardCamera
                                            val now = abs(travelled) > threshold
                                            if (now != crossed) {
                                                crossed = now
                                                if (now) IslandHaptics.thresholdReached(context) else IslandHaptics.thresholdLeft(context)
                                            }
                                            val give = (travelled * 0.3f).coerceIn(-10.dp.toPx(), 10.dp.toPx())
                                            dragX.snapTo(-towardCamera * give)
                                            return@detectHorizontalDragGestures
                                        }
                                        val toIsland = islandSwipe ?: (!onWide && spec.swipeDismiss && stage == IslandStage.Compact && amount * towardCamera > 0f)
                                        islandSwipe = toIsland
                                        if (toIsland) {
                                            change.consume()
                                            travelled += amount * towardCamera
                                            tracker.addPosition(change.uptimeMillis, Offset(travelled, 0f))
                                            val now = dragDismiss(travelled.coerceAtLeast(0f), collapseRange, dismissBase)
                                            if (now != crossed) {
                                                crossed = now
                                                if (now) IslandHaptics.thresholdReached(context) else IslandHaptics.thresholdLeft(context)
                                            }
                                            return@detectHorizontalDragGestures
                                        }
                                        if (liveBubble.onDismiss == null) return@detectHorizontalDragGestures
                                        change.consume()
                                        val next = dragX.value + amount
                                        val lo = if (itemDirection > 0f) -with(density) { 8.dp.toPx() } else -maxDrag
                                        val hi = if (itemDirection > 0f) maxDrag else with(density) { 8.dp.toPx() }
                                        dragX.snapTo(next.coerceIn(lo, hi))
                                    },
                                    onDragEnd = {
                                        if (cycling == true) {
                                            if (abs(travelled) > threshold) liveBubble.onCycle?.invoke(if (travelled > 0f) -1 else 1)
                                            scope.launch { dragX.animateTo(0f, motion.float()) }
                                            return@detectHorizontalDragGestures
                                        }
                                        if (islandSwipe == true) {
                                            releaseDismiss(crossed, tracker.calculateVelocity().x, collapseRange)
                                            return@detectHorizontalDragGestures
                                        }
                                        scope.launch {
                                            if (dragX.value * itemDirection > threshold) {
                                                IslandHaptics.tap(context)
                                                dragX.animateTo(itemDirection * maxDrag, motion.motionTween(100))
                                                if (slot.shown && slot.data === bubbleData) bubbleData.onDismiss?.invoke()
                                            } else {
                                                dragX.animateTo(0f, motion.float())
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        if (islandSwipe == true) releaseDismiss(false, 0f, collapseRange)
                                        scope.launch { dragX.animateTo(0f, motion.float()) }
                                    },
                                )
                            },
                    )
                    }
                    if (hold.value > 0f) {
                        Box(
                            Modifier.offset {
                                IntOffset(pulledBubbleX(slot, liveBubbleX(slot, visibleWidth())), surfaceTopPx - (surfaceTopPx * bond + hideLift()).roundToInt())
                            },
                        ) {
                            ShadeHoldPill({ hold.value }, { slot.widthLive() }, spec.compactHeight)
                        }
                    }
                }
            }
        }
        BubbleLayer(mainSlot)
        BubbleLayer(splitSlot)
        val collapseEndTarget = when {
            state.arrangement.visibleItems.isEmpty() -> IntSize(minSurfaceHeight, minSurfaceHeight)
            compactSize != IntSize.Zero -> compactSize
            else -> fallbackCompact
        }
        val collapseEnd by animateIntSizeAsState(collapseEndTarget, motion.compactSize, label = "collapseEnd")
        val openingInProgress by remember(openingStage, growProgress) {
            derivedStateOf { openingStage && growProgress.floatValue < 0.98f }
        }
        // Keep the outline's animated reads inside its modifier, rather than recalculating the entire surface.
        // Matches how the surface itself is centred, so content stays put while the width animates
        fun centeredX(space: Int, child: Int): Int = ((windowWidth - child) / 2f).roundToInt() - ((windowWidth - space) / 2f).roundToInt()
        fun compactFloorWidth(): Int =
            if (collapse.value > 0f && previewCompactSize[0] > 0) previewCompactSize[0] else collapseEnd.width
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = spec.surfaceTop)
                .layout { measurable, constraints ->
                    val p = measurable.measure(constraints)
                    layout(p.width, p.height) {
                        val dx = surfaceShiftFor(p.width) + sideShiftPx(p.width)
                        p.place(dx, 0)
                    }
                }
                .offset { IntOffset(shake.value.roundToInt(), (-edgeShift.floatValue - surfaceTopPx * bond - hideLift()).roundToInt()) }
                .compactJelly(jelly, jellyRangePx)
                .islandSwallow { gulp.value }
                .liquid(surfaceLiquid, TransformOrigin(0.5f, 0f)) {
                    dismissPull.value <= 0f && (squash.value <= 0f || currentState.stage == IslandStage.Hidden)
                }
                .graphicsLayer {
                    val vanishStyle = shellTransitionStyle
                    val remaining = 1f - vanish.value.coerceIn(0f, 1f)
                    if (vanishStyle == IslandAnimationStyle.Smooth) {
                        scaleX = 1f - vanish.value
                        scaleY = 1f - vanish.value
                    } else {
                        alpha = remaining
                        scaleX = 1f
                        scaleY = 1f
                    }
                }
                .drawBehind {
                    val surfaceShown = shellAlpha()
                    val f = compactHeightPx * 0.4f * bond * surfaceShown
                    if (f <= 0f) return@drawBehind
                    val left = Path().apply {
                        moveTo(-f, 0f)
                        lineTo(0f, 0f)
                        lineTo(0f, f)
                        arcTo(Rect(Offset(-f, f), f), 0f, -90f, false)
                        close()
                    }
                    val right = Path().apply {
                        moveTo(size.width + f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width, f)
                        arcTo(Rect(Offset(size.width + f, f), f), 180f, 90f, false)
                        close()
                    }
                    drawPath(left, Color.Black)
                    drawPath(right, Color.Black)
                }
                .drawBehind {
                    if (!visible) return@drawBehind
                    val bloom = shadowFactor.value * shadowPresence()
                    val shown = shellAlpha() * bloom * shadowIntensity.value
                    if (shown <= 0f) return@drawBehind
                    val spread = spec.shadowSpread.toPx() * bloom
                    val dy = spec.shadowOffsetY.toPx() * bloom
                    val r = surfaceCornerPx(size.height, compactHeightPx, expandedCornerPx) + spread
                    shadowPaint.color = shadowAccent.copy(alpha = spec.shadowOpacity * shown).toArgb()
                    val canvas = drawContext.canvas.nativeCanvas
                    val blur = spec.shadowBlur.toPx() * bloom
                    if (!SoftRoundRect.tryDraw(canvas, -spread, -spread + dy, size.width + spread, size.height + spread + dy,
                            r, blur * SHADOW_BLUR_SCALE, shadowPaint.color)) {
                        shadowPaint.maskFilter = shadowBlurCache.filter(blur)
                        canvas.drawRoundRect(-spread, -spread + dy, size.width + spread, size.height + spread + dy, r, r, shadowPaint)
                    }
                }
                .drawBehind {
                    val effectP = effectShadow.value * sweepAlpha.value
                    val p = if (effectP > 0f) effectP else if (layeredSurface) 0f else pulse.value
                    val shadowColor = if (effectP > 0f) lastSweepColor else pulseAccent
                    if (shadowColor == null || p <= 0f || shellAlpha() <= 0f) return@drawBehind
                    val spread = spec.pulseSpread.toPx()
                    val dy = spec.pulseOffsetY.toPx()
                    val r = surfaceCornerPx(size.height, compactHeightPx, expandedCornerPx) + spread
                    pulsePaint.color = shadowColor.copy(alpha = spec.pulseOpacity * p).toArgb()
                    val reach = if (effectP > 0f) size.width * sweep.value else size.width
                    val canvas = drawContext.canvas.nativeCanvas
                    if (!SoftRoundRect.tryDraw(canvas, -spread, -spread + dy, reach + spread, size.height + spread + dy,
                            r, spec.pulseBlur.toPx() * SHADOW_BLUR_SCALE, pulsePaint.color)) {
                        pulsePaint.maskFilter = pulseBlur
                        canvas.drawRoundRect(-spread, -spread + dy, reach + spread, size.height + spread + dy, r, r, pulsePaint)
                    }
                }
                .liquidNecks(liquidField)
                .graphicsLayer {
                    alpha = shellAlpha()
                    // Corner follows the live height so it can never outrun the size animation.
                    val seam = attachmentSeam()
                    shape = when {
                        bond > 0f -> bondedShape(bond, compactHeightPx, expandedCornerPx)
                        seam > 0f -> seamedSurfaceShape(compactHeightPx, expandedCornerPx, seamCornerPx, seam)
                        else -> surfaceShape
                    }
                    clip = true
                }
                .drawBehind {
                    val fill = maxOf(1f - detachedAmount(), collapse.value.coerceIn(0f, 1f))
                    drawRect(Color.Black.copy(alpha = fill))
                }
                .then(if (actions.isolatedPreview) Modifier.testTag("isolated_preview_surface") else Modifier)
                .onGloballyPositioned { coordinates ->
                    val host = visualRootCoordinates
                    if (host != null && host.isAttached && coordinates.isAttached) {
                        // Transform the bounds directly, without allocating two lists and walking all corners repeatedly.
                        val bounds = host.localBoundingBoxOf(coordinates, clipBounds = false)
                        if (bounds.left.isFinite() && bounds.top.isFinite() && bounds.right.isFinite() && bounds.bottom.isFinite()) {
                            visualBounds = bounds
                        }
                    }
                    if (coordinates.isAttached) {
                        val b = coordinates.boundsInWindow()
                        if (!actions.isolatedPreview) IslandSurfaceBridge.publish(
                            b.left, b.top, b.right, b.bottom,
                            surfaceCornerPx(coordinates.size.height.toFloat(), compactHeightPx, expandedCornerPx),
                        )
                    }
                }
                .composed {
                    val sweepStep by rememberStepped { sweepAlpha.value }
                    val outlineFade = (1f - bond) * (1f - sweepStep)
                    val liveOutline = outlineFor(outlineFade)
                    SideEffect {
                        if (!actions.isolatedPreview) IslandSurfaceBridge.publishOutline(
                            liveOutline?.toArgb(), outlineFade,
                            if (stage == IslandStage.Expanded) 1f - collapseMix() else 0f,
                        )
                    }
                    liveOutline?.let {
                        Modifier.border(spec.outlineThickness * (0.35f + 0.65f * outlineAlphaState.value), it, surfaceShape)
                    } ?: Modifier
                }
                .drawWithContent {
                    drawContent()
                    val a = sweepAlpha.value
                    if (a <= 0f) return@drawWithContent
                    val stroke = 2.dp.toPx()
                    val r = surfaceCornerPx(size.height, compactHeightPx, expandedCornerPx)
                    clipRect(right = size.width * sweep.value) {
                        drawRoundRect(
                            lastSweepColor.copy(alpha = lastSweepColor.alpha * a),
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                            size = Size(size.width - stroke, size.height - stroke),
                            cornerRadius = CornerRadius((r - stroke / 2f).coerceAtLeast(0f)),
                            style = Stroke(stroke),
                        )
                    }
                }
                // Finger-driven shrink sits inside the clip/background so the pill itself follows the drag.
                .layout { measurable, constraints ->
                    val child = measurable.measure(constraints)
                    val t = collapse.value.coerceIn(0f, 1f)
                    val end = if (t > 0f && previewCompactSize[0] > 0) {
                        IntSize(previewCompactSize[0], previewCompactSize[1].coerceAtLeast(minSurfaceHeight))
                    } else {
                        collapseEnd
                    }
                    // Never smaller than the camera, whatever a spring or fling does.
                    val pre = islandCollapsedSurfaceSize(
                        IntSize(child.width, child.height), end, t, IntSize(minSurfaceWidth, minSurfaceHeight), style = collapse.surfaceCollapseStyle,
                    )
                    val preW = pre.width
                    val preH = pre.height
                    val hiding = currentState.stage == IslandStage.Hidden
                    // While hiding, the pill keeps its last visible size until its turn to close into the camera.
                    val baseW = if (hiding && holdSize[0] > 0) holdSize[0] else preW
                    val baseH = if (hiding && holdSize[1] > 0) holdSize[1] else preH
                    val heightProgress = if (shellMotionStyle() == IslandAnimationStyle.Smooth) (squash.value / 0.4f).coerceIn(0f, 1f) else islandClosingAxis(squash.value, false, shellMotionStyle())
                    val widthProgress = widthProgress()
                    val pulled = dismissPull.value.coerceIn(0f, 1f)
                    val shellFloor = if (shellMotionStyle() == IslandAnimationStyle.Smooth) minSurfaceHeight else minSurfaceWidth
                    val w = lerp(lerp(baseW, shellFloor, widthProgress), minSurfaceHeight, pulled)
                    val h = lerp(baseH, minSurfaceHeight, heightProgress).coerceAtLeast(minSurfaceHeight)
                    if (!hiding) {
                        holdSize[0] = preW
                        holdSize[1] = preH
                    }
                    liveSurfaceHeight.intValue = h
                    liveSurfaceWidth.intValue = w
                    val range = (expandedHeight[0] - minSurfaceHeight).toFloat()
                    val p = if (range > 0f) ((h - minSurfaceHeight) / range).coerceIn(0f, 1f) else 0f
                    edgeShift.floatValue = (outsetPx * p).roundToInt().toFloat()
                    val dw = growTarget[0] - growFrom[0]
                    val dh = growTarget[1] - growFrom[1]
                    if (!growFlags[0] && growFrom[0] > 0 && (abs(dw) > 2 || abs(dh) > 2)) {
                        val prog = islandSurfaceGrowth(
                            IntSize(growFrom[0], growFrom[1]), IntSize(growTarget[0], growTarget[1]), IntSize(w, h),
                        )
                        if (prog >= 0.98f) growFlags[0] = true
                        growProgress.floatValue = if (growFlags[0]) 1f else prog
                    } else {
                        growProgress.floatValue = if (growFlags[0]) 1f else NO_SURFACE_GROWTH
                    }
                    val childX = when {
                        spec.growDirection > 0 -> 0
                        spec.growDirection < 0 -> w - child.width
                        else -> centeredX(w, child.width)
                    }
                    val heldX = childX + ((restingShiftPx() + spec.growDirection * (w - cameraSlotPx) / 2f) * pulled).roundToInt()
                    layout(w, h) { child.place(heldX, 0) }
                }
                .onSizeChanged { surfaceSize = it }
                .layout { measurable, constraints ->
                    val p = measurable.measure(constraints)
                    val floorW = if (stage == IslandStage.Compact) maxOf(minSurfaceWidth, compactFloorWidth()) else minSurfaceWidth
                    val w = p.width.coerceAtLeast(floorW)
                    val h = p.height.coerceAtLeast(minSurfaceHeight)
                    layout(w, h) { p.place(centeredX(w, p.width), 0) }
                }
                .animateIslandSurfaceSize(
                    stage = stage,
                    snapSize = (!actions.isolatedPreview && IslandLiveResize.active) || (stage == IslandStage.Compact && bubblesResizing),
                    opening = openingInProgress,
                    transitionStyle = transitionStyle,
                    steadyExpanded = focusedItem?.key == BriefPlugin.ITEM_KEY,
                    compactSettled = compactSettled,
                    alignment = when {
                        spec.growDirection > 0 -> Alignment.TopStart
                        spec.growDirection < 0 -> Alignment.TopEnd
                        else -> Alignment { size, space, _ -> IntOffset(centeredX(space.width, size.width), 0) }
                    },
                    finishedListener = { _, _ ->
                        if (dragCommitted && currentState.stage != IslandStage.Expanded && currentState.stage != IslandStage.Line) {
                            dragCommitted = false
                            scope.launch { collapse.animateTo(0f, motion.settle()) }
                        }
                    },
                )
                .layout { measurable, constraints ->
                    val p = measurable.measure(constraints)
                    val floorW = if (stage == IslandStage.Compact) maxOf(minSurfaceWidth, compactFloorWidth()) else minSurfaceWidth
                    growTarget[0] = p.width.coerceAtLeast(floorW)
                    growTarget[1] = p.height.coerceAtLeast(minSurfaceHeight)
                    layout(p.width, p.height) { p.place(0, 0) }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        actions.onInteraction()
                        val compact = currentState.stage == IslandStage.Compact
                        val rumble = compact && actions.compactGestures.hasLongPress
                        val holdMs = viewConfiguration.longPressTimeoutMillis
                        compactLongPressed = false
                        if (compact) {
                            IslandHaptics.touchDown(context)
                            scope.launch { jelly.pressDown() }
                        }
                        val ramp = if (rumble) {
                            if (actions.compactGestures.longPressOpensBrief) {
                                IslandHaptics.holdTickRampStart(context, holdMs)
                            } else {
                                IslandHaptics.holdRumbleStart(context, holdMs)
                            }
                            null
                        } else {
                            scope.launch {
                                IslandHaptics.RAMP_DELAYS_MS.forEachIndexed { step, wait ->
                                    delay(wait)
                                    IslandHaptics.longPressRamp(context, step)
                                }
                            }
                        }
                        var holding = true
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            if (holding && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                holding = false
                                ramp?.cancel()
                                if (rumble && !compactLongPressed) IslandHaptics.holdRumbleStop(context)
                            }
                        }
                        ramp?.cancel()
                        // Lifting early cuts the swell; after the press lands it has already finished.
                        if (rumble && holding && !compactLongPressed) IslandHaptics.holdRumbleStop(context)
                        if (compact) scope.launch { jelly.pressUp() }
                    }
                }
                .pointerInput(stage) {
                    if (stage == IslandStage.Hidden) return@pointerInput
                    detectTapGestures(
                        onTap = { handleTap(null) },
                        onLongPress = { handleLongPress(null) },
                    )
                }
                .pointerInput(stage, spec.swipeDismiss, spec.growDirection, cameraSlotPx) {
                    if (stage != IslandStage.Compact) return@pointerInput
                    val collapseRange = 120.dp.toPx()
                    var dismissBase = 0f
                    detectCompactGestures(
                        gestures = { actions.compactGestures },
                        isolatedPreview = actions.isolatedPreview,
                        jelly = jelly,
                        scope = scope,
                        context = context,
                        isBlocked = { compactLongPressed },
                        cameraDirection = { startX ->
                            dismissBase = collapseUneased(dismissPull.value)
                            val toCamera = windowWidth / 2f - surfaceLeft(size.width) - startX
                            when {
                                !spec.swipeDismiss || abs(toCamera) <= cameraSlotPx / 2f -> 0f
                                toCamera > 0f -> 1f
                                else -> -1f
                            }
                        },
                        onDismissDrag = { pulled -> dragDismiss(pulled, collapseRange, dismissBase) },
                        onDismissRelease = { crossed, velocity -> releaseDismiss(crossed, velocity, collapseRange) },
                    )
                }
                .pointerInput(stage) {
                    if (stage != IslandStage.Line && stage != IslandStage.Expanded) return@pointerInput
                    val collapseRange = 120.dp.toPx()
                    val dismissThreshold = 48.dp.toPx()
                    val flyOff = view.resources.displayMetrics.widthPixels * 0.85f
                    val tracker = VelocityTracker()
                    val peek = stage == IslandStage.Line
                    var startX = 0f
                    var dx = 0f
                    var dy = 0f
                    
                    var sliding = false
                    var dropping = false
                    var axisLocked = false
                    var lockedHorizontal = false
                    val downMode = spec.dismissDown && !peek
                    var switchMode = downMode
                    suspend fun awaitNextContent(focused: IslandItem) {
                        quietContentChange = true
                        val changed = withTimeoutOrNull(motion.wall(600L)) {
                            snapshotFlow { currentState.focused }.first {
                                it !== focused && (focused.contentId == null || it?.contentId != focused.contentId)
                            }
                        }
                        if (changed == null) quietContentChange = false
                    }
                    fun switchTarget(dir: Float): (() -> Unit)? {
                        val focused = currentState.focused ?: return null
                        val forward = if (focused.key == NotificationsPlugin.ITEM_KEY) {
                            notificationStackSwipeForward(dir, liveNotificationReversed)
                        } else if (mainSlot.sideAnim.targetValue > 0.5f) dir > 0f else dir < 0f
                        val index = focused.stack.indexOfFirst { it.current }
                        if (index >= 0) return focused.stack.getOrNull(if (forward) index + 1 else index - 1)?.onSelect
                        return if (forward) focused.queue?.let { { actions.onAdvance() } } else null
                    }
                    var crossed = false
                    var progress = 0f
                    var collapseBase = 0f
                    var dismissBase = 0f
                    var dropBase = 0f
                    var lastStep = 0f
                    val stepPx = 16.dp.toPx()
                    fun inwardSign(): Float {
                        val cameraX = when {
                            spec.growDirection > 0 -> cameraSlotPx / 2f
                            spec.growDirection < 0 -> size.width - cameraSlotPx / 2f
                            else -> size.width / 2f
                        }
                        return when {
                            startX < cameraX -> 1f
                            startX > cameraX -> -1f
                            else -> if (dx >= 0f) -1f else 1f
                        }
                    }
                    detectDragGestures(
                        onDragStart = { start ->
                            tracker.resetTracking()
                            startX = start.x
                            dx = 0f
                            dy = 0f
                            collapseBase = collapseUneased(collapse.value)
                            dismissBase = dismissOffset.value
                            dropBase = dropOffset.value
                            collapse.stop()
                            dismissOffset.stop()
                            dropOffset.stop()
                            dropping = false
                            axisLocked = false
                            switchMode = downMode || (!peek && currentState.focused?.dismissible != true)
                            lastStep = 0f
                            crossed = false
                            sliding = false
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dx += amount.x
                            dy += amount.y
                            tracker.addPosition(change.uptimeMillis, Offset(dx, dy))
                            val inward = dx * inwardSign()
                            if (!axisLocked) {
                                axisLocked = true
                                lockedHorizontal = abs(dx) >= abs(dy)
                            }
                            val horizontal = lockedHorizontal
                            val dismissible = currentState.focused?.dismissible == true
                            val canSwitch = dx != 0f && switchTarget(dx) != null
                            sliding = if (peek) horizontal && inward <= 0f else horizontal
                            carouselDrag = sliding && switchMode && !carouselActive
                            dropping = downMode && !horizontal && dropBase + dy > 0f
                            val slideFree = if (switchMode) canSwitch else dismissible
                            val slide = dismissBase + if (slideFree) dx else dx * 0.25f
                            val drop = dropBase + if (dismissible) dy else dy * 0.25f
                            if (sliding) {
                                progress = 0f
                                if (collapse.targetValue != 0f) scope.launch { collapse.animateTo(0f, motion.release()) }
                                if (dropOffset.targetValue != 0f) scope.launch { dropOffset.animateTo(0f, motion.fling()) }
                                dismissOffset.snapTo(slide)
                            } else if (dropping) {
                                progress = 0f
                                if (collapse.targetValue != 0f) scope.launch { collapse.animateTo(0f, motion.release()) }
                                if (dismissOffset.targetValue != 0f) scope.launch { dismissOffset.animateTo(0f, motion.fling()) }
                                dropOffset.snapTo(drop)
                            } else {
                                val pull = if (peek) maxOf(inward, -dy) else -dy
                                progress = (collapseBase + pull / collapseRange).coerceIn(0f, 1f)
                                collapse.snapTo(collapseEased(progress))
                                if (dismissOffset.targetValue != 0f) scope.launch { dismissOffset.animateTo(0f, motion.fling()) }
                                if (dropOffset.targetValue != 0f) scope.launch { dropOffset.animateTo(0f, motion.fling()) }
                            }
                            val now = when {
                                sliding -> abs(slide) > dismissThreshold && slideFree
                                dropping -> drop > dismissThreshold && dismissible
                                else -> progress > COLLAPSE_COMMIT
                            }
                            swipeIntent = when {
                                !now -> null
                                sliding && switchMode -> null
                                sliding || dropping -> SwipeIntent.Dismiss
                                else -> SwipeIntent.Hide
                            }
                            if (now != crossed) {
                                crossed = now
                                if (now) IslandHaptics.thresholdReached(context) else IslandHaptics.thresholdLeft(context)
                            } else {
                                val dist = hypot(dx, dy)
                                if (abs(dist - lastStep) >= stepPx) {
                                    lastStep = dist
                                    IslandHaptics.dragStep(context)
                                }
                            }
                        },
                        onDragEnd = {
                            swipeIntent = null
                            val v = tracker.calculateVelocity()
                            if (sliding && switchMode) {
                                val focused = currentState.focused
                                val flung = abs(v.x) > 1000f && sign(v.x) == sign(dismissOffset.value)
                                val dir = if (dismissOffset.value > 0f) 1f else -1f
                                val target = switchTarget(dir)
                                val commit = target != null && focused != null && (crossed || flung)
                                val width = size.width.toFloat().coerceAtLeast(1f)
                                scope.launch {
                                    if (!commit || focused == null || target == null) {
                                        dismissOffset.animateTo(0f, motion.fling(), initialVelocity = v.x)
                                        carouselDrag = false
                                        return@launch
                                    }
                                    IslandHaptics.commit(context)
                                    carouselStart = dismissOffset.value
                                    carouselDir = dir
                                    carouselReady = false
                                    carouselProgress.snapTo(0f)
                                    carouselActive = true
                                    carouselDrag = false
                                    dismissOffset.snapTo(0f)
                                    target()
                                    actions.onInteraction()
                                    try {
                                        coroutineScope {
                                            // Keep the outgoing snapshot in place until the next card can draw.
                                            if (focused.key == NotificationsPlugin.ITEM_KEY) {
                                                awaitNextContent(focused)
                                                carouselReady = true
                                            } else {
                                                launch {
                                                    awaitNextContent(focused)
                                                    carouselReady = true
                                                }
                                            }
                                            val remaining = abs(dir * width - carouselStart).coerceAtLeast(1f)
                                            carouselProgress.animateTo(
                                                1f,
                                                motion.profileSpring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow),
                                                initialVelocity = (abs(v.x) / remaining).coerceAtMost(6f),
                                            )
                                        }
                                    } finally {
                                        carouselActive = false
                                        carouselReady = false
                                        carouselProgress.snapTo(0f)
                                    }
                                }
                            } else if (dropping) {
                                val focused = currentState.focused
                                val flung = v.y > 1500f
                                val commit = focused?.dismissible == true && (crossed || flung)
                                scope.launch {
                                    if (!commit || focused == null) {
                                        dropOffset.animateTo(0f, motion.fling(), initialVelocity = v.y)
                                        return@launch
                                    }
                                    IslandHaptics.commit(context)
                                    if (focused.dismissInPlace) {
                                        actions.onDismiss()
                                        dropOffset.animateTo(0f, motion.fling())
                                        return@launch
                                    }
                                    val target = size.height.toFloat()
                                    val remaining = abs(target - dropOffset.value)
                                    val speed = maxOf(v.y, 2500f)
                                    val throwMs = (remaining / speed * 1000f).toInt().coerceIn(90, 200)
                                    dropOffset.animateTo(target, tween(throwMs, easing = LinearEasing))
                                    if (focused.queue != null) {
                                        actions.onDismiss()
                                        awaitNextContent(focused)
                                        dropOffset.snapTo(target * 0.3f)
                                        dropOffset.animateTo(0f, motion.fling())
                                    } else {
                                        dismissCommitted = true
                                        actions.onDismiss()
                                        dropOffset.snapTo(0f)
                                    }
                                }
                            } else if (sliding) {
                                val focused = currentState.focused
                                val flung = abs(v.x) > 1500f
                                val dir = if ((if (flung) v.x else dismissOffset.value) > 0f) 1f else -1f
                                val commit = focused?.dismissible == true && (crossed || flung)
                                scope.launch {
                                    if (!commit || focused == null) {
                                        dismissOffset.animateTo(0f, motion.fling(), initialVelocity = v.x)
                                        return@launch
                                    }
                                    IslandHaptics.commit(context)
                                    if (focused.dismissInPlace) {
                                        actions.onDismiss()
                                        dismissOffset.animateTo(0f, motion.fling())
                                        return@launch
                                    }
                                    val next = focused.queue?.next
                                    val travel = if (next != null) surfaceSize.width.toFloat().coerceAtLeast(1f) else flyOff
                                    val remaining = abs(dir * travel - dismissOffset.value)
                                    val speed = maxOf(abs(v.x), 2500f)
                                    val throwMs = (remaining / speed * 1000f).toInt().coerceIn(90, 200)
                                    val throwSpec = tween<Float>(throwMs, easing = LinearEasing)
                                    if (focused.queue != null) {
                                        pinnedReveal = next
                                        try {
                                            if (next != null) {
                                                dismissOffset.animateTo(dir * travel, motion.fling(), initialVelocity = v.x)
                                            } else {
                                                dismissOffset.animateTo(dir * travel, throwSpec)
                                            }
                                            actions.onDismiss()
                                            awaitNextContent(focused)
                                        } finally {
                                            dismissOffset.snapTo(0f)
                                            pinnedReveal = null
                                        }
                                    } else {
                                        dismissOffset.animateTo(dir * travel, throwSpec)
                                        dismissCommitted = true
                                        actions.onDismiss()
                                        dismissOffset.snapTo(0f)
                                    }
                                }
                            } else {
                                val pullVelocity = (if (peek) maxOf(v.x * inwardSign(), -v.y) else -v.y) / collapseRange
                                val commit = crossed || pullVelocity > 2f
                                scope.launch {
                                    if (commit) {
                                        IslandHaptics.collapse(context)
                                        collapse.settleCollapse(true, pullVelocity)
                                        dragCommitted = true
                                        actions.onCollapse()
                                    } else {
                                        collapse.settleCollapse(false, pullVelocity)
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            swipeIntent = null
                            scope.launch { collapse.animateTo(0f, motion.release()) }
                            scope.launch {
                                dismissOffset.animateTo(0f, motion.fling())
                                carouselDrag = false
                            }
                            scope.launch { dropOffset.animateTo(0f, motion.fling()) }
                        },
                    )
                },
        ) {
            val item = key.itemKey?.let { state.items[it] ?: lastItems[it] }
            // The frame the key changes on is drawn before the effect above runs: draw it as the handover's first frame
            // (old content fully visible, new content transparent) instead of flashing the new content.
            val canPreview = key.stage == IslandStage.Expanded || key.stage == IslandStage.Line
            val previewing = canPreview && showPreview
            val motionStyle = islandContentStyle(transitionStyle, previewing)
            val pending = key != lastKey && !(dragCommitted && !canPreview)
            val shownOutgoing = (if (pending && lastKey.stage != IslandStage.Hidden && !dismissCommitted) lastKey else outgoing)
                ?.takeIf { it != key }
            val cardCorner = if (key.stage == IslandStage.Expanded) spec.expandedCorner else spec.compactHeight / 2
            val layerAlign = when {
                spec.growDirection > 0 -> Alignment.TopStart
                spec.growDirection < 0 -> Alignment.TopEnd
                else -> Alignment.TopCenter
            }
            val queuedNext = pinnedReveal ?: item?.queue?.next?.takeIf { item.dismissible }
            val slideReveal = queuedNext != null && !spec.dismissDown
            if (showDismissReveal && slideReveal && queuedNext != null) {
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            val offset = dismissOffset.value
                            translationX = offset - sign(offset) * size.width
                        },
                    contentAlignment = layerAlign,
                ) {
                    StageContent(key.stage, queuedNext, state, spec, actions, interactive = false)
                }
            } else if (showDismissReveal && spec.gestureHints && item?.dismissible == true && !spec.dismissDown) {
                DismissReveal(
                    fromStart = revealDirection > 0f,
                    progress = { (abs(dismissOffset.value) / dismissThresholdPx).coerceIn(0f, 1f) },
                    corner = cardCorner,
                    modifier = Modifier.matchParentSize(),
                )
            }
            val backdrop = backdropSlot.content
            if (!layeredSurface && key.stage == IslandStage.Expanded && backdrop != null) {
                Box(
                    Modifier
                        .layout { measurable, _ ->
                            val p = measurable.measure(Constraints.fixed(surfaceSize.width.coerceAtLeast(0), surfaceSize.height.coerceAtLeast(0)))
                            layout(0, 0) { p.place(0, 0) }
                        }
                        .graphicsLayer {
                            alpha = entranceAlpha(contentAlpha.value) * islandExpandedContentCollapseAlpha(collapse.value, motion.styleFor(IslandAnimationPhase.Collapse)) *
                                if (surfaceSize.width > 0 && !slideReveal) (1f - abs(dismissOffset.value) / surfaceSize.width * 0.6f).coerceIn(0f, 1f) else 1f
                            translationX = dismissOffset.value + wiggle.value
                            val sliding = dismissOffset.value != 0f
                            shape = if (sliding) RoundedCornerShape(cardCorner.toPx()) else RectangleShape
                            clip = sliding
                        }
                        .drawBehind { if (dismissOffset.value != 0f) drawRect(Color.Black) },
                ) { backdrop() }
            }
            Box(contentAlignment = layerAlign) {
            // Keyed, so the leaving layer keeps its composition (a Line marquee doesn't restart when it becomes outgoing).
            for (layerKey in listOfNotNull(shownOutgoing, key)) key(layerKey) {
                val current = layerKey == key
                val providedLeading = inlineQueue.takeIf { current && inlineLineQueue }
                val layerModifier = if (current) {
                    Modifier
                        .layout { measurable, constraints ->
                            val p = measurable.measure(constraints)
                            if (key.stage == IslandStage.Expanded) {
                                expandedHeight[0] = p.height
                                if (layeredSurface) visualExpandedSize = IntSize(p.width, p.height)
                            }
                            layout(p.width, p.height) { p.place(0, 0) }
                        }
                        .onSizeChanged {
                            target = it
                            layerSizes[layerKey] = it
                            if (key.stage == IslandStage.Compact) {
                                compactSize = it
                                if (dragCommitted && previewCompactSize[0] > 0) {
                                    previewCompactSize[0] = it.width.coerceAtLeast(minSurfaceWidth)
                                    previewCompactSize[1] = it.height
                                }
                            }
                        }
                        .graphicsLayer {
                            alpha = (if (pending) 0f else entranceAlpha(contentAlpha.value)) *
                                (if (previewing) islandExpandedContentCollapseAlpha(collapse.value, motionStyle) else 1f) *
                                (if (carouselDrag || carouselActive || slideReveal || surfaceSize.width <= 0) 1f else (1f - abs(dismissOffset.value) / surfaceSize.width * 0.6f).coerceIn(0f, 1f)) *
                                (if (surfaceSize.height > 0) (1f - dropOffset.value / surfaceSize.height).coerceIn(0f, 1f) else 1f)
                            translationX = if (carouselActive) {
                                carouselStart + (carouselDir * size.width - carouselStart) * carouselProgress.value - carouselDir * size.width
                            } else {
                                dismissOffset.value + wiggle.value
                            }
                            val m = islandVisibleContentMotion(contentMotion.value,
                                if (openingStage) growProgress.floatValue else NO_SURFACE_GROWTH, motionStyle) -
                                if (previewing) collapse.value.coerceIn(0f, 1f) else 0f
                            // Only shrink (growing entry, drag preview); rising in from below keeps its size.
                            val entryScale = islandContentScaleForMotion(key.stage, spec.bondFlatExpanded, m,
                                shrinkOnly = true, elastic = openingStage && !previewing, style = motionStyle)
                            val scale = if (key.stage == IslandStage.Expanded && collapse.value > 0f && !spec.bondFlatExpanded) {
                                val visible = IntSize(liveSurfaceWidth.intValue, liveSurfaceHeight.intValue)
                                // The layer owns its measured content size; do not feed a second animated surface size back into it.
                                minOf(entryScale, islandContentFit(IntSize(size.width.roundToInt(), size.height.roundToInt()), visible))
                            } else entryScale
                            scaleX = scale
                            scaleY = scale
                            translationY = islandContentTranslation(contentShiftPx, m, motionStyle) + edgeCorrection(key.stage) + dropOffset.value
                            transformOrigin = TransformOrigin(contentOriginX, 0f)
                            val sliding = !carouselActive && !carouselDrag && (dismissOffset.value != 0f || dropOffset.value != 0f)
                            shape = if (sliding) RoundedCornerShape(cardCorner.toPx()) else RectangleShape
                            clip = sliding
                        }
                        .islandRevealMask(style = { motionStyle }) {
                            islandVisibleContentMotion(contentMotion.value,
                                if (openingStage) growProgress.floatValue else NO_SURFACE_GROWTH, motionStyle) -
                                if (previewing) collapse.value.coerceIn(0f, 1f) else 0f
                        }
                        .drawBehind { if (dismissOffset.value != 0f && backdrop == null && !layeredSurface) drawRect(Color.Black) }
                        .drawWithContent {
                            if (carouselActive) {
                                translate(left = carouselDir * size.width) { drawLayer(carouselSnapshot) }
                                if (carouselReady) drawContent()
                            } else {
                                if (carouselDrag) carouselSnapshot.record { this@drawWithContent.drawContent() }
                                drawContent()
                            }
                        }
                } else {
                    Modifier
                        .layout { measurable, _ ->
                            val last = layerSizes[layerKey]
                            val p = measurable.measure(if (last != null) Constraints.fixed(last.width, last.height) else Constraints())
                            val x = when {
                                spec.growDirection > 0 -> 0
                                spec.growDirection < 0 -> -p.width
                                else -> -p.width / 2
                            }
                            layout(0, 0) { p.place(x, 0) }
                        }
                        .graphicsLayer {
                            val m = if (pending) contentMotion.value else outgoingMotion.value
                            alpha = if (pending) contentAlpha.value else minOf(outgoingAlpha.value, leaveGate(if (openingStage) 0.5f else 0.35f))
                            val scale = islandContentScaleForMotion(layerKey.stage, spec.bondFlatExpanded, m, style = transitionStyle)
                            scaleX = scale
                            scaleY = scale
                            translationY = islandContentTranslation(contentShiftPx, m, transitionStyle) + edgeCorrection(layerKey.stage)
                            transformOrigin = TransformOrigin(contentOriginX, 0f)
                        }
                        .islandRevealMask(style = { transitionStyle }) { if (pending) contentMotion.value else outgoingMotion.value }
                }
                val layerItem = if (current) item else layerKey.itemKey?.let { state.items[it] ?: lastItems[it] }
                val layerLayered = layerItem?.expandedSurfaceStyle == ExpandedSurfaceStyle.Layered
                Box(layerModifier) {
                    CompositionLocalProvider(
                        LocalIslandBackdropSlot provides if (layerLayered) backdropSink else backdropSlot.takeIf { current },
                        LocalIslandCollapse provides { if (current) collapse.value else 0f },
                        LocalIslandSurfaceAccent provides remember(layerKey, current) { { color: Color -> if (current) layerKey.itemKey?.let { reportedAccents[it] = color } } },
                        LocalLineInset provides if (current) lineInsets else (0.dp to 0.dp),
                        LocalLineLeading provides inlineQueue.takeIf { current && inlineLineQueue },
                        LocalIslandMorph provides remember(layerKey) { IslandMorphLayer(morph, layerKey) },
                    ) {
                        StageContent(
                            layerKey.stage, layerItem, state, spec, actions, interactive = current,
                            onCellTap = ::handleTap,
                            onCellLongPress = ::handleLongPress,
                            bubble = mainCompact,
                            splitBubble = splitCompact,
                            onSlack = { if (current) compactSlack.intValue = it },
                            onBaseWidth = { if (current) compactBaseWidth.intValue = it },
                            onNearSide = { if (current) previewNearSide.intValue = it },
                            onNeed = { main, split ->
                                if (current) {
                                    compactNeed.intValue = main
                                    compactNeedSplit.intValue = split
                                }
                            },
                        )
                    }
                }
            }
            Spacer(
                Modifier
                    .matchParentSize()
                    .onGloballyPositioned {
                        val origin = it.boundsInRoot().topLeft
                        morphOrigin[0] = origin.x
                        morphOrigin[1] = origin.y
                    }
                    .drawBehind { if (morph.running) morph.draw(this, Offset(morphOrigin[0], morphOrigin[1])) },
            )
            SwipeIntentChip(
                intent = swipeIntent.takeIf { key.stage == IslandStage.Expanded && spec.gestureHints },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = spec.expandedOutset + spec.expandedTopPadding + spec.compactHeight + 4.dp),
            )
            if (previewing) {
                // Compact content fades in underneath the finger, so release only has to finish the motion.
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            val t = collapse.value.coerceIn(0f, 1f)
                            alpha = islandCompactContentCollapseAlpha(t, motionStyle)
                            val m = 1f - t
                            val scale = islandContentScaleForMotion(IslandStage.Compact, false, m, style = motionStyle)
                            scaleX = scale
                            scaleY = scale
                            translationY = islandContentTranslation(contentShiftPx, m, motionStyle) + edgeCorrection(IslandStage.Compact)
                            transformOrigin = TransformOrigin(contentOriginX, 0f)
                        }.islandRevealMask(style = { motionStyle }) { 1f - collapse.value.coerceIn(0f, 1f) },
                    contentAlignment = layerAlign,
                ) {
                    Box(
                        Modifier.layout { measurable, constraints ->
                            val p = measurable.measure(Constraints(maxHeight = constraints.maxHeight))
                            val empty = state.arrangement.visibleItems.isEmpty() && state.sideBubble == null && state.splitBubble == null
                            previewCompactSize[0] = if (empty) 0 else p.width.coerceAtLeast(minSurfaceWidth)
                            previewCompactSize[1] = p.height
                            layout(p.width, p.height) { p.place(0, 0) }
                        },
                    ) {
                        CompactTemplate(
                            state = state,
                            spec = spec,
                            onCellTap = {},
                            onCellLongPress = {},
                            bubble = mainCompact,
                            splitBubble = splitCompact,
                            onSlack = { compactSlack.intValue = it },
                            onBaseWidth = { compactBaseWidth.intValue = it },
                            preview = actions.isolatedPreview,
                            onNearSide = { previewNearSide.intValue = it },
                            onNeed = { main, split ->
                                compactNeed.intValue = main
                                compactNeedSplit.intValue = split
                            },
                        )
                    }
                }
            }
            }
        }
        if (showCameraRing) {
            val ringColor = com.sameerasw.essentials.island.ui.components.islandAccent()
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 2.dp.toPx()
                val radius = spec.compactHeight.toPx() / 2f
                drawCircle(
                    color = ringColor,
                    radius = radius + stroke / 2f,
                    center = Offset(size.width / 2f, spec.surfaceTop.toPx() + radius),
                    style = Stroke(width = stroke),
                )
                val centerX = size.width / 2f
                val top = spec.surfaceTop.toPx()
                val bottom = top + spec.compactHeight.toPx()
                val widths = listOf(
                    spec.lineWidth.toPx() to 1f,
                    spec.peekWidth.toPx() to 0.6f,
                    spec.expandedWidth.toPx() * spec.expandedScale to 0.35f,
                )
                widths.forEach { (width, alpha) ->
                    listOf(centerX - width / 2f, centerX + width / 2f).forEach { x ->
                        drawLine(
                            color = ringColor.copy(alpha = alpha),
                            start = Offset(x, top),
                            end = Offset(x, bottom),
                            strokeWidth = stroke / 2f,
                        )
                    }
                }
            }
        }
    }
    }
    }
}

private const val BOND_DELAY_MS = 3000L
private const val GULP_AT = 0.86f
private const val HOLD_DELAY_MS = 120L
private const val HOLD_MS = 420

/** Recognition follows elapsed time even if the system skips or stretches animation frames. */
internal suspend fun awaitNotificationHold(onRumble: (Long) -> Unit, animate: suspend () -> Unit) {
    delay(HOLD_DELAY_MS)
    coroutineScope {
        onRumble(HOLD_MS.toLong())
        val progress = launch { animate() }
        try {
            delay(HOLD_MS.toLong())
        } finally {
            progress.cancel()
        }
    }
}
private const val GULP_VELOCITY = 13f
private const val ANIMATION_STEPS = 12

@Composable
private fun rememberStepped(read: () -> Float): State<Float> =
    remember { derivedStateOf { (read().coerceIn(0f, 1f) * ANIMATION_STEPS).roundToInt() / ANIMATION_STEPS.toFloat() } }

private fun surfaceCornerPx(height: Float, compactHeightPx: Float, expandedCornerPx: Float, seam: Float = 0f, seamCornerPx: Float = 0f): Float {
    val t = ((height - compactHeightPx) / compactHeightPx).coerceIn(0f, 1f)
    val cap = height / 2f + (height / 2f - seamCornerPx).coerceAtLeast(0f) * seam.coerceIn(0f, 1f)
    return (compactHeightPx / 2f + (expandedCornerPx - compactHeightPx / 2f) * t).coerceAtMost(cap)
}

private fun seamCorner(corner: Float, seamCornerPx: Float, seam: Float): Float = corner + (minOf(seamCornerPx, corner) - corner) * seam

private fun seamedSurfaceOutline(size: Size, compactHeightPx: Float, expandedCornerPx: Float, seamCornerPx: Float, seam: Float): Outline {
    val r = surfaceCornerPx(size.height, compactHeightPx, expandedCornerPx, seam, seamCornerPx)
    val top = CornerRadius(r)
    val bottom = CornerRadius(seamCorner(r, seamCornerPx, seam.coerceIn(0f, 1f)))
    return Outline.Rounded(RoundRect(size.toRect(), top, top, bottom, bottom))
}

internal fun seamedSurfaceShape(compactHeightPx: Float, expandedCornerPx: Float, seamCornerPx: Float, seam: Float): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        seamedSurfaceOutline(size, compactHeightPx, expandedCornerPx, seamCornerPx, seam)
}

private fun bondedShape(progress: Float, compactHeightPx: Float, expandedCornerPx: Float): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val t = ((size.height - compactHeightPx) / compactHeightPx).coerceIn(0f, 1f)
        val r = (compactHeightPx / 2f + (expandedCornerPx - compactHeightPx / 2f) * t).coerceAtMost(size.height / 2f)
        val top = CornerRadius(r * (1f - progress))
        val bottom = CornerRadius(r)
        return Outline.Rounded(RoundRect(size.toRect(), top, top, bottom, bottom))
    }
}

private const val VANISH_MS = 220
private const val SPLIT_OVERSHOOT = 1.15f

private fun lerp(a: Int, b: Int, t: Float): Int = (a + (b - a) * t).roundToInt()

@Composable
private fun DismissReveal(fromStart: Boolean, progress: () -> Float, corner: Dp, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 20.dp),
        contentAlignment = if (fromStart) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.graphicsLayer {
                val p = progress()
                alpha = p
                translationX = (if (fromStart) -1f else 1f) * (1f - p) * 12.dp.toPx()
            },
        ) {
            Icon(painterResource(R.drawable.rounded_close_24), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            TranslatableText(R.string.action_dismiss, style = IslandTextStyles.title)
        }
    }
}

private val IslandStage.rank: Int
    get() = when (this) {
        IslandStage.Hidden -> 0
        IslandStage.Compact -> 1
        IslandStage.Line -> 2
        IslandStage.Expanded -> 3
    }

internal fun contentScaleFor(
    stage: IslandStage,
    flat: Boolean = false,
    style: IslandAnimationStyle = IslandMotion.style,
): Float {
    if (flat && stage == IslandStage.Expanded) return 0f
    return when (style) {
        IslandAnimationStyle.Smooth -> when (stage) {
            IslandStage.Hidden, IslandStage.Compact -> 0.25f
            IslandStage.Line -> 0.1f
            IslandStage.Expanded -> IslandMotion.CONTENT_SCALE
        }
        IslandAnimationStyle.Spring -> when (stage) {
            IslandStage.Hidden, IslandStage.Compact -> 0.32f
            IslandStage.Line -> 0.20f
            IslandStage.Expanded -> 0.16f
        }
        IslandAnimationStyle.Quick -> when (stage) {
            IslandStage.Hidden, IslandStage.Compact -> 0.36f
            IslandStage.Line -> 0.24f
            IslandStage.Expanded -> 0.20f
        }
        IslandAnimationStyle.Bloom -> 0.65f
        IslandAnimationStyle.Fusion -> 0.33f
        IslandAnimationStyle.Unfold, IslandAnimationStyle.Reveal, IslandAnimationStyle.Glide,
        IslandAnimationStyle.Minimal -> 0f
    }
}

private val NoActions = object : IslandActions {
    override fun onTap(itemKey: String?): IslandTapOutcome = IslandTapOutcome.Rejected
    override fun onLongPress(itemKey: String?) {}
    override fun onCollapse() {}
    override fun onDismiss(): Boolean = false
    override fun onOpenFocused() {}
    override fun onInteraction() {}
    override fun onTextInputChanged(active: Boolean) {}
    override fun onAdvance(): Boolean = false
}

@Composable
private fun StageContent(
    stage: IslandStage,
    item: IslandItem?,
    state: IslandUiState,
    spec: IslandLayoutSpec,
    actions: IslandActions,
    interactive: Boolean,
    onCellTap: (String) -> Unit = {},
    onCellLongPress: (String) -> Unit = {},
    bubble: CompactBubble = CompactBubble(),
    splitBubble: CompactBubble = CompactBubble(),
    onSlack: (Int) -> Unit = {},
    onBaseWidth: (Int) -> Unit = {},
    onNeed: (bubbleSide: Int, splitSide: Int) -> Unit = { _, _ -> },
    onNearSide: (Int) -> Unit = {},
) {
    val a = if (interactive) actions else NoActions
    when (stage) {
        IslandStage.Hidden -> Spacer(Modifier.size(spec.compactHeight, spec.compactHeight))
        IslandStage.Compact -> {
            val feedback = if (actions.isolatedPreview) null else IslandSlideFeedback.state.collectAsState().value
            val takeover = feedback
            if (takeover is SlideFeedback.Level || takeover is SlideFeedback.Sound || (takeover != null && state.arrangement.visibleItems.isEmpty())) {
                SlideFeedbackCompact(takeover, spec)
            } else {
                CompactTemplate(
                    state = state,
                    spec = spec,
                    onCellTap = { if (interactive) onCellTap(it) },
                    onCellLongPress = { if (interactive) onCellLongPress(it) },
                    bubble = bubble,
                    splitBubble = splitBubble,
                    onSlack = onSlack,
                    onBaseWidth = onBaseWidth,
                    onNeed = onNeed,
                    preview = actions.isolatedPreview,
                    onNearSide = onNearSide,
                )
            }
        }
        IslandStage.Line -> item?.line?.let {
            val inset = LocalLineInset.current
            LineTemplate(it, spec, inset.first, inset.second, leading = LocalLineLeading.current)
        }
            ?: Spacer(Modifier.size(spec.peekWidth, spec.compactHeight))
        IslandStage.Expanded -> item?.let {
            ExpandedHost(
                item = it,
                spec = spec,
                onCollapse = a::onCollapse,
                onDismiss = { a.onDismiss() },
                onOpen = a::onOpenFocused,
                onTextInput = a::onTextInputChanged,
                onKeepAlive = a::onInteraction,
                onHold = a::onHold,
                current = interactive,
                isolatedPreview = actions.isolatedPreview,
            )
        }
    }
}

@Composable
private fun SwipeIntentChip(intent: SwipeIntent?, modifier: Modifier) {
    var shown by remember { mutableStateOf(SwipeIntent.Dismiss) }
    if (intent != null) shown = intent
    AnimatedVisibility(
        visible = intent != null,
        modifier = modifier,
        enter = fadeIn(motionTween(120)) + scaleIn(motionSpring(dampingRatio = 0.55f, stiffness = 600f), initialScale = 0.6f),
        exit = fadeOut(motionTween(100)) + scaleOut(motionTween(100), targetScale = 0.8f),
    ) {
        val hide = shown == SwipeIntent.Hide
        val container = if (hide) Color(0xFFAECBFA) else Color(0xFFF6AEA9)
        val ink = if (hide) Color(0xFF0B2A5B) else Color(0xFF5C1210)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(container)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painterResource(if (hide) R.drawable.rounded_visibility_off_24 else R.drawable.rounded_close_24),
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(16.dp),
            )
            Text(
                stringResource(if (hide) R.string.island_action_hide else R.string.action_dismiss),
                style = IslandTextStyles.line.copy(color = ink, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}
