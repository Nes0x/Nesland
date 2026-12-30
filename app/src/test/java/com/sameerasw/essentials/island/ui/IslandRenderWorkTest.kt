package com.sameerasw.essentials.island.ui

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.geometry.Rect
import com.sameerasw.essentials.island.model.IslandBeat
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandRenderWorkTest {
    @Test fun staticGlowDoesNotRequestFramesWithoutLightsOrAPlaybackClock() {
        val beat = IslandBeat(500f, 0f)
        assertFalse(needsMovingGlowFrames(null, { 10L }, false))
        assertFalse(needsMovingGlowFrames(beat, null, false))
        assertTrue(needsMovingGlowFrames(beat, { 10L }, false))
        assertTrue(needsMovingGlowFrames(null, null, true))
    }

    @Test fun separatedSlotsSkipFramesAndPresenceCallbacksUntilFirstContact() {
        val clock = BroadcastFrameClock()
        runBlocking(clock) {
            val field = LiquidField()
            val loop = launch(start = CoroutineStart.UNDISPATCHED) { field.run() }
            try {
                var reads = 0
                var requests = 0
                val shell = LiquidBond("shell", presence = { reads++; 1f })
                val bubble = LiquidBond("bubble", presence = { reads++; 1f })
                field.report(Rect(0f, 0f, 50f, 20f), shell)
                yield()
                assertFalse(clock.hasAwaiters)
                repeat(144) { frame ->
                    val x = 70f + frame
                    field.report(Rect(x, 0f, x + 20f, 20f), bubble)
                    yield()
                    if (clock.hasAwaiters) requests++
                    clock.sendFrame(frame * 6_944_444L)
                    yield()
                }
                assertEquals(0, reads)
                assertEquals("Frame requests for separated slots", 0, requests)
                assertFalse(clock.hasAwaiters)
                field.report(Rect(50f, 0f, 70f, 20f), bubble)
                yield()
                assertTrue(clock.hasAwaiters)
                clock.sendFrame(1_000_000_000L)
                yield()
                assertTrue(reads > 0)
                assertTrue(clock.hasAwaiters)
            } finally {
                loop.cancelAndJoin()
            }
        }
    }

    @Test fun settledBridgeIgnoresUnrelatedMotionButStillTearsAndReconnects() {
        val clock = BroadcastFrameClock()
        runBlocking(clock) {
            val field = LiquidField().apply { reach = 20f }
            val loop = launch(start = CoroutineStart.UNDISPATCHED) { field.run() }
            var time = 0L
            suspend fun settle() {
                yield()
                assertTrue(clock.hasAwaiters)
                repeat(180) {
                    if (!clock.hasAwaiters) return
                    time += 16_666_667L
                    clock.sendFrame(time)
                    yield()
                }
                assertFalse("Bridge did not settle", clock.hasAwaiters)
            }
            try {
                val shell = LiquidBond("shell")
                val bubble = LiquidBond("bubble")
                val other = LiquidBond("other")
                val touching = Rect(49f, 0f, 69f, 20f)
                field.report(Rect(0f, 0f, 50f, 20f), shell)
                field.report(touching, bubble)
                settle()
                field.report(Rect(90f, 0f, 110f, 20f), other)
                field.report(Rect(95f, 0f, 115f, 20f), other)
                yield()
                assertFalse(clock.hasAwaiters)
                field.remove(other)
                yield()
                assertFalse(clock.hasAwaiters)
                field.report(Rect(55f, 0f, 75f, 20f), bubble)
                settle()
                field.report(Rect(54f, 0f, 74f, 20f), bubble)
                yield()
                assertFalse(clock.hasAwaiters)
                field.report(touching, bubble)
                settle()
            } finally {
                loop.cancelAndJoin()
            }
        }
    }

    @Test fun disposingAnOutgoingLayerCannotRemoveTheReplacementWithTheSameKey() {
        val clock = BroadcastFrameClock()
        runBlocking(clock) {
            val field = LiquidField()
            val loop = launch(start = CoroutineStart.UNDISPATCHED) { field.run() }
            try {
                var reads = 0
                val old = LiquidBond("bubble")
                val replacement = LiquidBond("bubble", presence = { reads++; 1f })
                val bounds = Rect(0f, 0f, 24f, 24f)
                field.report(bounds, old)
                field.report(bounds, replacement)
                field.remove(old)
                field.report(bounds, LiquidBond("shell"))
                yield()
                clock.sendFrame(0)
                yield()
                assertTrue(reads > 0)
                field.remove(replacement)
                repeat(3) { clock.sendFrame((it + 1) * 16_666_667L); yield() }
                assertFalse(clock.hasAwaiters)
            } finally {
                loop.cancelAndJoin()
            }
        }
    }
}
