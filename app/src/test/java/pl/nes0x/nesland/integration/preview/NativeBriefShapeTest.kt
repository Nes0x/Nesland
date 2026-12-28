package pl.nes0x.nesland.integration.preview

import com.sameerasw.essentials.island.remote.BriefCardShapePolicy
import com.sameerasw.essentials.island.remote.withSourceShape
import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.nesland.integration.host.CardBriefMapper
import pl.nes0x.nesland.integration.host.IslandEntryActionHandler

class NativeBriefShapeTest {
    private val handler = IslandEntryActionHandler { _, _, _, _, _, _ -> }

    @Test
    fun explicitShapeWinsOverOppositeSourceSettingInAllNativePaths() {
        for ((shape, inherited) in listOf("square" to "wide", "wide" to "square")) {
            val configuration = mapOf("shape" to shape, "title" to "Desk")
            assertEquals(shape, nativeBriefPreviewShape(configuration, inherited))
            val mapped = CardBriefMapper.remoteCard(configuration, handler, false).withSourceShape(inherited)
            assertEquals(shape, mapped.payload.shape)
            assertTrue(mapped.shapePolicy.preserveSingleSquare)
        }
    }

    @Test
    fun defaultAndUnresolvedVariablesInheritWithoutChangingTheWireField() {
        listOf("", "default", "%", "%card_shape").forEach { shape ->
            val configuration = mapOf("shape" to shape)
            assertEquals("square", nativeBriefPreviewShape(configuration, "square"))
            val mapped = CardBriefMapper.remoteCard(configuration, handler, false).withSourceShape("square")
            assertEquals("square", mapped.payload.shape)
            assertEquals(shape, configuration["shape"])
        }
        assertEquals("wide", nativeBriefPreviewShape(emptyMap(), null))
        assertEquals("wide", BriefCardShapePolicy.PROVIDER.resolve("square", "wide"))
        assertFalse(BriefCardShapePolicy.PROVIDER.preserveSingleSquare)
    }

    @Test
    fun dotIsOnlyForAnEmptyDefaultDraftNotAnExplicitShapeOrContent() {
        assertTrue(isEmptyDefaultBriefPreview(emptyMap()))
        assertTrue(isEmptyDefaultBriefPreview(mapOf("shape" to "default")))
        assertFalse(isEmptyDefaultBriefPreview(mapOf("shape" to "square")))
        assertFalse(isEmptyDefaultBriefPreview(mapOf("shape" to "wide")))
        assertFalse(isEmptyDefaultBriefPreview(mapOf("shape" to "%")))
        assertFalse(isEmptyDefaultBriefPreview(mapOf("title" to "Hello")))
        assertFalse(isEmptyDefaultBriefPreview(mapOf("draws_content" to "true")))
        assertFalse(isEmptyDefaultBriefPreview(mapOf("exp_rows" to "[{}]")))
    }
}
