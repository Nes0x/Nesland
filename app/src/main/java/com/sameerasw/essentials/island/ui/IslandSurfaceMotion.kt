package com.sameerasw.essentials.island.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.snap
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.state.Cancellable
import com.sameerasw.essentials.island.state.IslandCollapseAnimator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val ISLAND_CONTENT_SHIFT_DP = 10

/** Shared by the Island and manually opened panels that live in their own window. */
internal fun Modifier.animateIslandSurfaceSize(
    stage: IslandStage,
    alignment: Alignment,
    compactSettled: Boolean = false,
    opening: Boolean = false,
    steadyExpanded: Boolean = false,
    snapSize: Boolean = false,
    finishedListener: ((IntSize, IntSize) -> Unit)? = null,
    transitionStyle: IslandAnimationStyle = IslandMotion.styleFor(IslandAnimationPhase.Expand),
): Modifier =
    animateContentSize(
        animationSpec = when {
            snapSize -> snap()
            opening && (stage == IslandStage.Expanded || stage == IslandStage.Line) -> IslandMotion.openingSize(transitionStyle)
            stage == IslandStage.Expanded && steadyExpanded -> IslandMotion.sizeSteady
            stage == IslandStage.Expanded || stage == IslandStage.Line -> IslandMotion.size
            stage == IslandStage.Compact && compactSettled -> IslandMotion.compactSize
            else -> IslandMotion.collapseSize
        },
        alignment = alignment,
        finishedListener = finishedListener,
    )

internal suspend fun animateIslandCollapse(progress: IslandDrag) {
    progress.animateTo(1f, IslandMotion.collapseProgress(), surfaceStyle = progress.surfaceCollapseStyle ?: IslandMotion.styleFor(IslandAnimationPhase.Collapse).takeIf { progress.value <= 0f })
}

internal fun CoroutineScope.islandCollapseAnimator(
    collapse: IslandDrag,
    dismissOffset: IslandDrag,
    onCommitted: () -> Unit,
): IslandCollapseAnimator = { finish ->
    if (dismissOffset.value != 0f) launch { dismissOffset.animateTo(0f, IslandMotion.release()) }
    val animation = launch(start = CoroutineStart.UNDISPATCHED) {
        var completed = false
        try {
            animateIslandCollapse(collapse)
            completed = true
            onCommitted()
        } finally {
            // A new drag owns its position. Only release the controller's pending request.
            finish(completed)
        }
    }
    Cancellable {
        // Renewing the same focus may never change the content key. Restore the live
        // surface directly, starting before another pointer can take ownership.
        if (animation.isActive) {
            animation.cancel()
            launch(start = CoroutineStart.UNDISPATCHED) { collapse.animateTo(0f, IslandMotion.release()) }
        }
    }
}

internal fun islandCollapsedSurfaceSize(
    expanded: IntSize,
    compact: IntSize,
    progress: Float,
    minimum: IntSize,
    staged: Boolean = false,
    style: IslandAnimationStyle? = if (staged) IslandAnimationStyle.Unfold else null,
): IntSize {
    fun size(from: Int, to: Int, axisProgress: Float): Int = if (axisProgress > 0f) (from + (to - from) * axisProgress).roundToInt() else from
    val horizontal = islandClosingAxis(progress, true, style)
    val vertical = islandClosingAxis(progress, false, style)
    return IntSize(
        size(expanded.width, compact.width, horizontal).coerceAtLeast(minimum.width),
        size(expanded.height, compact.height, vertical).coerceAtLeast(minimum.height),
    )
}

