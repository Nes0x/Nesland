package pl.nes0x.nesland.integration.preview

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.Gesture

class PreviewInteractionTest {
    @Test fun callbackCollapseDoesNotOpenSurface() {
        val session = PreviewInteraction("item", mapOf("key" to "test", "expanded" to "true", "tap" to "callback+collapse"), false)
        val result = session.tap(session.initial(), PreviewTarget.PILL)
        assertEquals(PreviewStage.PILL, result.state.stage)
        assertEquals("tap", result.callbacks.single().gesture)
    }

    @Test fun defaultPillTapOpensItsExpandedSurface() {
        val session = PreviewInteraction("item", mapOf("expanded" to "true", "exp_title" to "Demo"), false)
        assertEquals(PreviewStage.EXPANDED, session.tap(session.initial(), PreviewTarget.PILL).state.stage)
    }

    @Test fun switchChangesLocalValueAndReportsCanonicalEvent() {
        val session = PreviewInteraction("option", mapOf("key" to "switch", "checked" to "false"), false)
        val result = session.tap(session.initial(), PreviewTarget.PILL)
        assertTrue(result.state.checked)
        assertEquals(PreviewFeedback("option", checked = true), result.state.feedback.single())
        assertEquals("option", result.callbacks.single().gesture)
        assertEquals("true", result.callbacks.single().value)
        val next = session.tap(result.state, PreviewTarget.PILL)
        assertFalse(next.state.checked)
        assertEquals("false", next.callbacks.single().value)
    }

    @Test fun untouchedOptionDoesNotInventDisplayTextFromTheInternalDefaultKey() {
        val session = PreviewInteraction("option", emptyMap(), false)
        val rendered = session.configurationFor(session.initial())
        assertFalse("key" in rendered)
        assertEquals("false", rendered["checked"])
    }

    @Test fun ignoredGesturesAndOpenAppAreSafeToPreview() {
        val ignore = PreviewInteraction("item", mapOf("tap" to "ignore"), false)
        assertTrue(ignore.tap(ignore.initial(), PreviewTarget.PILL).callbacks.isEmpty())
        val open = PreviewInteraction("item", mapOf("tap" to "open_app"), true)
        assertTrue(open.tap(open.initial(), PreviewTarget.PILL).callbacks.isEmpty())
        val blockedOpen = PreviewInteraction("item", mapOf("tap" to "open_app"), false)
        assertEquals("tap", blockedOpen.tap(blockedOpen.initial(), PreviewTarget.PILL).callbacks.single().gesture)
    }

    @Test fun surfaceTransitionsEmitLifecycleCallbacksOnlyOnce() {
        val session = PreviewInteraction("item", mapOf("expanded" to "true", "exp_title" to "Demo", "on_shown" to "callback"), false)
        val before = session.initial()
        val expanded = session.withSurfaceLifecycle(before, session.tap(before, PreviewTarget.PILL))
        assertEquals(PreviewStage.EXPANDED, expanded.state.stage)
        assertEquals("shown", expanded.callbacks.single().gesture)
        assertEquals(listOf("tap", "shown"), expanded.state.feedback.map { it.gesture })
        val repeated = session.withSurfaceLifecycle(expanded.state, session.control(expanded.state, "button", "callback", "button", "1"))
        assertEquals("button", repeated.callbacks.single().gesture)
    }
    @Test fun expiryIsIndependentOfTheOneDayExpandedTimeoutLimit() {
        val simulator = PreviewInteraction("item", mapOf("expire_s" to " 172800 "), false)
        assertEquals(172_800_000L, simulator.expireMs)
    }

    @Test fun expiryRemovesOnlySimulatedItem() {
        val session = PreviewInteraction("item", mapOf("on_expire" to "callback"), false)
        val result = session.lifecycle(session.initial(), CardEvent.EXPIRE)
        assertEquals(PreviewStage.REMOVED, result.state.stage)
        assertEquals("expire", result.callbacks.single().gesture)
    }
}
