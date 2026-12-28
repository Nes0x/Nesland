package pl.nes0x.nesland.ui.shell

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.nes0x.nesland.ui.design.NeslandTokens

class NeslandDockSpecTest {
    @Test
    fun `dock uses wider twenty four dp side margins`() {
        assertEquals(24.dp, NeslandTokens.DockSideMargin)
        assertTrue(NeslandTokens.DockSideMargin > NeslandTokens.ScreenPadding)
    }

    @Test
    fun `dock corners are heavily rounded and match the card corners`() {
        assertEquals(24.dp, NeslandTokens.DockCorner)
        assertEquals(24.dp, NeslandTokens.CardCorner)
        assertTrue(NeslandTokens.DockCorner >= NeslandTokens.CardCorner)
    }

    @Test
    fun `dock bar fits inside the content bottom inset`() {
        assertTrue(NeslandTokens.DockContentInset > NeslandTokens.DockItemHeight)
        assertTrue(NeslandTokens.DockContentInset - NeslandTokens.DockItemHeight >= 40.dp)
    }

    @Test
    fun `dock height is tall enough for touch targets`() {
        assertTrue(NeslandTokens.DockItemHeight >= 56.dp)
        assertTrue(NeslandTokens.RowMinHeight >= 48.dp)
    }
}
