package com.sameerasw.essentials.island

import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPresentationAction
import com.sameerasw.essentials.island.model.IslandPresentationCommand
import com.sameerasw.essentials.island.model.IslandPresentationResult
import com.sameerasw.essentials.island.model.IslandPresentationSources
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.state.Cancellable
import com.sameerasw.essentials.island.state.DelayScheduler
import com.sameerasw.essentials.island.state.IslandController
import org.junit.Assert.*
import org.junit.Test

class IslandPresentationCommandTest {
    private val controller = IslandController(DelayScheduler { _, _ -> Cancellable {} }, publishGlobalItems = false)
    private var destructiveCalls = 0

    private fun item(key: String, group: String? = null, content: String? = null, expanded: Boolean = true) = IslandItem(
        key = key, priority = 10, placement = CompactPlacement.Dynamic,
        compact = listOf(CompactCell(key) {}), line = LineContent(icon = {}, start = "a", end = "b"),
        expanded = if (expanded) ExpandedContent {} else null,
        priorityGroup = group, contentId = content,
        dismissible = true, onDismiss = { destructiveCalls++ },
        onClearAll = { destructiveCalls++ },
    )

    private fun apply(action: IslandPresentationAction, target: String) =
        controller.applyPresentationCommand(IslandPresentationCommand(action, target))

    @Test fun hideAllIsExplicitAndNeverDeletesOrInvokesSourceCallbacks() {
        controller.setItems("notifications", listOf(item("message", content = "one")))
        controller.setItems("media", listOf(item("song")))
        controller.setItems(IslandPriorityEntries.NATIVE_ITEMS, listOf(item("own")))
        controller.setItems("provider", listOf(item("external", group = "notifications")))
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.HIDE, IslandPresentationSources.ALL_BUILT_IN))
        assertEquals(setOf("own", "external"), controller.state.value.items.keys)
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.HIDE, IslandPresentationSources.ALL_ELEMENTS))
        assertEquals(setOf("external"), controller.state.value.items.keys)
        assertEquals(0, destructiveCalls)
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.RESTORE, IslandPresentationSources.ALL_ELEMENTS))
        assertEquals(setOf("message", "song", "own", "external"), controller.state.value.items.keys)
        assertEquals(0, destructiveCalls)
    }

    @Test fun sourceSpecificHideDoesNotHideAnotherSourceAndNewContentCanAppear() {
        controller.setItems("time_battery", listOf(item("clock", "time"), item("charge", "battery")))
        controller.setItems("notifications", listOf(item("notification", content = "first")))
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.HIDE, "time"))
        assertEquals(setOf("charge", "notification"), controller.state.value.items.keys)
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.HIDE, "notifications"))
        controller.setItems("notifications", listOf(item("notification", content = "first")))
        assertFalse("notification" in controller.state.value.items)
        controller.setItems("notifications", listOf(item("notification", content = "second")))
        assertTrue("notification" in controller.state.value.items)
        controller.setItems("time_battery", emptyList())
        controller.setItems("time_battery", listOf(item("clock", "time")))
        assertTrue("clock" in controller.state.value.items)
        assertEquals(0, destructiveCalls)
    }

    @Test fun presentationCommandsRespectCapabilityAndCurrentFocus() {
        controller.setItems("media", listOf(item("audio")))
        controller.setItems("notifications", listOf(item("message")))
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.EXPAND, "media"))
        assertEquals(IslandStage.Expanded, controller.state.value.stage)
        assertEquals("audio", controller.state.value.focusedKey)
        assertEquals(IslandPresentationResult.MISSING, apply(IslandPresentationAction.COLLAPSE, "notifications"))
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.COLLAPSE, "media"))
        assertEquals(IslandStage.Compact, controller.state.value.stage)
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.PEEK, "notifications"))
        assertEquals("message", controller.state.value.focusedKey)
        assertEquals(IslandPresentationResult.APPLIED, apply(IslandPresentationAction.HIDE, "notifications"))
        assertNull(controller.state.value.focusedKey)
        controller.setSuppressed(true)
        assertEquals(IslandPresentationResult.BLOCKED, apply(IslandPresentationAction.HIDE, "media"))
        assertEquals(0, destructiveCalls)
    }

    @Test fun knownUnsupportedTargetsAreNotAccepted() {
        assertFalse(IslandPresentationSources.supports("time", IslandPresentationAction.EXPAND))
        assertFalse(IslandPresentationSources.supports("live_updates", IslandPresentationAction.PEEK))
        assertFalse(IslandPresentationSources.supports(IslandPresentationSources.ALL_ELEMENTS, IslandPresentationAction.EXPAND))
        assertFalse(IslandPresentationSources.supports("provider:foreign", IslandPresentationAction.HIDE))
        assertTrue(IslandPresentationSources.supports("calls", IslandPresentationAction.EXPAND))
        assertTrue(IslandPresentationSources.matches("calls", "call", null))
        assertTrue(IslandPresentationSources.matches("live_updates", "progress", null))
        assertFalse(IslandPresentationSources.matches("calls", "provider", "calls"))
    }
}