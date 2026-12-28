package pl.nes0x.nesland.integration.host

import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.state.Cancellable
import com.sameerasw.essentials.island.state.IslandController
import org.junit.Assert.*
import org.junit.Test

class CompactItemCellsTest {
    private val handler = IslandEntryActionHandler { _, _, _, _, _, _ -> }

    @Test
    fun textOnlyPillDoesNotReserveAnEmptyIconSlotBeforeEitherTextCell() {
        val fields = mapOf("key" to "test", "text" to "A", "text2" to "B", "line_visible" to "false")
        val item = CardItemMapper.item(fields, handler, false)!!
        assertTrue(item.compactVisible)
        assertEquals(listOf("test:test.text", "test:test.text2"), item.compact.map { it.key })
    }

    @Test
    fun emptyCompactDoesNotBecomeAChipOrActivityBubbleButLineSurvives() {
        val item = CardItemMapper.item(
            mapOf(
                "key" to "blank",
                "line_visible" to "true",
                "line_start" to "Details",
                "nesland_capsule" to "on",
                "nesland_bubble" to "on",
            ),
            handler,
            false,
        )!!
        assertTrue(item.compact.isEmpty())
        assertFalse(item.compactVisible)
        assertEquals("Details", item.line?.start)

        val controller = IslandController({ _, _ -> Cancellable {} })
        controller.chipsEnabled = true
        controller.secondaryBubbleEnabled = true
        controller.setItems(CARD_PLUGIN_ID, listOf(item))
        val state = controller.state.value
        assertTrue(state.arrangement.visibleItems.isEmpty())
        assertNull(state.sideBubble)
        assertEquals(IslandStage.Hidden, state.stage)
        controller.peek(item.key, 1000L)
        assertEquals(IslandStage.Line, controller.state.value.stage)
        assertEquals("Details", controller.state.value.focused?.line?.start)
    }
}
