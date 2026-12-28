package pl.nes0x.nesland.integration.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import pl.nes0x.islandkit.cards.configuration.ConfigurationProblem
import pl.nes0x.nesland.R
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson

class CardEntriesTest {
    private val now = 1_700_000_000_000L

    @Test
    fun `upsert limits entries per kind and takes the newest key first`() {
        var entries = emptyList<Map<String, String>>()
        repeat(8) { index ->
            entries = CardEntries.upsert(entries, "item", "k$index", mapOf("key" to "k$index", "text" to "t$index"), now)
        }
        assertEquals(6, entries.size)
        assertEquals("k7", entries.first()["key"])
        assertFalse(entries.any { it["key"] == "k0" })
    }

    @Test
    fun `upsert replaces the previous entry and strips command fields`() {
        val first = CardEntries.upsert(
            emptyList(), "item", "status",
            mapOf("key" to "status", "text" to "old", "action" to "", "token" to "secret", "peek" to "true"),
            now,
        )
        val second = CardEntries.upsert(
            first, "item", "status",
            mapOf("key" to "status", "text" to "new", "token" to "secret", "action" to ""),
            now,
        )
        assertEquals(1, second.size)
        assertEquals("new", second.single()["text"])
        assertNull(second.single()["token"])
        assertNull(second.single()["peek"])
    }

    @Test
    fun `merge keeps existing fields and expands expiry relative to now`() {
        val existing = CardEntries.upsert(
            emptyList(), "item", "status",
            mapOf("key" to "status", "text" to "keep", "emoji" to "star"),
            now,
        )
        val merged = CardEntries.upsert(
            existing, "item", "status",
            mapOf("key" to "status", "text" to "changed", "merge" to "true", "expire_s" to "60"),
            now,
        )
        val entry = merged.single()
        assertEquals("changed", entry["text"])
        assertEquals("star", entry["emoji"])
        assertEquals((now + 60_000L).toString(), entry["_exp"])
        assertEquals(now + 60_000L, CardEntries.expiry(entry))
        assertTrue(CardEntries.isLive(entry, now))
        assertFalse(CardEntries.isLive(entry, now + 60_001L))
    }

    @Test
    fun `disabling the expanded view removes surface fields`() {
        val entries = CardEntries.upsert(
            emptyList(), "item", "status",
            mapOf(
                "key" to "status",
                "expanded" to "false",
                "exp_text" to "hidden",
                "exp_title" to "hidden",
                "expanded_tap" to "callback",
                "on_shown" to "callback",
                "text" to "kept",
            ),
            now,
        )
        val entry = entries.single()
        assertEquals("kept", entry["text"])
        assertFalse(entry.keys.any { it.startsWith("exp_") })
        assertNull(entry["expanded_tap"])
        assertNull(entry["on_shown"])
    }

    @Test
    fun `publication drops expired entries and reports next deadline`() {
        val live = mapOf("key" to "live", "_exp" to (now + 2_000L).toString())
        val soon = mapOf("key" to "soon", "_exp" to (now + 1_000L).toString())
        val dead = mapOf("key" to "dead", "_exp" to (now - 1L).toString())
        val stored = mapOf(
            "item" to listOf(live, dead),
            "brief" to listOf(soon),
            "option" to emptyList(),
            "attach" to emptyList(),
        )
        val publication = CardEntries.publication(now) { stored.getValue(it) }
        assertEquals(listOf("live"), publication.live.getValue("item").map { it["key"] })
        assertEquals(listOf("soon"), publication.live.getValue("brief").map { it["key"] })
        assertEquals(1, publication.expired.size)
        assertEquals("dead", publication.expired.single().second["key"])
        assertEquals(now + 1_000L, publication.nextExpiry)
        assertEquals(listOf("live"), publication.changes.getValue("item").map { it["key"] })
    }

