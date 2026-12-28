package pl.nes0x.nesland.integration.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.stringValue

class CardExportTest {
    @Test fun collectionsUseTheSameDocumentLimitsAndStrictParsingAsSingleImports() {
        listOf("""[{"key":"a","key":"b"}]""", """{"key":"a"} trailing""", "[{}] trailing",
            """[{"key":"a"},{"key":null}]""", """[{"kind":null}]""",
            """{"text":"x"}""".replace("x", "a".repeat(ConfigurationJson.MAX_DOCUMENT_CHARS))
        ).forEach { assertTrue(runCatching { CardExport.parseMany(it) }.isFailure) }
    }

    @Test
    fun `pretty output keeps card fields and strips token and expiry`() {
        val config = mapOf(
            "kind" to "item",
            "key" to "weather",
            "emoji" to "\u2600",
            "text" to "21\u00b0",
            "exp_title" to "Weather",
            "token" to "secret",
            "_exp" to "123",
        )
        val text = CardExport.pretty(config)
        assertTrue(text.contains("\"exp_title\""))
        assertFalse(text.contains("secret"))
        assertFalse(text.contains("_exp"))
    }

    @Test
    fun `compact output keeps a single line with slashes intact`() {
        val text = CardExport.compact(mapOf("kind" to "item", "key" to "a/b", "text" to "x", "token" to "t"))
        assertFalse(text.contains("\n"))
        assertFalse(text.contains("token"))
        assertTrue(text.contains("a/b"))
    }

    @Test
    fun `parseMany reads a single TaskerIslandIntegration document`() {
        val cards = CardExport.parseMany(
            """{"key":"timer","emoji":"⏱","text":"05:00","tap":"collapse","rows":"[]"}""",
        )
        assertEquals(1, cards.size)
        val card = cards.single()
        assertEquals("item", card.kind)
        assertEquals("05:00", card.name)
        val fields = ConfigurationJson.fields(ConfigurationJson.parse(card.json))
        assertEquals("timer", fields.stringValue("key"))
    }

    @Test
    fun `parseMany normalizes legacy brief tap and keeps kind`() {
        val cards = CardExport.parseMany("""{"kind":"brief","key":"note","title":"Note","tap":"collapse"}""")
        val card = cards.single()
        assertEquals("brief", card.kind)
        val fields = ConfigurationJson.fields(ConfigurationJson.parse(card.json))
        assertEquals("collapse", fields.stringValue("brief_tap"))
        assertEquals("brief", fields.stringValue("kind"))
    }

    @Test
    fun `parseMany accepts a json prefixed array`() {
        val text = "json:" + """[{"kind":"item","key":"a","text":"A"},{"kind":"option","key":"sw","title":"Switch"}]"""
        val cards = CardExport.parseMany(text)
        assertEquals(listOf("item", "option"), cards.map { it.kind })
        assertEquals("A", cards[0].name)
        assertEquals("Switch", cards[1].name)
    }

    @Test
    fun `parseMany rejects commands, unknown kinds and empty input`() {
        assertTrue(runCatching { CardExport.parseMany("") }.isFailure)
        assertTrue(runCatching { CardExport.parseMany("""{"action":"clear"}""") }.isFailure)
        assertTrue(runCatching { CardExport.parseMany("""{"kind":"unknown","key":"a"}""") }.isFailure)
        assertTrue(runCatching { CardExport.parseMany("""[1,2]""") }.isFailure)
        assertTrue(runCatching { CardExport.parseMany("[]") }.isFailure)
    }
}
