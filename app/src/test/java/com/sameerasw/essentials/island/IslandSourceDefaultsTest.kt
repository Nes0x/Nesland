package com.sameerasw.essentials.island

import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.island.model.IslandSourceCapsule
import com.sameerasw.essentials.island.model.IslandSourceDefaultsCapabilities
import com.sameerasw.essentials.island.model.IslandSourceDefaultsPatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class IslandSourceDefaultsTest {
    private val enabled = IslandSourceDefaultsCapabilities(
        briefEnabled = true, bubbleEnabled = true, capsulesEnabled = true, starlinkCompact = true,
    )

    @Test
    fun onlySupportedSelectedSettingsApply() {
        val draft = IslandSourceDefaultsPatch(lockMode = "always", briefOnly = false, bubble = true, capsule = true)
        assertEquals(draft, enabled.applicablePatch("calls", draft))
        assertEquals(draft, enabled.applicablePatch("media", draft))
        assertEquals("media", enabled.bubbleGroup("media"))
        assertEquals("progress", enabled.bubbleGroup("live_updates"))
        assertEquals("notifications", enabled.bubbleGroup("notifications"))
        assertEquals("nesland_cards", enabled.bubbleGroup("nesland_cards"))
        assertEquals("provider:example.app", enabled.bubbleGroup("provider:example.app"))
        assertEquals(IslandSourceDefaultsPatch(lockMode = "always"), enabled.applicablePatch("brief", draft))
        assertEquals("call", enabled.bubbleGroup("calls"))
        assertFalse(enabled.applicablePatch("alarm", IslandSourceDefaultsPatch()).hasChanges)
    }

    @Test
    fun allCompactSourcesOfferBubbleDefaultsWhileOverviewDoesNot() {
        val ids = IslandPriorityEntries.all.map { it.id } + listOf("calls", "provider:example.app")
        ids.forEach { id ->
            assertNotNull(id, enabled.bubbleGroup(id))
            assertNull(id, enabled.copy(bubbleEnabled = false).bubbleGroup(id))
        }
        assertNull(enabled.bubbleGroup("brief"))
    }

    @Test
    fun capsuleUsesTheSameSpecialCasesAsIndividualSettings() {
        val disabled = enabled.copy(capsulesEnabled = false, starlinkCompact = false)
        assertEquals(IslandSourceCapsule.Override, enabled.capsuleTarget("navigation"))
        assertEquals(IslandSourceCapsule.Starlink, enabled.capsuleTarget("starlink"))
        assertEquals(IslandSourceCapsule.Clock, disabled.capsuleTarget("time"))
        assertEquals(IslandSourceCapsule.Provider, disabled.capsuleTarget("provider:example.app"))
        assertNull(disabled.capsuleTarget("starlink"))
        assertNull(disabled.capsuleTarget("navigation"))
    }
}
