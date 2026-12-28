package pl.nes0x.nesland.integration.automation.app

import org.junit.Assert.*
import org.junit.Test

class AppAutomationCatalogTest {
    @Test
    fun catalogIsUniqueAndTyped() {
        val entries = AppAutomationCatalog.entries
        assertTrue(entries.size >= 250)
        assertEquals(entries.size, entries.map { it.id }.distinct().size)
        entries.forEach { entry ->
            assertSame(entry, AppAutomationCatalog.find(entry.id))
            assertTrue(entry.preferenceKeys.isNotEmpty())
            entry.preferenceKeys.forEach { key -> assertTrue(entry in AppAutomationCatalog.changedByPreference(key)) }
            when (val type = entry.type) {
                is AppAutomationValue.IntRange -> assertTrue(type.min <= type.max)
                is AppAutomationValue.LongRange -> assertTrue(type.min <= type.max)
                is AppAutomationValue.FloatRange -> assertTrue(type.min <= type.max)
                is AppAutomationValue.Choice -> {
                    assertTrue(type.options.isNotEmpty())
                    assertEquals(type.options.size, type.options.map { it.wire }.distinct().size)
                    type.options.forEach { assertEquals(it.wire, entry.normalize(it.wire)) }
                }
                else -> Unit
            }
        }
        assertNull(AppAutomationCatalog.find("arbitrary_secret_key"))
        assertNull(AppAutomationCatalog.find("api_token"))
        assertTrue(AppAutomationCatalog.changedByPreference("island_camera_offset_x@1080x2400@portrait").isNotEmpty())
        assertNotNull(AppAutomationCatalog.find("reduced_visual_cost"))
        assertEquals("2", AppAutomationCatalog.find("island_notif_quick_group_preview_count")!!.normalize("2"))
    }

    @Test
    fun wireValuesAreStrictAndCanonical() {
        assertEquals("true", AppAutomationValue.Bool.normalize(" ON "))
        assertEquals("false", AppAutomationValue.Bool.normalize("0"))
        reject { AppAutomationValue.Bool.normalize("%unresolved") }
        val count = AppAutomationValue.IntRange(0, 5)
        assertEquals("0", count.normalize("0"))
        assertEquals("5", count.normalize("5"))
        reject { count.normalize("6") }
        reject { count.normalize("2.5") }
        val width = AppAutomationValue.FloatRange(150f, 1500f, zeroIsAuto = true)
        assertEquals("0.0", width.normalize("0"))
        assertEquals("200.0", width.normalize("200"))
        reject { width.normalize("NaN") }
        reject { width.normalize("Infinity") }
        reject { width.normalize("99") }
        val mode = AppAutomationValue.Choice(listOf(AppAutomationChoice("default"), AppAutomationChoice("custom")))
        assertEquals("custom", mode.normalize("CUSTOM"))
        reject { mode.normalize("unknown") }
    }

    private fun reject(block: () -> Unit) {
        try {
            block()
            fail("Expected rejection of invalid input")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }

    @Test
    fun navigationSwipePreferencesAreIndependentAndTyped() {
        val app = AppAutomationCatalog.find("swipe_tabs")!!
        val creator = AppAutomationCatalog.find("builder_step_swipe")!!
        assertSame(AppAutomationValue.Bool, app.type)
        assertSame(AppAutomationValue.Bool, creator.type)
        assertEquals(setOf("swipe_tabs"), app.preferenceKeys.toSet())
        assertEquals(setOf("builder_step_swipe"), creator.preferenceKeys.toSet())
        assertFalse(creator in AppAutomationCatalog.changedByPreference("swipe_tabs"))
        assertFalse(app in AppAutomationCatalog.changedByPreference("builder_step_swipe"))
    }
}
