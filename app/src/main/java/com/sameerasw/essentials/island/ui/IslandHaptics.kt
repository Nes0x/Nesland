package com.sameerasw.essentials.island.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import pl.nes0x.nesland.haptics.IslandHapticEngine
import pl.nes0x.nesland.haptics.IslandHapticOverride
import pl.nes0x.nesland.haptics.IslandHapticTarget
import pl.nes0x.nesland.haptics.IslandHapticType

/** Logical vibration cues used by Island interactions. */
enum class IslandHapticCue(
    val defaultTarget: IslandHapticTarget,
    val defaultType: IslandHapticType,
) {
    TAP(IslandHapticTarget.PILL, IslandHapticType.CLICK),
    TOUCH_DOWN(IslandHapticTarget.GESTURE, IslandHapticType.SUBTLE),
    DRAG_STEP(IslandHapticTarget.GESTURE, IslandHapticType.TICK),
    PULL_STEP(IslandHapticTarget.THRESHOLD, IslandHapticType.TICK),
    THRESHOLD_REACHED(IslandHapticTarget.THRESHOLD, IslandHapticType.STRONG),
    THRESHOLD_LEFT(IslandHapticTarget.THRESHOLD, IslandHapticType.SUBTLE),
    LONG_PRESS_RAMP(IslandHapticTarget.HOLD, IslandHapticType.TICK),
    LONG_PRESS(IslandHapticTarget.HOLD, IslandHapticType.STRONG),
    COMMIT(IslandHapticTarget.GESTURE, IslandHapticType.DOUBLE),
    SWIPE_RUMBLE(IslandHapticTarget.GESTURE, IslandHapticType.RUMBLE),
    SWIPE_RUMBLE_STOP(IslandHapticTarget.GESTURE, IslandHapticType.RUMBLE),
    SWIPE_DETACH(IslandHapticTarget.GESTURE, IslandHapticType.DOUBLE),
    SHADE_MERGE(IslandHapticTarget.NOTIFICATION, IslandHapticType.SUBTLE),
    SWIPE_ATTACH(IslandHapticTarget.GESTURE, IslandHapticType.SUBTLE),
    WIGGLE(IslandHapticTarget.PILL, IslandHapticType.SUBTLE),
    BUTTON(IslandHapticTarget.BUTTON, IslandHapticType.CLICK),
    SCROLL_TICK(IslandHapticTarget.GESTURE, IslandHapticType.TICK),
    SLIDER_STEP(IslandHapticTarget.GESTURE, IslandHapticType.TICK),
    HOLD_RUMBLE_START(IslandHapticTarget.HOLD, IslandHapticType.RUMBLE),
    HOLD_RUMBLE_STOP(IslandHapticTarget.HOLD, IslandHapticType.RUMBLE),
    HOLD_TICK_RAMP_START(IslandHapticTarget.HOLD, IslandHapticType.RUMBLE),
    OPEN_CLICK(IslandHapticTarget.PILL, IslandHapticType.CLICK),
    EXPAND(IslandHapticTarget.ISLAND_SURFACE, IslandHapticType.TICK),
    COLLAPSE(IslandHapticTarget.ISLAND_SURFACE, IslandHapticType.TICK),
    TEST(IslandHapticTarget.PILL, IslandHapticType.CLICK),
}

/** Central hook for Island vibrations. [intensity] is 0..1 and [durationMs] is 0 when not timed. */
fun interface IslandHapticHandler {
    fun play(
        context: Context,
        cue: IslandHapticCue,
        target: IslandHapticTarget,
        override: IslandHapticOverride?,
        intensity: Float,
        durationMs: Long,
    )
}

object IslandHapticRouter {
    /** Null uses the built-in settings-aware engine. */
    @Volatile
    var handler: IslandHapticHandler? = null

