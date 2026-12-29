package com.sameerasw.essentials.island.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.gestures.CompactGestures
import com.sameerasw.essentials.island.gestures.IslandSlideFeedback
import com.sameerasw.essentials.island.gestures.SlideMode
import com.sameerasw.essentials.island.gestures.compactSlideFeedback
import com.sameerasw.essentials.island.gestures.isCompactSlideCommit
import com.sameerasw.essentials.island.gestures.isHorizontalGesture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

class CompactJellyState {
    val press = Animatable(0f)
    internal val stretchX = IslandDrag()
    internal val stretchY = IslandDrag()
    internal var clearFeedback: Job? = null

    suspend fun pressDown() = press.animateTo(1f, motionSpring(0.6f, 900f))
    suspend fun pressUp() = press.animateTo(0f, JellySpring)

    suspend fun releaseStretch(velocityX: Float, velocityY: Float) = coroutineScope {
        launch { stretchX.animateTo(0f, JellySpring, velocityX) }
        launch { stretchY.animateTo(0f, JellySpring, velocityY) }
    }

    companion object {
        const val PRESS_SCALE = 0.035f
        const val MAX_STRETCH_X = 0.10f
        const val MAX_STRETCH_Y = 0.28f
        val JellySpring get() = motionSpring<Float>(dampingRatio = 0.72f, stiffness = 520f)
    }
}

@Composable
fun rememberCompactJellyState() = remember { CompactJellyState() }

private fun rubber(distance: Float, range: Float, max: Float) = max * (1f - exp(-abs(distance) / range))

fun Modifier.compactJelly(state: CompactJellyState, rangePx: Float): Modifier = graphicsLayer {
    val movement = IslandMotion.style.contentMovement
    val press = 1f + CompactJellyState.PRESS_SCALE * state.press.value * movement
    val sx = state.stretchX.value
    val sy = state.stretchY.value.coerceAtLeast(0f)
    scaleX = press * (1f + rubber(sx, rangePx, CompactJellyState.MAX_STRETCH_X) * movement)
    scaleY = press * (1f + rubber(sy, rangePx, CompactJellyState.MAX_STRETCH_Y) * movement)
    val pull = (abs(sx) / rangePx).coerceIn(0f, 1f)
    transformOrigin = TransformOrigin(0.5f - 0.5f * sign(sx) * pull, 0f)
}

