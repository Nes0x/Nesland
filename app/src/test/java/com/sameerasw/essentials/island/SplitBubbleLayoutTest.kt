package com.sameerasw.essentials.island

import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.state.*
import org.junit.Assert.*
import org.junit.Test

class SplitBubbleLayoutTest {
    private val controller = IslandController(DelayScheduler { _, _ -> Cancellable {} }, publishGlobalItems = false)
    private val arrangement get() = controller.state.value.arrangement

    private fun bubbleItem(key: String, bubblePriority: Int, icons: Int, widthFactor: Float = 1f, cells: Int = icons) = IslandItem(
        key = key,
        priority = 10,
        placement = CompactPlacement.Dynamic,
        compact = listOf(CompactCell(key + ".icon") {}),
        compactVisible = false,
        sideBubble = SideBubble(
            priority = bubblePriority,
            onOpen = {},
            icons = List(icons) { StackIcon(key + it, widthFactor = widthFactor) {} },
            cells = cells,
        ),
    )

    private fun pinned(key: String, priority: Int) = IslandItem(
        key = key, priority = priority, placement = CompactPlacement.Pinned,
        compact = listOf(CompactCell(key) {}),
    )

    private fun notifications(count: Int) =
        controller.setItems("notifications", listOf(bubbleItem("notifications", SideBubblePriority.NOTIFICATION, count)))

    private fun splitWithFlashlight(vararg cells: String) {
        controller.secondaryBubbleEnabled = true
        controller.splitBubbles = true
        controller.expandedBubbles = true
        cells.forEachIndexed { index, key -> controller.setItems(key, listOf(pinned(key, index))) }
        controller.setItems("flashlight", listOf(bubbleItem("flashlight", SideBubblePriority.PROGRESS, 1, 2.3f, 3)))
        notifications(1)
    }

    private fun useRooms(left: Int, right: Int) {
        val fit = CompactWidthFit(left, right, cell = 72, spacing = 12, inset = 16, bubbleHeight = 108f, mirrored = true)
        controller.compactFits = { before, after, leftHub, rightHub, _ -> fit.measure(before, after, leftHub, rightHub) { 90 } }
    }

    @Test fun roomierSideKeepsCellsWhenActivityBubbleCrowdsOppositeSide() {
        useRooms(480, 300)
        splitWithFlashlight("time", "battery")
        notifications(2)
        assertEquals(setOf("time", "battery"), arrangement.visibleItems)
        assertEquals(setOf("time", "battery"), arrangement.before.toSet())
        assertTrue(arrangement.after.isEmpty())
    }

    @Test fun resizingSplitBubblesDoesNotSwapCells() {
        for (balance in listOf(true, false)) {
            for (cells in listOf(arrayOf("time"), arrayOf("time", "battery"))) {
                val fresh = SplitBubbleLayoutTest()
                fresh.controller.balanceCompact = balance
                fresh.splitWithFlashlight(*cells)
                val initial = fresh.arrangement
                for (count in listOf(2, 3, 4, 5, 2)) {
                    fresh.notifications(count)
                    assertEquals("balance=" + balance + " count=" + count, initial, fresh.arrangement)
                }
            }
        }
    }

    @Test fun sideStabilityYieldsToPhysicalRoomChanges() {
        useRooms(480, 480)
        splitWithFlashlight("time")
        assertEquals(listOf("time"), arrangement.before)
        useRooms(200, 480)
        controller.relayout()
        assertEquals(listOf("time"), arrangement.after)
    }
}
