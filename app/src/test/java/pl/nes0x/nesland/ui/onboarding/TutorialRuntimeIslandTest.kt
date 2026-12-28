package pl.nes0x.nesland.ui.onboarding

import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.state.*
import org.junit.Assert.*
import com.sameerasw.essentials.island.ui.IslandPreviewHorizontalBounds
import org.junit.Test

class TutorialRuntimeIslandTest {
    private fun controller() = IslandController(DelayScheduler { _, _ -> Cancellable {} }, publishGlobalItems = false)
    private fun item(key: String) = IslandItem(
        key, IslandPriority.DEFAULT, CompactPlacement.Dynamic,
        compact = listOf(CompactCell(key) {}),
        line = LineContent(icon = {}, start = "Sample", end = "Text"),
        expanded = ExpandedContent {},
    )

    @Test fun tutorialControllerDoesNotPublishToLiveIsland() {
        val entries = IslandItemsState.entries.value
        val live = IslandItemsState.live.value
        val presence = IslandItemsState.presence.value
        val preview = controller()
        preview.setItems("tutorial", listOf(item("local")))
        preview.expand("local")
        preview.collapseImmediately()
        preview.setItems("tutorial", emptyList())
        assertSame(entries, IslandItemsState.entries.value)
        assertSame(live, IslandItemsState.live.value)
        assertSame(presence, IslandItemsState.presence.value)
    }

    @Test fun previewRunsRealCompactLineExpandedControllerTransitions() {
        val preview = controller()
        preview.setItems("tutorial", listOf(item("local")))
        val actions = TutorialIslandActions(preview, "local", false)
        assertTrue(actions.isolatedPreview)
        assertEquals(IslandStage.Compact, preview.state.value.stage)
        preview.peek("local", 0, sticky = true)
        assertEquals(IslandStage.Line, preview.state.value.stage)
        actions.onTap("local")
        assertEquals(IslandStage.Expanded, preview.state.value.stage)
        actions.onCollapse()
        assertEquals(IslandStage.Compact, preview.state.value.stage)
    }

    @Test fun holdingOpensOverviewInSameSession() {
        val preview = controller()
        preview.setItems("tutorial", listOf(item("local"), item(TUTORIAL_OVERVIEW_KEY)))
        val actions = TutorialIslandActions(preview, "local", true)
        actions.compactGestures.longPress()
        assertEquals(TUTORIAL_OVERVIEW_KEY, preview.state.value.focusedKey)
        assertEquals(IslandStage.Expanded, preview.state.value.stage)
    }

    @Test fun lineDisabledUsesRealExpandedTransition() {
        val preview = controller().apply { lineStageEnabled = false }
        preview.setItems("tutorial", listOf(item("local")))
        TutorialIslandActions(preview, "local", false).onTap("local")
        assertEquals(IslandStage.Expanded, preview.state.value.stage)
    }
    @Test fun demoFallbackDoesNotModifyOriginalPreferences() {
        val disabled = TutorialIslandExample.Elements(false, false, false, false)
        assertSame(disabled, disabled.forTutorialSample(false))
        val demo = disabled.forTutorialSample(true) as TutorialIslandExample.Elements
        assertTrue(demo.time && demo.battery && demo.media && demo.overview)
        assertFalse(disabled.time || disabled.battery || disabled.media || disabled.overview)
        val notifications = TutorialIslandExample.Notifications(false, true)
        assertEquals(TutorialIslandExample.Notifications(true, true), notifications.forTutorialSample(true))
    }

    @Test fun creatorDraftUsesNativeFieldsAndKeepsStableKeyWhenValueChanges() {
        val initial = tutorialCreatorFields(TutorialIslandExample.Creator(), "21°C", "Temperature")
        val edited = tutorialCreatorFields(TutorialIslandExample.Creator(25, true), "25°C", "Temperature")
        assertEquals(initial["key"], edited["key"])
        assertEquals("false", initial["line_visible"])
        assertEquals("true", edited["line_visible"])
        assertEquals("25°C", edited["text"])
        assertEquals("25°C", edited["line_end"])
        assertEquals("25°C", edited["exp_body"])
        assertFalse(edited.containsKey("tap"))
    }

    @Test fun previewCentersCompleteRenderedBoundsInHost() {
        assertEquals(-20f, IslandPreviewHorizontalBounds(300f, 100f, 240f).translation(), 0.001f)
        assertEquals(40f, IslandPreviewHorizontalBounds(300f, 30f, 190f).translation(), 0.001f)
        assertEquals(0f, IslandPreviewHorizontalBounds(300f, 60f, 240f).translation(), 0.001f)
        assertEquals(0f, IslandPreviewHorizontalBounds(300f, 0f, 0f).translation(), 0.001f)
        val bubble = IslandPreviewHorizontalBounds(300f, 90f, 210f)
        bubble.include(220f, 40f)
        assertEquals(-25f, bubble.translation(), 0.001f)
    }

    @Test fun collapseUsesCurrentFrameAndFadingBubbleDoesNotJump() {
        for (frame in 0..20) {
            val progress = frame / 20f
            val width = 270f - 150f * progress
            val center = 130f + 32f * progress
            val baseLeft = center - width / 2f
            val baseRight = center + width / 2f
            val frameBounds = IslandPreviewHorizontalBounds(300f, baseLeft, baseRight)
            frameBounds.include(baseRight + 10f, 40f, 1f - progress)
            val renderedRight = baseRight + 50f * (1f - progress)
            assertEquals(150f, (baseLeft + renderedRight) / 2f + frameBounds.translation(), 0.001f)
        }
        val end = IslandPreviewHorizontalBounds(300f, 102f, 222f)
        val tucking = IslandPreviewHorizontalBounds(300f, 102f, 222f)
        tucking.include(232f, 40f, 0f)
        assertEquals(end.translation(), tucking.translation(), 0.001f)
    }
}