    internal fun play(
        context: Context,
        cue: IslandHapticCue,
        target: IslandHapticTarget = cue.defaultTarget,
        override: IslandHapticOverride? = null,
        intensity: Float = 0f,
        durationMs: Long = 0L,
    ) {
        val active = handler ?: IslandHapticEngine
        active.play(context, cue, target, override, intensity, durationMs)
    }
}

object IslandHaptics {
    fun tap(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.TAP, target, override)

    fun touchDown(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.TOUCH_DOWN, target, override, 0.25f)

    fun dragStep(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.DRAG_STEP, target, override, 0.20f)

    fun pullStep(context: Context, fraction: Float, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.PULL_STEP, target, override, 0.22f + 0.5f * fraction)

    fun thresholdReached(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.THRESHOLD_REACHED, target, override, 0.85f)

    fun thresholdLeft(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.THRESHOLD_LEFT, target, override, 0.12f)

    fun longPressRamp(context: Context, step: Int, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.LONG_PRESS_RAMP, target, override, RAMP[step.coerceIn(0, RAMP.lastIndex)])

    fun longPress(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.LONG_PRESS, target, override, 0.9f)

    fun commit(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.COMMIT, target, override, 0.9f)

    fun swipeRumble(context: Context, pressure: Float, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.SWIPE_RUMBLE, target, override, 0.04f + 0.44f * pressure * pressure, 160L)

    fun swipeRumbleStop(context: Context) = dispatch(context, IslandHapticCue.SWIPE_RUMBLE_STOP, null, null)

    fun swipeDetach(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.SWIPE_DETACH, target, override, 0.85f)

    fun shadeMerge(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.SHADE_MERGE, target, override, 0.3f)

    fun swipeAttach(context: Context) = dispatch(context, IslandHapticCue.SWIPE_ATTACH, null, null, 0.3f)

    fun wiggle(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.WIGGLE, target, override, 0.15f)

    fun button(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.BUTTON, target, override, 0.5f)

    fun scrollTick(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.SCROLL_TICK, target, override, 0.55f)

    fun sliderStep(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.SLIDER_STEP, target, override, 0.2f)

    fun holdRumbleStart(context: Context, durationMs: Long, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.HOLD_RUMBLE_START, target, override, 1f, durationMs)

    fun holdRumbleStop(context: Context) = dispatch(context, IslandHapticCue.HOLD_RUMBLE_STOP, null, null)

    fun holdTickRampStart(context: Context, durationMs: Long, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.HOLD_TICK_RAMP_START, target, override, 1f, durationMs)

    fun openClick(context: Context, target: IslandHapticTarget? = null, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.OPEN_CLICK, target, override, 0.8f)

    fun expand(context: Context, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.EXPAND, null, override, 0.55f)

    fun collapse(context: Context, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.COLLAPSE, null, override, 0.4f)

    fun test(context: Context, target: IslandHapticTarget, override: IslandHapticOverride? = null) =
        dispatch(context, IslandHapticCue.TEST, target, override, 1f)

    private val RAMP = floatArrayOf(0.18f, 0.42f, 0.70f)
    val RAMP_DELAYS_MS = longArrayOf(110L, 100L, 90L)

    private fun dispatch(
        context: Context,
        cue: IslandHapticCue,
        target: IslandHapticTarget?,
        override: IslandHapticOverride?,
        intensity: Float = 0f,
        durationMs: Long = 0L,
    ) {
        IslandHapticRouter.play(
            context = context,
            cue = cue,
            target = target ?: cue.defaultTarget,
            override = override,
            intensity = intensity,
            durationMs = durationMs,
        )
    }
}

@Composable
internal fun ScrollTickHaptics(
    state: Any,
    position: () -> Int,
    scrolling: () -> Boolean,
) {
    val context = LocalContext.current
    LaunchedEffect(state) {
        var last = position()
        snapshotFlow(position).collect {
            if (it != last) {
                last = it
                if (scrolling()) IslandHaptics.scrollTick(context)
            }
        }
    }
}
