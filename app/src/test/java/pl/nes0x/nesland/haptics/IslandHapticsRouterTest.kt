package pl.nes0x.nesland.haptics

import android.content.ContextWrapper
import com.sameerasw.essentials.island.ui.IslandHapticCue
import com.sameerasw.essentials.island.ui.IslandHapticHandler
import com.sameerasw.essentials.island.ui.IslandHapticRouter
import com.sameerasw.essentials.island.ui.IslandHaptics
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class IslandHapticsRouterTest {
    private data class Call(
        val cue: IslandHapticCue,
        val target: IslandHapticTarget,
        val override: IslandHapticOverride?,
        val intensity: Float,
        val durationMs: Long,
    )

    private val context = ContextWrapper(null)
    private val calls = mutableListOf<Call>()
    private val previous = IslandHapticRouter.handler

    @Before
    fun installRecorder() {
        IslandHapticRouter.handler = IslandHapticHandler { _, cue, target, override, intensity, durationMs ->
            calls += Call(cue, target, override, intensity, durationMs)
        }
    }

    @After
    fun restoreRouter() {
        IslandHapticRouter.handler = previous
    }

    @Test
    fun `pill and surface cues route to their default targets`() {
        IslandHaptics.tap(context)
        IslandHaptics.wiggle(context)
        IslandHaptics.expand(context)
        IslandHaptics.collapse(context)
        assertEquals(
            listOf(IslandHapticTarget.PILL, IslandHapticTarget.PILL, IslandHapticTarget.ISLAND_SURFACE, IslandHapticTarget.ISLAND_SURFACE),
            calls.map { it.target },
        )
        assertEquals(listOf(IslandHapticCue.TAP, IslandHapticCue.WIGGLE, IslandHapticCue.EXPAND, IslandHapticCue.COLLAPSE), calls.map { it.cue })
    }

    @Test
    fun `button, hold, threshold, notification and gesture cues keep their targets`() {
        IslandHaptics.button(context)
        IslandHaptics.longPress(context)
        IslandHaptics.thresholdReached(context)
        IslandHaptics.shadeMerge(context)
        IslandHaptics.dragStep(context)
        IslandHaptics.commit(context)
        assertEquals(
            listOf(
                IslandHapticTarget.BUTTON,
                IslandHapticTarget.HOLD,
                IslandHapticTarget.THRESHOLD,
                IslandHapticTarget.NOTIFICATION,
                IslandHapticTarget.GESTURE,
                IslandHapticTarget.GESTURE,
            ),
            calls.map { it.target },
        )
        assertEquals(
            listOf(
                IslandHapticType.CLICK,
                IslandHapticType.STRONG,
                IslandHapticType.STRONG,
                IslandHapticType.SUBTLE,
                IslandHapticType.TICK,
                IslandHapticType.DOUBLE,
            ),
            calls.map { it.cue.defaultType },
        )
    }

    @Test
    fun `card override and explicit target reach the router unchanged`() {
        val override = IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.STRONG, 0.35f)
        IslandHaptics.button(context, target = IslandHapticTarget.BUTTON, override = override)
        assertEquals(IslandHapticTarget.BUTTON, calls.single().target)
        assertEquals(override, calls.single().override)
        assertEquals(IslandHapticCue.BUTTON, calls.single().cue)
    }

    @Test
    fun `line tap and switch tap use their element targets`() {
        val line = IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.TICK, 0.4f)
        IslandHaptics.tap(context, target = IslandHapticTarget.LINE, override = line)
        IslandHaptics.tap(context, target = IslandHapticTarget.SWITCH, override = null)
        assertEquals(IslandHapticTarget.LINE, calls[0].target)
        assertEquals(line, calls[0].override)
        assertEquals(IslandHapticTarget.SWITCH, calls[1].target)
        assertNull(calls[1].override)
    }

    @Test
    fun `settings test preview routes through the shared router`() {
        IslandHaptics.test(context, IslandHapticTarget.CARD, IslandHapticOverride(IslandHapticOverrideMode.DISABLED))
        assertEquals(IslandHapticCue.TEST, calls.single().cue)
        assertEquals(IslandHapticTarget.CARD, calls.single().target)
        assertEquals(1f, calls.single().intensity, 0.0001f)
    }

    @Test
    fun `stop cues do not need target context and remain routed`() {
        IslandHaptics.swipeRumbleStop(context)
        IslandHaptics.holdRumbleStop(context)
        assertEquals(listOf(IslandHapticCue.SWIPE_RUMBLE_STOP, IslandHapticCue.HOLD_RUMBLE_STOP), calls.map { it.cue })
    }
}
