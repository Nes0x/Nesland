package com.sameerasw.essentials.domain

import com.sameerasw.essentials.domain.registry.WhatsNewBatch
import com.sameerasw.essentials.domain.registry.WhatsNewItem
import com.sameerasw.essentials.domain.registry.WhatsNewNote
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.nes0x.nesland.ui.shell.NeslandTab

class WhatsNewRevisionTest {
    private val first = WhatsNewItem("leaf", "first")
    private val second = WhatsNewItem("leaf", "second")
    private val batches = listOf(WhatsNewBatch(1, listOf(first)), WhatsNewBatch(2, listOf(second)))
    private val parents = mapOf("leaf" to "middle", "middle" to "root")

    @Test fun unseenChangesMarkTheExactSettingsAndAncestors() {
        val active = WhatsNewRegistry.highlightsAfter(0, batches, parents)
        assertEquals(setOf("leaf", "middle", "root"), active.features)
        assertEquals(setOf("leaf" to "first", "leaf" to "second"), active.settings)
    }

    @Test fun dismissingARevisionDoesNotSuppressAnUnseenRevision() {
        val active = WhatsNewRegistry.highlightsAfter(1, batches, parents)
        assertEquals(setOf("leaf" to "second"), active.settings)
        assertTrue(active.hasChanges)
        assertFalse(WhatsNewRegistry.highlightsAfter(2, batches, parents).hasChanges)
        assertFalse(WhatsNewRegistry.highlightsAfter(3, batches, parents).hasChanges)
    }

    @Test fun reChangingTheSameControlMarksItAgainAfterClear() {
        val repeated = batches + WhatsNewBatch(3, listOf(first))
        assertEquals(setOf("leaf" to "first"), WhatsNewRegistry.highlightsAfter(2, repeated, parents).settings)
    }

    @Test fun summaryOnlyIncludesUnreadRevisions() {
        val oldNote = WhatsNewNote(1, 2, 3)
        val newNote = WhatsNewNote(4, 5, 6)
        val notes = listOf(
            WhatsNewBatch(1, listOf(first), listOf(oldNote)),
            WhatsNewBatch(2, listOf(second), listOf(newNote)),
        )
        assertEquals(listOf(newNote), WhatsNewRegistry.summaryForUpdate(1, notes))
        assertEquals(emptyList<WhatsNewNote>(), WhatsNewRegistry.summaryForUpdate(2, notes))
        assertEquals(emptyList<WhatsNewNote>(), WhatsNewRegistry.summaryForUpdate(3, notes))
        assertEquals(listOf(newNote, oldNote), WhatsNewRegistry.summaryForUpdate(0, notes))
        // Reopening remains available even after reading the notes or clearing highlights.
        assertEquals(listOf(newNote), WhatsNewRegistry.latestNotes(notes))
        assertTrue(WhatsNewRegistry.highlightsAfter(1, notes, parents).hasChanges)
        assertEquals(listOf(newNote), WhatsNewRegistry.summaryForUpdate(1, notes))
    }

    @Test fun currentBatchesHaveIncreasingUniqueRevisionsAndNoDuplicateEntries() {
        val current = WhatsNewRegistry.batches
        val revisions = current.map { it.revision }
        assertEquals(revisions.sorted().distinct(), revisions)
        assertTrue(revisions.all { it > 0 })
        assertTrue(current.all { it.items.isNotEmpty() || it.notes.isNotEmpty() })
        assertTrue(current.all { it.items.size == it.items.distinct().size })
        assertTrue(WhatsNewRegistry.latestSummary.isNotEmpty())
        assertTrue(current.all { batch -> batch.notes.map { it.title }.distinct().size == batch.notes.size })
        val scopes = NeslandTab.entries.map(WhatsNewRegistry::scope)
        assertEquals(scopes.size, scopes.distinct().size)
    }
}
