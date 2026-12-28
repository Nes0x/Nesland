package com.sameerasw.essentials.island.remote

import androidx.compose.ui.graphics.Color
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.island.sdk.*
import org.junit.Assert.*
import org.junit.Test

class RemoteItemMapperTest {
    private val handler = object : RemoteItemHandler {
        override val priorityGroup = "test"
        override val chip = true
        override fun namespaced(rawKey: String) = "test:$rawKey"
        override fun invoke(action: IslandAction, itemKey: String, siblings: Set<String>) = false
        override fun surfaceSession(rawKey: String) = null
        override fun bindScope(rawKey: String, scope: IslandExpandedScope?) = Unit
        override fun reportedHeightPx(rawKey: String) = 0
        override fun snapshot(rawKey: String) = null
        override fun onLayout(spec: IslandLayoutSpec, density: Float, accent: Color) = Unit
    }

    private fun map(key: String, vararg cells: IslandCellPayload) = requireNotNull(RemoteItemMapper.map(
        IslandItemPayload(
            key = key, compact = cells.toList(), line = IslandLinePayload(start = "Details"),
            expanded = IslandExpandedPayload(heightDp = 240),
        ),
        emptyMap(), emptySet(), handler,
    ))

    @Test fun lostAssetsLeaveNoEmptyCellsAndKeepIndependentViews() {
        val item = map("a", IslandCellPayload(iconId = "missing"), IslandCellPayload(text = "  "))
        assertTrue(item.compact.isEmpty())
        assertFalse(item.compactVisible)
        assertEquals("Details", item.line?.start)
        assertNotNull(item.expanded)
    }

    @Test fun repeatedProviderKeysAndExplicitDotsKeepDistinctSlots() {
        val dot = IslandCellPayload(key = "cell", iconId = "missing", text = "•")
        val item = map("a", dot, dot)
        assertTrue(item.compactVisible)
        val keys = (item.compact + map("b", dot).compact).map { it.key }
        assertEquals(3, keys.distinct().size)
    }
}
