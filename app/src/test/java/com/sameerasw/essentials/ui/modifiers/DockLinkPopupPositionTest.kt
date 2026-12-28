package com.sameerasw.essentials.ui.modifiers

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class DockLinkPopupPositionTest {
    @Test
    fun centersAboveTabWithSmallGap() {
        assertEquals(IntOffset(100, 692), dockLinkPopupPosition(
            IntRect(140, 750, 220, 800), IntSize(400, 850), IntSize(160, 50), 8,
        ))
    }

    @Test
    fun clampsPopupAtBothScreenEdges() {
        val window = IntSize(400, 850)
        val popup = IntSize(160, 50)
        assertEquals(8, dockLinkPopupPosition(IntRect(8, 750, 64, 800), window, popup, 8).x)
        assertEquals(232, dockLinkPopupPosition(IntRect(336, 750, 392, 800), window, popup, 8).x)
    }
}
