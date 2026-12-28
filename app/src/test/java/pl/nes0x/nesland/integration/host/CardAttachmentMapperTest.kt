package pl.nes0x.nesland.integration.host

import com.sameerasw.essentials.island.model.IslandAttachments
import com.sameerasw.essentials.island.model.IslandBeat
import com.sameerasw.island.sdk.IslandAnchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class CardAttachmentMapperTest {
    private val handler = IslandEntryActionHandler { _, _, _, _, _, _ -> }

    @Test
    fun mapsMediaAnchorTrackAndBeat() {
        val mapped = CardAttachmentMapper.map(
            mapOf(
                "key" to "visual",
                "kind" to "attach",
                "match_title" to "  Track title  ",
                "beat_ms" to "500",
                "beat_offset_ms" to "25",
                "moving_lights" to "false",
            ),
            handler,
        )
        assertEquals("$CARD_SOURCE_PACKAGE:visual", mapped.key)
        assertEquals(IslandAnchor.MEDIA, mapped.anchor)
        assertEquals(IslandBeat(500f, 25f), mapped.beat)
        assertFalse(mapped.movingLights)
        val all = mapOf(CARD_SOURCE_PACKAGE to listOf(mapped))
        assertSame(mapped, IslandAttachments.resolve(all, IslandAnchor.MEDIA, "track title"))
        assertNull(IslandAttachments.resolve(all, IslandAnchor.MEDIA, "another title"))
    }

    @Test
    fun exactMatchPrecedesBlankFallback() {
        val fallback = CardAttachmentMapper.map(mapOf("key" to "all", "kind" to "attach", "match_title" to " "), handler)
        val exact = CardAttachmentMapper.map(mapOf("key" to "exact", "kind" to "attach", "match_title" to "song"), handler)
        val all = mapOf(CARD_SOURCE_PACKAGE to listOf(fallback, exact))
        assertNull(fallback.matchTitle)
        assertSame(exact, IslandAttachments.resolve(all, IslandAnchor.MEDIA, "SONG"))
        assertSame(fallback, IslandAttachments.resolve(all, IslandAnchor.MEDIA, "other"))
    }
}
