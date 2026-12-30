package pl.nes0x.nesland.integration.preview

import com.sameerasw.essentials.island.remote.briefWideHeight
import com.sameerasw.essentials.island.remote.wideHeight
import com.sameerasw.essentials.island.remote.withSourceShape
import org.junit.Assert.*
import org.junit.Test
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.configuration.NativeImageSize
import pl.nes0x.nesland.integration.host.CardBriefMapper
import pl.nes0x.nesland.integration.host.IslandEntryActionHandler

class NativeBriefImageSizeTest {
    private val handler = IslandEntryActionHandler { _, _, _, _, _, _ -> }

    @Test fun nativeSizeSurvivesSourceShapeAndUsesTheSamePreviewGeometry() {
        val fields = mapOf("title" to "Desk", NativeImageSize.BRIEF_FIELD to "extra_large")
        val mapped = CardBriefMapper.remoteCard(fields, handler, false).withSourceShape("square")
        assertEquals("square", mapped.payload.shape)
        assertSame(NativeImageSize.EXTRA_LARGE, mapped.imageSize)
        assertEquals(briefWideHeight(mapped.imageSize, false), mapped.wideHeight)
        assertTrue(mapped.wideHeight > 64.dp)
    }

    @Test fun customWideCardGrowsButExistingDefaultKeepsItsHeight() {
        val defaults = CardBriefMapper.remoteCard(mapOf("title" to "Desk"), handler, false)
        assertSame(NativeImageSize.STANDARD, defaults.imageSize)
        assertEquals(64.dp, defaults.wideHeight)
        val custom = CardBriefMapper.remoteCard(
            mapOf("title" to "Desk", "draws_content" to "true", NativeImageSize.BRIEF_FIELD to "large"), handler, false,
        )
        assertEquals(128.dp, custom.wideHeight)
        assertEquals(64.dp, briefWideHeight(NativeImageSize.STANDARD, true))
        assertEquals(192.dp, briefWideHeight(NativeImageSize.EXTRA_LARGE, true))
    }
}