/** A direct gesture stays linear; only an automatic close uses shaped axes. */
internal fun islandClosingAxis(progress: Float, horizontal: Boolean, style: IslandAnimationStyle?): Float {
    val p = progress.coerceIn(0f, 1f)
    fun segment(start: Float, span: Float) = smoothAlpha(((p - start) / span).coerceIn(0f, 1f))
    return when (style) {
        IslandAnimationStyle.Unfold -> if (horizontal) segment(0.34f, 0.66f) else segment(0f, 0.66f)
        IslandAnimationStyle.Spring -> if (horizontal) segment(0.10f, 0.90f) else p * (2f - p)
        IslandAnimationStyle.Quick -> if (horizontal) p * (2f - p) else segment(0f, 0.85f)
        IslandAnimationStyle.Glide -> if (horizontal) segment(0.12f, 0.88f) else segment(0f, 1f)
        IslandAnimationStyle.Bloom -> if (horizontal) p * p else p * (2f - p)
        IslandAnimationStyle.Fusion -> if (horizontal) segment(0f, 0.70f) else segment(0.32f, 0.68f)
        IslandAnimationStyle.Reveal -> if (horizontal) segment(0.62f, 0.38f) else p
        else -> p
    }
}

internal fun islandContentStyle(transition: IslandAnimationStyle, collapsing: Boolean): IslandAnimationStyle =
    if (collapsing) IslandMotion.styleFor(IslandAnimationPhase.Collapse) else transition

internal fun islandTransitionPhase(from: IslandStage, to: IslandStage): IslandAnimationPhase? = when {
    from == to -> null
    from == IslandStage.Hidden -> IslandAnimationPhase.Appear
    to == IslandStage.Hidden -> IslandAnimationPhase.Disappear
    to.ordinal > from.ordinal -> IslandAnimationPhase.Expand
    else -> IslandAnimationPhase.Collapse
}

/** Keep text, icons and buttons together as the clipping surface closes around them. */
internal fun islandContentFit(full: IntSize, visible: IntSize): Float {
    if (full.width <= 0 || full.height <= 0) return 1f
    return minOf(visible.width.toFloat() / full.width, visible.height.toFloat() / full.height).coerceIn(0f, 1f)
}

internal fun islandSurfaceGrowth(from: IntSize, target: IntSize, current: IntSize): Float {
    fun axis(start: Int, end: Int, live: Int): Float {
        val delta = end - start
        return if (abs(delta) > 2) ((live - start).toFloat() / delta).coerceIn(0f, 1f) else 1f
    }
    return minOf(axis(from.width, target.width, current.width), axis(from.height, target.height, current.height))
}

internal const val NO_SURFACE_GROWTH = -1f

internal fun islandContentGrowGate(progress: Float, start: Float, span: Float): Float =
    if (progress < 0f) 1f else ((progress - start) / span).coerceIn(0f, 1f)

private fun smoothAlpha(t: Float) = t * t * (3f - 2f * t)

internal fun islandExpandedContentGrowGate(progress: Float): Float =
    smoothAlpha(islandContentGrowGate(progress, 0.3f, 0.5f))

/** The measured geometry and time-based fade constrain the same opacity, not two stacked fades. */
internal fun islandOpeningContentAlpha(fade: Float, progress: Float, style: IslandAnimationStyle = IslandMotion.style): Float {
    val reveal = when (style) {
        IslandAnimationStyle.Smooth -> islandContentGrowGate(progress, 0.18f, 0.65f)
        IslandAnimationStyle.Spring -> islandContentGrowGate(progress, 0.18f, 0.55f)
        IslandAnimationStyle.Quick -> islandContentGrowGate(progress, 0.16f, 0.40f)
        IslandAnimationStyle.Glide -> islandContentGrowGate(progress, 0.25f, 0.70f)
        IslandAnimationStyle.Minimal -> islandContentGrowGate(progress, 0.22f, 0.55f)
        IslandAnimationStyle.Unfold -> islandContentGrowGate(progress, 0.32f, 0.65f)
        IslandAnimationStyle.Bloom -> islandContentGrowGate(progress, 0.10f, 0.62f)
        IslandAnimationStyle.Fusion -> islandContentGrowGate(progress, 0.30f, 0.52f)
        IslandAnimationStyle.Reveal -> islandContentGrowGate(progress, 0.04f, 0.30f)
    }
    return minOf(fade.coerceIn(0f, 1f), smoothAlpha(reveal))
}

