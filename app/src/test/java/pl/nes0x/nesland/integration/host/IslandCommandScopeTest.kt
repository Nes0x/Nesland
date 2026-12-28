package pl.nes0x.nesland.integration.host

import org.junit.Assert.*
import org.junit.Test

class IslandCommandScopeTest {
    private class TestHost : IslandApiHost {
        override val connected = true
        override fun expand(itemKey: String, sticky: Boolean) = Unit
        override fun peek(itemKey: String, durationMs: Long) = Unit
        override fun collapse(kind: String, key: String) = Unit
        override fun keepAlive(itemKey: String) = Unit
        override fun openApp(kind: String, key: String) = Unit
    }

    @Test fun delayedDisconnectCannotUninstallANewerHost() {
        val first = TestHost()
        val second = TestHost()
        try {
            IslandApiRuntime.install(first)
            IslandApiRuntime.install(second)
            assertFalse(IslandApiRuntime.removeIfCurrent(first))
            assertSame(second, IslandApiRuntime.host)
            assertTrue(IslandApiRuntime.removeIfCurrent(second))
            assertFalse(IslandApiRuntime.removeIfCurrent(second))
            assertNull(IslandApiRuntime.host)
        } finally {
            IslandApiRuntime.remove(first)
            IslandApiRuntime.remove(second)
        }
    }

    @Test fun itemAndSwitchKeysAreDistinctEvenWithArbitraryUserSeparators() {
        for (key in listOf("default", "x:y", "option:default")) {
            assertEquals(cardOptionKey(key), islandEntryHostTarget("option", key))
            assertTrue(cardItemKey(key) != cardOptionKey(key))
            assertTrue(cardItemKey("option:$key") != cardOptionKey(key))
        }
    }

    @Test fun displayRequestsRespectLiveMergedContentAndTargetKind() {
        val saved = mapOf("key" to "desk", "line_visible" to "nie", "exp_title" to "Details")
        assertEquals(IslandDelivery.NO_LINE, displayIssue("item", saved, false))
        assertNull(displayIssue("item", saved, true))
        assertEquals(IslandDelivery.NO_VIEW, displayIssue("item", saved - "exp_title", true))
        assertEquals(IslandDelivery.WRONG_TYPE, displayIssue("brief", saved, false))
        assertEquals(IslandDelivery.MISSING, displayIssue("item", null, true))
    }

    @Test fun clearUsesTheSelectedKindAndPreservesLegacyKeyScoping() {
        val entries = listOf(mapOf("key" to "a"), mapOf("key" to "b"))
        assertTrue(retainedAfterClear(entries, null).isEmpty())
        assertEquals(entries.take(1), retainedAfterClear(entries, "b"))
        assertEquals(entries, retainedAfterClear(entries, "missing"))
    }

    @Test fun previewAndRuntimeResolveZeroAndStoredDurationsConsistently() {
        assertEquals(3_000L, nativePeekMs("0"))
        assertEquals(0L, nativePeekMs(null, fallback = 0))
        assertEquals(4_000L, nativePeekMs(" 4000 "))
        assertEquals(10_000L, nativePeekMs("20000"))
    }
}