suspend fun PointerInputScope.detectCompactGestures(
    gestures: () -> CompactGestures,
    jelly: CompactJellyState,
    scope: CoroutineScope,
    context: Context,
    isBlocked: () -> Boolean,
    isolatedPreview: Boolean = false,
    cameraDirection: (startX: Float) -> Float = { 0f },
    onDismissDrag: (pulled: Float) -> Boolean = { false },
    onDismissRelease: (commit: Boolean, velocity: Float) -> Unit = { _, _ -> },
) {
    val commitThreshold = 56.dp.toPx()
    val slideStep = 18.dp.toPx()
    val tickStep = 12.dp.toPx()
    val brightnessRange = 240.dp.toPx()
    var lastBrightnessPercent = -1
    val tracker = VelocityTracker()
    var config: CompactGestures = CompactGestures.None
    var mode = SlideMode.None
    var horizontal: Boolean? = null
    var dx = 0f
    var dy = 0f
    var lastStepX = 0f
    var lastTick = 0f
    var crossed = false
    var startX = 0f
    var towardCamera = 0f
    var stretchBase = 0f

    fun reset() {
        horizontal = null
        dx = 0f
        dy = 0f
        lastStepX = 0f
        lastTick = 0f
        crossed = false
        towardCamera = 0f
    }

    detectDragGestures(
        onDragStart = { start ->
            reset()
            tracker.resetTracking()
            startX = start.x
            config = gestures()
            mode = config.slideMode
        },
        onDrag = { change, amount ->
            if (isBlocked()) return@detectDragGestures
            change.consume()
            dx += amount.x
            dy += amount.y
            tracker.addPosition(change.uptimeMillis, Offset(dx, dy))
            val isHorizontal = horizontal ?: isHorizontalGesture(dx, dy).also {
                horizontal = it
                val direction = cameraDirection(startX)
                if (it && dx * direction > 0f) {
                    towardCamera = direction
                } else {
                    stretchBase = if (it) jelly.stretchX.value else jelly.stretchY.value
                    jelly.clearFeedback?.cancel()
                    config.slideBegin()
                    lastBrightnessPercent = config.levelPercent()
                    if (!isolatedPreview) publish(config, mode, 0f, armed = false)
                }
            }

            if (towardCamera != 0f) {
                val now = onDismissDrag((dx * towardCamera).coerceAtLeast(0f))
                if (now != crossed) {
                    crossed = now
                    if (now) IslandHaptics.thresholdReached(context) else IslandHaptics.thresholdLeft(context)
                }
            } else if (isHorizontal) {
                jelly.stretchX.snapTo(stretchBase + dx * stretchGain(mode))
                when (mode) {
                    SlideMode.Brightness -> {
                        val percent = config.slideTo(dx, brightnessRange)
                        if (percent != lastBrightnessPercent) {
                            if (percent / 5 != lastBrightnessPercent / 5) IslandHaptics.sliderStep(context)
                            lastBrightnessPercent = percent
                            if (!isolatedPreview) publish(config, mode, dx, armed = false)
                        }
                    }
                    SlideMode.Volume -> if (abs(dx - lastStepX) >= slideStep) {
                        config.slideStep(forward = dx > lastStepX)
                        lastStepX = dx
                        IslandHaptics.sliderStep(context)
                        if (!isolatedPreview) publish(config, mode, dx, armed = false)
                    }
                    SlideMode.SoundMode, SlideMode.Track -> {
                        val now = abs(dx) >= commitThreshold
                        if (!isolatedPreview) publish(config, mode, dx, armed = now)
                        if (now != crossed) {
                            crossed = now
                            if (now) IslandHaptics.thresholdReached(context) else IslandHaptics.thresholdLeft(context)
                        } else if (!now && abs(abs(dx) - lastTick) >= tickStep) {
                            lastTick = abs(dx)
                            IslandHaptics.dragStep(context)
                        }
                    }
                    SlideMode.None -> {}
                }
            } else {
                jelly.stretchY.snapTo((stretchBase + dy * PASSIVE_STRETCH).coerceAtLeast(0f))
            }
        },
        onDragEnd = {
            val v = tracker.calculateVelocity()
            if (towardCamera != 0f) {
                val blocked = isBlocked()
                onDismissRelease(!blocked && crossed, if (blocked) 0f else v.x * towardCamera)
                reset()
                return@detectDragGestures
            }
            if (!isBlocked() && crossed && horizontal == true && isCompactSlideCommit(mode, dx, commitThreshold)) {
                IslandHaptics.commit(context)
                config.slideCommit(dx)
                if (!isolatedPreview) publish(config, mode, dx, armed = mode == SlideMode.Track)
            }
            val settled = mode
            if (!isolatedPreview) {
                jelly.clearFeedback = scope.launch {
                    if (settled != SlideMode.None) delay(FEEDBACK_LINGER_MS)
                    IslandSlideFeedback.publish(null)
                }
            }
            // Transfer momentum only along the captured axis, in stretch units.
            val vx = if (horizontal == true) v.x * stretchGain(mode) else 0f
            val vy = if (horizontal == false && jelly.stretchY.value > 0f) v.y * PASSIVE_STRETCH else 0f
            scope.launch { jelly.releaseStretch(vx, vy) }
            reset()
        },
        onDragCancel = {
            if (towardCamera != 0f) onDismissRelease(false, 0f)
            if (!isolatedPreview) IslandSlideFeedback.publish(null)
            scope.launch { jelly.releaseStretch(0f, 0f) }
            reset()
        },
    )
}

private const val PASSIVE_STRETCH = 0.35f
private fun stretchGain(mode: SlideMode) = if (mode == SlideMode.None) PASSIVE_STRETCH else 1f

private const val FEEDBACK_LINGER_MS = 700L

private fun publish(config: CompactGestures, mode: SlideMode, dx: Float, armed: Boolean) {
    IslandSlideFeedback.publish(compactSlideFeedback(mode, dx, armed, config))
}
