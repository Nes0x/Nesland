package pl.nes0x.nesland.ui.onboarding

import com.sameerasw.essentials.island.model.NotificationEdgeStart
import com.sameerasw.essentials.island.model.NotificationGestures
import com.sameerasw.essentials.island.model.PanelAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NeslandTutorialTest {
    @Test
    fun tutorialStepsCanBeSkippedOrRevisitedWithoutLosingTheirOrder() {
        val steps = TutorialStep.entries
        assertEquals(6, steps.size)
        assertEquals(TutorialStep.PRESETS, steps.first())
        assertEquals(TutorialStep.DOCK, TutorialStep.PRESETS.next())
        assertNull(steps.first().previous())
        assertNull(steps.last().next())
        steps.zipWithNext().forEach { (current, next) ->
            assertEquals(next, current.next())
            assertEquals(current, next.previous())
        }
    }

    @Test
    fun inactiveGestureUsesIllustrativeAreaWithoutChangingOriginalPreference() {
        val original = NotificationGestures(panel = PanelAction.SYSTEM, edge = 0, right = true)
        val example = tutorialExampleGestures(original)
        assertEquals(PanelAction.SYSTEM, original.panel)
        assertEquals(0, original.edge)
        assertTrue(original.right)
        assertEquals(PanelAction.ESSENTIALS, example.panel)
        assertEquals(50, example.edge)
        assertFalse(example.right)
        assertEquals(NotificationEdgeStart.TOP, example.edgeStart)
    }

    @Test
    fun activeGesturePreviewPreservesCurrentSettings() {
        val original = NotificationGestures(panel = PanelAction.QUICK, edge = 80, right = true, edgeStart = NotificationEdgeStart.BELOW)
        assertEquals(original, tutorialExampleGestures(original))
    }

    @Test
    fun gestureExampleRespectsWidthAndSide() {
        assertTrue(tutorialAccessZoneContains(25f, 100f, 50, right = false))
        assertFalse(tutorialAccessZoneContains(75f, 100f, 50, right = false))
        assertTrue(tutorialAccessZoneContains(75f, 100f, 50, right = true))
        assertFalse(tutorialAccessZoneContains(25f, 100f, 50, right = true))
        assertTrue(tutorialAccessZoneContains(50f, 100f, 100, right = true))
        assertFalse(tutorialAccessZoneContains(50f, 100f, 0, right = true))
        assertFalse(tutorialAccessZoneContains(0f, 0f, 100, right = false))
        assertFalse(tutorialAccessZoneContains(-1f, 100f, 100, right = false))
    }
}