    @Test
    fun `batch updates several kinds without actions or token`() {
        val batch = mapOf(
            "action" to "batch",
            "entries" to """[{"kind":"item","key":"a","text":"A"},{"kind":"brief","key":"b","title":"B"},{"kind":"option","key":"sw","title":"On","checked":"true"}]""",
        )
        val updates = CardEntries.batch(batch, now) { emptyList() }
        assertEquals(setOf("item", "brief", "option"), updates.keys)
        assertEquals("A", updates.getValue("item").single()["text"])
        assertEquals("B", updates.getValue("brief").single()["title"])
        assertEquals("true", updates.getValue("option").single()["checked"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun `batch rejects nested commands`() {
        val batch = mapOf(
            "action" to "batch",
            "entries" to """[{"kind":"item","key":"a","text":"A","action":"clear"}]""",
        )
        CardEntries.batch(batch, now) { emptyList() }
    }

    @Test
    fun `batch rejects a switch key with equals sign`() {
        val batch = mapOf(
            "action" to "batch",
            "entries" to """[{"kind":"option","key":"a=b","title":"Bad"}]""",
        )
        val failure = runCatching { CardEntries.batch(batch, now) { emptyList() } }.exceptionOrNull()
        assertNotNull(failure)
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun `batch rejects empty entry list`() {
        val failure = runCatching {
            CardEntries.batch(mapOf("action" to "batch", "entries" to "[]"), now) { emptyList() }
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun `page-less brief keeps brief tap and custom content fields`() {
        val entries = CardEntries.upsert(
            emptyList(), "brief", "desk",
            mapOf(
                "key" to "desk",
                "title" to "Desk",
                "page" to "false",
                "brief_tap" to "callback+collapse",
                "draws_content" to "true",
                "exp_title" to "Now",
                "exp_bg" to "101820",
                "exp_button" to "ignored",
            ),
            now,
        )
        val entry = entries.single()
        assertEquals("callback+collapse", entry["brief_tap"])
        assertEquals("Now", entry["exp_title"])
        assertEquals("101820", entry["exp_bg"])
        assertTrue(entry["draws_content"] == "true")
    }

    @Test
    fun `legacy brief tap is migrated before page-less fields are removed`() {
        val entries = CardEntries.upsert(
            emptyList(), "brief", "desk",
            mapOf("key" to "desk", "title" to "Desk", "tap" to "callback", "page" to "false"),
            now,
        )
        val entry = entries.single()
        assertEquals("callback", entry["brief_tap"])
        assertNull(entry["tap"])
    }

    @Test
    fun `stored entries survive a save and restore round trip`() {
        val entries = CardEntries.upsert(
            emptyList(), "item", "weather",
            mapOf("key" to "weather", "emoji" to "\u2600", "text" to "21\u00b0", "exp_title" to "Weather", "exp_rows" to """[[["label","value"]]]"""),
            now,
        )
        val restored = ConfigurationJson.restore(ConfigurationJson.stored(entries))
        assertEquals(entries, restored)
    }

    @Test
    fun `native overview retains 32 distinct active cards and reports capacity instead of deleting`() {
        var entries = emptyList<Map<String, String>>()
        repeat(CardEntries.MAX_NATIVE_BRIEF_CARDS) { index ->
            entries = CardEntries.upsert(entries, "brief", "b$index", mapOf("title" to "Brief $index"), now)
        }
        assertEquals(32, entries.size)
        assertEquals("b0", entries.last()["key"])
        assertEquals(entries, ConfigurationJson.restore(ConfigurationJson.stored(entries)))
        val problem = assertThrows(ConfigurationProblem::class.java) {
            CardEntries.upsert(entries, "brief", "too-many", mapOf("title" to "Extra"), now)
        }
        assertEquals(R.string.studio_brief_capacity, problem.resource)
        assertEquals(32, problem.arguments.single())
        assertEquals("b0", entries.last()["key"])
        assertEquals(32, CardEntries.publication(now) { if (it == "brief") entries else emptyList() }.live.getValue("brief").size)

        val edited = CardEntries.upsert(entries, "brief", "b0", mapOf("title" to "Changed"), now)
        assertEquals(32, edited.size)
        assertEquals("b0", edited.first()["key"])
        assertEquals("Changed", edited.first()["title"])
    }

    @Test
    fun `native brief batch rejects overflow atomically and accepts a removed slot`() {
        val stored = (0 until CardEntries.MAX_NATIVE_BRIEF_CARDS).map { mapOf("key" to "b$it", "title" to "$it") }
        val batch = mapOf(
            "action" to "batch",
            "entries" to """[{"kind":"brief","key":"b0","title":"changed"},{"kind":"brief","key":"new","title":"extra"}]""",
        )
        val problem = assertThrows(ConfigurationProblem::class.java) {
            CardEntries.batch(batch, now) { stored }
        }
        assertEquals(R.string.studio_brief_capacity, problem.resource)
        assertEquals("0", stored.first()["title"])
        val saved = CardEntries.batch(batch, now) { stored.filterNot { it["key"] == "b1" } }.getValue("brief")
        assertEquals(32, saved.size)
        assertEquals("new", saved.first()["key"])
        assertEquals("changed", saved.single { it["key"] == "b0" }["title"])
    }
}