internal fun islandOutgoingContentGate(progress: Float, end: Float): Float =
    if (progress < 0f) 1f else (1f - progress / end).coerceIn(0f, 1f)

internal fun islandCompactContentCollapseAlpha(progress: Float, style: IslandAnimationStyle = IslandMotion.style): Float =
    smoothAlpha(when (style) {
        IslandAnimationStyle.Smooth -> (progress - 0.20f) / 0.55f
        IslandAnimationStyle.Spring -> (progress - 0.20f) / 0.50f
        IslandAnimationStyle.Quick -> (progress - 0.26f) / 0.28f
        IslandAnimationStyle.Glide -> (progress - 0.10f) / 0.75f
        IslandAnimationStyle.Minimal -> (progress - 0.28f) / 0.42f
        IslandAnimationStyle.Unfold -> (progress - 0.30f) / 0.62f
        IslandAnimationStyle.Bloom -> (progress - 0.12f) / 0.65f
        IslandAnimationStyle.Fusion -> (progress - 0.10f) / 0.54f
        IslandAnimationStyle.Reveal -> (progress - 0.04f) / 0.90f
    }.coerceIn(0f, 1f))

internal fun islandExpandedContentCollapseAlpha(progress: Float, style: IslandAnimationStyle = IslandMotion.style): Float =
    1f - islandCompactContentCollapseAlpha(progress, style)

/** Only decorative content moves; the measured shell and direct drag progress stay unchanged. */
internal fun islandContentTranslation(shiftPx: Float, motion: Float, style: IslandAnimationStyle = IslandMotion.style): Float = when (style) {
    IslandAnimationStyle.Smooth -> shiftPx * motion
    IslandAnimationStyle.Spring -> shiftPx * motion.coerceIn(-1f, 1f) * 1.20f
    IslandAnimationStyle.Quick, IslandAnimationStyle.Minimal, IslandAnimationStyle.Unfold, IslandAnimationStyle.Reveal -> 0f
    IslandAnimationStyle.Bloom -> shiftPx * abs(motion).coerceIn(0f, 1f) * 2.8f
    IslandAnimationStyle.Fusion -> shiftPx * abs(motion).coerceIn(0f, 1f) * 0.8f
    // Glide always comes from and returns below the content's resting position, clear of the top camera.
    IslandAnimationStyle.Glide -> shiftPx * abs(motion).coerceAtMost(1f) * 3.2f
}

internal fun islandContentScaleForMotion(
    stage: IslandStage,
    flat: Boolean,
    motion: Float,
    shrinkOnly: Boolean = false,
    elastic: Boolean = false,
    style: IslandAnimationStyle = IslandMotion.style,
): Float {
    val factor = contentScaleFor(stage, flat, style)
    val sample = when (style) {
        IslandAnimationStyle.Smooth -> if (shrinkOnly) motion.coerceAtMost(0f) else motion
        IslandAnimationStyle.Spring -> when {
            shrinkOnly && elastic -> motion.coerceIn(-1f, 0.16f)
            shrinkOnly -> motion.coerceIn(-1f, 0f)
            else -> motion.coerceIn(-1f, 0.28f)
        }
        IslandAnimationStyle.Quick -> if (shrinkOnly) motion.coerceIn(-1f, 0f) else -abs(motion).coerceAtMost(1f)
        IslandAnimationStyle.Glide, IslandAnimationStyle.Minimal, IslandAnimationStyle.Unfold, IslandAnimationStyle.Reveal -> 0f
        IslandAnimationStyle.Bloom -> if (motion > 0f && elastic) motion.coerceAtMost(0.13f) else -abs(motion).coerceAtMost(1f)
        IslandAnimationStyle.Fusion -> -abs(motion).coerceAtMost(1f)
    }
    return 1f + factor * sample
}

/** Draw-phase mask avoids recomposing the layer or allocating a shape for every frame. */
/** Tie expressive content motion to measured opening; its effect cannot finish behind the shell. */
internal fun islandVisibleContentMotion(motion: Float, growth: Float, style: IslandAnimationStyle = IslandMotion.style): Float =
    if ((style == IslandAnimationStyle.Bloom || style == IslandAnimationStyle.Fusion || style == IslandAnimationStyle.Reveal)
        && growth >= 0f && growth < 0.98f) minOf(motion, growth - 1f) else motion

