package com.sameerasw.essentials.island

import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.model.SideBubble
import com.sameerasw.essentials.island.ui.islandOwnsShell
import com.sameerasw.essentials.island.state.Cancellable
import com.sameerasw.essentials.island.state.IslandController
import org.junit.Assert.*
import org.junit.Test

class IslandItemCompactInvariantTest {
    private fun item(
        compactVisible: Boolean,
        inlinePeek: Boolean = false,
        cells: List<CompactCell> = emptyList(),
        bubble: SideBubble? = null,
    ) = IslandItem(
        key = "test",
        priority = 30,
        placement = CompactPlacement.Dynamic,
        compact = cells,
        compactVisible = compactVisible,
        inlinePeek = inlinePeek,
        line = if (inlinePeek) LineContent({}, "Title", "Details") else null,
        sideBubble = bubble,
        expanded = ExpandedContent {},
    )

    @Test
    fun lostContentReleasesTheSlotEvenWhenTheOwnerKeyStaysTheSame() {
        val controller = IslandController({ _, _ -> Cancellable {} })
        val visible = item(true, cells = listOf(CompactCell("main") {}))
        val solo = item(true, cells = listOf(CompactCell("extra", soloOnly = true) {}))
        val blank = item(false, bubble = SideBubble(priority = 1, onOpen = {}))
        for (secondary in listOf(true, false)) {
            controller.secondaryBubbleEnabled = secondary
            for (empty in listOf(solo, blank)) {
                controller.setItems("test", listOf(visible))
                assertEquals(IslandStage.Compact, controller.state.value.stage)
                controller.setItems("test", listOf(empty))
                val state = controller.state.value
                assertTrue(state.arrangement.visibleItems.isEmpty())
                assertNull(state.sideBubble)
                assertEquals(IslandStage.Hidden, state.stage)
            }
        }
    }

    @Test
    fun removedInlinePeekCannotReturnWithTheNextPublication() {
        var cancelled = false
        val controller = IslandController({ _, _ -> Cancellable { cancelled = true } })
        val entry = item(true, inlinePeek = true, cells = listOf(CompactCell("original") {}))
        controller.setItems("test", listOf(entry))
        controller.peek(entry.key, 1000)
        controller.setItems("test", emptyList())
        assertTrue(cancelled)
        controller.setItems("test", listOf(entry))
        val layout = controller.state.value.arrangement
        assertEquals(listOf("original"), layout.before + layout.after)
    }

    @Test
    fun standaloneBubbleNeverCreatesASecondSurfaceDuringEntryOrExit() {
        val standalone = islandOwnsShell(IslandStage.Compact, bubbleOnly = true, feedback = false, previous = true)
        assertFalse(standalone)
        assertFalse(islandOwnsShell(IslandStage.Hidden, true, false, standalone))
        assertTrue(islandOwnsShell(IslandStage.Hidden, true, false, previous = true))
        assertTrue(islandOwnsShell(IslandStage.Compact, true, true, previous = false))
        assertTrue(islandOwnsShell(IslandStage.Line, true, false, previous = false))
    }

    @Test
    fun expandedOnlyItemCanBeCopiedAndOpenedWithoutAnyPhantomCompactCell() {
        val expandedOnly = item(compactVisible = false).withChip(true)
        assertTrue(expandedOnly.compact.isEmpty())
        assertFalse(expandedOnly.compactVisible)

        val controller = IslandController({ _, _ -> Cancellable {} })
        controller.chipsEnabled = true
        controller.setItems("test", listOf(expandedOnly))
        assertEquals(IslandStage.Hidden, controller.state.value.stage)
        assertTrue(controller.state.value.arrangement.visibleItems.isEmpty())
        assertNull(controller.state.value.sideBubble)

        controller.expand(expandedOnly.key, manual = true)
        assertEquals(IslandStage.Expanded, controller.state.value.stage)
        assertEquals(expandedOnly.key, controller.state.value.focused?.key)
    }

    @Test(expected = IllegalArgumentException::class)
    fun visibleCompactItemCannotHaveZeroCells() {
        item(compactVisible = true)
    }

    @Test(expected = IllegalArgumentException::class)
    fun inlinePeekRequiresItsOwnCompactContent() {
        item(compactVisible = false, inlinePeek = true)
    }

    @Test(expected = IllegalArgumentException::class)
    fun maximumCompactCellCountStillAppliesToHiddenItems() {
        item(compactVisible = false, cells = List(3) { CompactCell("cell.$it") {} })
    }
}
