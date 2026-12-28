package pl.nes0x.nesland.ui.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeslandTabTest {
    @Test
    fun `dock order matches roadmap`() {
        assertEquals(
            listOf(
                NeslandTab.ISLAND,
                NeslandTab.BUILDER,
                NeslandTab.INTEGRATIONS,
                NeslandTab.TOOLS,
                NeslandTab.SETTINGS,
            ),
            NeslandTab.entries.toList(),
        )
    }

    @Test
    fun `restore falls back to island for unknown values`() {
        assertEquals(NeslandTab.ISLAND, NeslandTab.restore(null))
        assertEquals(NeslandTab.ISLAND, NeslandTab.restore(""))
        assertEquals(NeslandTab.ISLAND, NeslandTab.restore("OLD_TAB"))
        NeslandTab.entries.forEach { tab ->
            assertEquals(tab, NeslandTab.restore(tab.name))
        }
    }

    @Test
    fun `each tab has a unique icon and label`() {
        assertEquals(5, NeslandTab.entries.map { it.icon }.toSet().size)
        assertEquals(5, NeslandTab.entries.map { it.label }.toSet().size)
        assertTrue(NeslandTab.entries.none { it.icon == 0 || it.label == 0 })
        assertNotEquals(NeslandTab.BUILDER, NeslandTab.TOOLS)
    }

    @Test
    fun `indexOf follows dock positions`() {
        NeslandTab.entries.forEachIndexed { index, tab ->
            assertEquals(index, NeslandTab.indexOf(tab))
        }
    }

    @Test
    fun swipeOrderFollowsVisibleBrowsingTabs() {
        fun next(tab: NeslandTab, tools: Boolean = false) = NeslandTab.swipeNeighbor(tab, tools, true)
        fun previous(tab: NeslandTab, tools: Boolean = false) = NeslandTab.swipeNeighbor(tab, tools, false)
        assertEquals(NeslandTab.INTEGRATIONS, next(NeslandTab.ISLAND))
        assertEquals(NeslandTab.SETTINGS, next(NeslandTab.INTEGRATIONS))
        assertEquals(NeslandTab.TOOLS, next(NeslandTab.INTEGRATIONS, true))
        assertEquals(NeslandTab.INTEGRATIONS, previous(NeslandTab.SETTINGS))
        assertEquals(NeslandTab.TOOLS, previous(NeslandTab.SETTINGS, true))
        assertEquals(null, previous(NeslandTab.ISLAND))
        assertEquals(null, next(NeslandTab.SETTINGS))
        assertEquals(null, next(NeslandTab.BUILDER))
        assertEquals(null, next(NeslandTab.TOOLS))
    }
}
