package com.sameerasw.essentials.domain

import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import com.sameerasw.essentials.domain.registry.WhatsNewItem
import com.sameerasw.essentials.domain.registry.WhatsNewNote
import com.sameerasw.essentials.domain.registry.WhatsNewBatch
import org.junit.Assert.*
import org.junit.Test

class WhatsNewRegistryTest {
    @Test fun publicBaselineHasOneSummaryAndNoDevelopmentHighlights() {
        val baseline = listOf(WhatsNewRegistry.batches.first())
        assertEquals(52, baseline.single().revision)
        assertEquals(6, baseline.single().notes.size)
        for (prior in listOf(0, 1, 50, 51)) {
            assertFalse(WhatsNewRegistry.highlightsAfter(prior, baseline, emptyMap()).hasChanges)
            assertEquals(baseline.single().notes, WhatsNewRegistry.summaryForUpdate(prior, baseline))
        }
        assertTrue(WhatsNewRegistry.summaryForUpdate(52, baseline).isEmpty())
    }

    @Test fun firstUpdateAfterLaunchOnlyMarksItsOwnChanges() {
        val note = WhatsNewNote(1, 2, 3)
        val next = WhatsNewBatch(53, listOf(WhatsNewItem("leaf", "change")), listOf(note))
        val releases = listOf(WhatsNewRegistry.batches.first(), next)
        assertEquals(listOf(note), WhatsNewRegistry.summaryForUpdate(52, releases))
        val highlights = WhatsNewRegistry.highlightsAfter(52, releases, mapOf("leaf" to "root"))
        assertEquals(setOf("root", "leaf"), highlights.features)
        assertEquals(setOf("leaf" to "change"), highlights.settings)
        assertFalse(WhatsNewRegistry.highlightsAfter(53, releases, emptyMap()).hasChanges)
    }
}
