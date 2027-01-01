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
    @Test fun playgroundAndTimerHighlightsAreAvailableAfterRevision91() {
        val fresh = WhatsNewRegistry.highlightsAfter(91)
        assertTrue(WhatsNewRegistry.matchesSetting(fresh, "Island", "island_playground_mode"))
        assertTrue(WhatsNewRegistry.matchesSetting(fresh, "Island", "island_entry_timer"))
        assertTrue(WhatsNewRegistry.matchesSetting(fresh, "Island", "island_entry_network"))
        assertTrue(WhatsNewRegistry.matchesSetting(fresh, "Island", "island_entry_devices"))
        assertTrue(WhatsNewRegistry.latestSummary.any { it.title == pl.nes0x.nesland.R.string.release_120_playground_title })
    }

    @Test fun indicatorOptionsAreAnAppendOnlyUpdateAfterImageSizing() {
        val fresh = WhatsNewRegistry.highlightsAfter(72)
        assertTrue(WhatsNewRegistry.matchesSetting(fresh, "Island", "island_nfc_options_tap"))
        assertTrue(WhatsNewRegistry.matchesSetting(fresh, "Island", "island_google_sports_options_filter"))
        assertTrue(WhatsNewRegistry.summaryForUpdate(71).any { it.title == pl.nes0x.nesland.R.string.island_creator_image_size_update_title })
    }

    private val first = WhatsNewItem("leaf", "first")
    private val second = WhatsNewItem("leaf", "second")
    private val batches = listOf(WhatsNewBatch(1, listOf(first)), WhatsNewBatch(2, listOf(second)))
    private val parents = mapOf("leaf" to "middle", "middle" to "root")

    @Test fun unseenChangesMarkTheExactSettingsAndAncestors() {
        val active = WhatsNewRegistry.highlightsAfter(0, batches, parents)
        assertEquals(setOf("leaf", "middle", "root"), active.features)
        assertEquals(setOf("leaf" to "first", "leaf" to "second"), active.settings)
    }

    @Test fun ancestorRegistrationFindsTheExactOwningPageWithoutMarkingSiblings() {
        val rootParents = mapOf("visuals" to "island", "interactions" to "island", "visual-sheet" to "visuals")
        val updates = listOf(WhatsNewBatch(1, listOf(WhatsNewItem("island", "animation"))))
        val active = WhatsNewRegistry.highlightsAfter(0, updates, rootParents, mapOf("animation" to setOf("visuals")))
        assertEquals(setOf("island", "visuals"), active.features)
        assertTrue(WhatsNewRegistry.matchesSetting(active, "visuals", "animation", rootParents))
        assertTrue(WhatsNewRegistry.matchesSetting(active, "visual-sheet", "animation", rootParents))
        assertFalse(WhatsNewRegistry.matchesSetting(active, "interactions", "animation", rootParents))
        assertFalse(WhatsNewRegistry.matchesSetting(active, "visuals", "other", rootParents))
    }

    @Test fun actualAnimationChangeMarksVisualPageAndIslandDock() {
        val active = WhatsNewRegistry.highlightsAfter(57)
        assertTrue("Island visuals" in active.features)
        assertTrue(WhatsNewRegistry.ISLAND in active.features)
        assertTrue(WhatsNewRegistry.matchesSetting(active, "Island visuals", "island_animation_style"))
        assertFalse(WhatsNewRegistry.matchesSetting(active, "Island interactions", "island_animation_style"))
    }

    @Test fun dismissingARevisionDoesNotSuppressAnUnseenRevision() {
        val active = WhatsNewRegistry.highlightsAfter(1, batches, parents)
        assertEquals(setOf("leaf" to "second"), active.settings)
        assertTrue(active.hasChanges)
        assertFalse(WhatsNewRegistry.highlightsAfter(2, batches, parents).hasChanges)
        assertFalse(WhatsNewRegistry.highlightsAfter(3, batches, parents).hasChanges)
    }

    @Test fun bubbleAndAttachmentChangesReachTheirSettingsAndTheIslandTab() {
        val changes = WhatsNewRegistry.highlightsAfter(61)
        assertTrue(WhatsNewRegistry.ISLAND in changes.features)
        assertTrue(WhatsNewRegistry.matchesSetting(changes, "Island behavior", "island_secondary_bubble"))
        assertTrue(WhatsNewRegistry.matchesSetting(changes, "Island behavior", "island_attachments"))
        assertTrue(WhatsNewRegistry.summaryForUpdate(61).any {
            it.title == pl.nes0x.nesland.R.string.island_effects_update_title
        })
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

    @Test fun currentReleaseShowsGroupedChangesAndNewerNotesWithoutPreviousReleaseNotes() {
        val notes = WhatsNewRegistry.latestSummary
        assertEquals(
            listOf(
                pl.nes0x.nesland.R.string.release_120_learn_title,
                pl.nes0x.nesland.R.string.release_120_playground_title,
                pl.nes0x.nesland.R.string.release_120_diagnostics_title,
                pl.nes0x.nesland.R.string.release_120_settings_title,
                pl.nes0x.nesland.R.string.release_120_colors_title,
                pl.nes0x.nesland.R.string.release_120_sources_title,
                pl.nes0x.nesland.R.string.release_120_reliability_title,
                pl.nes0x.nesland.R.string.alignment_precision_note,
                pl.nes0x.nesland.R.string.battery_visibility_note,
                pl.nes0x.nesland.R.string.health_provider_note_title,
            ),
            notes.map { it.title },
        )
        for (prior in listOf(52, 73, 92, 100)) {
            assertEquals(notes, WhatsNewRegistry.releaseSummaryForUpdate(prior))
        }
        assertFalse(notes.any { it.title == pl.nes0x.nesland.R.string.island_creator_image_size_update_title })
        assertTrue(WhatsNewRegistry.releaseSummaryForUpdate(WhatsNewRegistry.latestRevision).isEmpty())
        // The summary-only revision must not mark any individual fields as new.
        assertFalse(WhatsNewRegistry.highlightsAfter(100, WhatsNewRegistry.batches.filter { it.revision <= 101 }).hasChanges)
        assertTrue(WhatsNewRegistry.highlightsAfter(73).hasChanges)
    }

    @Test fun laterCorrectionsUpdateOneTopicWithoutReplayingTheWholeRelease() {
        val revised = WhatsNewRegistry.releaseSummaryForUpdate(101)
        assertEquals(listOf(
            pl.nes0x.nesland.R.string.health_provider_note_body,
            pl.nes0x.nesland.R.string.alignment_precision_note_body,
            pl.nes0x.nesland.R.string.battery_visibility_note_body,
            pl.nes0x.nesland.R.string.release_120_refresh_body,
        ), revised.map { it.description })
        assertEquals(revised.first(), WhatsNewRegistry.latestSummary.last())
        val changes = WhatsNewRegistry.highlightsAfter(101)
        assertTrue(WhatsNewRegistry.matchesSetting(changes, "Island", "island_playground_mode"))
        assertTrue(WhatsNewRegistry.matchesSetting(changes, "Island", "learned_sources"))
        for (key in listOf("island_entry_nfc", "island_nfc_options_tap", "island_show_when", "island_icon_material_you_title")) {
            assertTrue(key, WhatsNewRegistry.matchesSetting(changes, "Island", key))
        }
        assertFalse(WhatsNewRegistry.highlightsAfter(WhatsNewRegistry.latestRevision).hasChanges)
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

    @Test fun trackingAndHealthFixesRemainVisibleAfterEarlierNotesWereCleared() {
        val changes = WhatsNewRegistry.highlightsAfter(86)
        assertTrue("Island issues" in changes.features)
        assertTrue(WhatsNewRegistry.matchesSetting(changes, "Island", "island_entry_alarm"))
        assertTrue(WhatsNewRegistry.matchesSetting(changes, "Island", "island_flashlight_options_tap"))
        assertTrue(WhatsNewRegistry.latestSummary.any { it.title == pl.nes0x.nesland.R.string.release_120_learn_title })
        assertTrue(WhatsNewRegistry.latestSummary.any { it.title == pl.nes0x.nesland.R.string.release_120_diagnostics_title })
    }
}