internal fun islandRevealFraction(motion: Float) = (1f - abs(motion)).coerceIn(0f, 1f)

internal fun Modifier.islandRevealMask(style: () -> IslandAnimationStyle = { IslandMotion.style }, motion: () -> Float): Modifier = drawWithContent {
    if (style() == IslandAnimationStyle.Reveal) {
        val fraction = islandRevealFraction(motion())
        if (fraction < 1f && size.height > 0f) clipRect(bottom = size.height * fraction) { this@drawWithContent.drawContent() }
        else drawContent()
    } else drawContent()
}

/** Ease absorption along the actual bubble-to-shell bridge, preserving both endpoints. */
internal fun islandFusionProgress(progress: Float, style: IslandAnimationStyle = IslandMotion.style): Float =
    if (style == IslandAnimationStyle.Fusion) smoothAlpha(progress.coerceIn(0f, 1f)) else progress

internal fun islandBubbleAppearanceAlpha(appear: Float, style: IslandAnimationStyle = IslandMotion.style): Float = when (style) {
    IslandAnimationStyle.Quick -> appear * (2f - appear)
    IslandAnimationStyle.Glide -> smoothAlpha(appear)
    IslandAnimationStyle.Fusion -> smoothAlpha(appear)
    IslandAnimationStyle.Bloom -> appear * (2f - appear)
    else -> appear
}

internal fun islandBubbleAppearanceScale(
    appear: Float,
    rawProgress: Float,
    fades: Boolean,
    settling: Boolean,
    style: IslandAnimationStyle = IslandMotion.style,
): Float = when (style) {
    IslandAnimationStyle.Smooth -> if (fades) 0.6f + 0.4f * appear else 1f
    IslandAnimationStyle.Spring -> (if (fades) 0.5f + 0.5f * appear else 1f) +
        (if (settling) (rawProgress - 1f).coerceIn(0f, 0.1f) else 0f)
    IslandAnimationStyle.Quick -> if (fades) 0.8f + 0.2f * appear else 1f
    IslandAnimationStyle.Glide, IslandAnimationStyle.Minimal, IslandAnimationStyle.Unfold, IslandAnimationStyle.Reveal -> 1f
    IslandAnimationStyle.Bloom -> if (fades) 0.15f + 0.85f * appear else 1f
    IslandAnimationStyle.Fusion -> if (fades) 0.35f + 0.65f * smoothAlpha(appear) else 1f
}

internal suspend fun animateIslandContentEntrance(
    alpha: Animatable<Float, AnimationVector1D>,
    motion: Animatable<Float, AnimationVector1D>,
    growing: Boolean,
    handOver: Boolean,
    synchronizedOpening: Boolean = false,
    style: IslandAnimationStyle = IslandMotion.style,
) = coroutineScope {
    launch {
        if (style == IslandAnimationStyle.Minimal) motion.snapTo(0f)
        else motion.animateTo(0f, IslandMotion.contentEntranceMotion(growing, synchronizedOpening, style))
    }
    alpha.animateTo(1f, IslandMotion.phaseTween(style,
        durationMillis = if (synchronizedOpening) 260 else if (growing) 200 else 160,
        delayMillis = if (handOver && !synchronizedOpening) 60 else 0,
    ))
}

internal fun compactSurfaceShift(width: Int, cameraSlot: Int, direction: Int, pull: Float): Int =
    (direction * (width - cameraSlot) / 2f * (1f - pull.coerceIn(0f, 1f))).roundToInt()

internal fun islandOwnsShell(stage: IslandStage, bubbleOnly: Boolean, feedback: Boolean, previous: Boolean) =
    when (stage) {
        IslandStage.Hidden -> previous
        IslandStage.Compact -> !bubbleOnly || feedback
        IslandStage.Line, IslandStage.Expanded -> true
    }
