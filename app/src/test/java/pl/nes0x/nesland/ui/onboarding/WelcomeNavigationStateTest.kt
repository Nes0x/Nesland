package pl.nes0x.nesland.ui.onboarding

import org.junit.Assert.*
import org.junit.Test

class WelcomeNavigationStateTest {
    @Test fun firstRunGoesBackOneStepAtATimeThenReturnsToLanding() {
        val entry = WelcomeEntry.FirstRun
        var position = WelcomePosition(WelcomePage.Tutorial, TutorialStep.CREATOR)
        for (index in TutorialStep.entries.lastIndex - 1 downTo 0) {
            position = requireNotNull(position.previous(entry))
            assertEquals(WelcomePage.Tutorial, position.page)
            assertEquals(TutorialStep.entries[index], position.step)
        }
        assertEquals(WelcomePosition(WelcomePage.Landing), position.previous(entry))
    }

    @Test fun replayBackReturnsToPreviousStepAndOnlyExitsAtFirstStep() {
        val state = WelcomeNavigationState(WelcomeEntry.Tutorial)
        assertEquals(TutorialStep.PRESETS, state.step)
        assertTrue(state.next())
        assertTrue(state.next())
        assertEquals(TutorialStep.ACCESS_BAR, state.step)
        assertTrue(state.back())
        assertEquals(TutorialStep.DOCK, state.step)
        assertTrue(state.back())
        assertEquals(TutorialStep.PRESETS, state.step)
        assertFalse(state.back())
    }

    @Test fun navigationUsesTheSameStateForAdvancingAndBackingFromRestoredStep() {
        val state = WelcomeNavigationState(WelcomeEntry.Tutorial, WelcomePosition(WelcomePage.Tutorial, TutorialStep.NOTIFICATIONS))
        assertTrue(state.back())
        assertEquals(TutorialStep.ELEMENTS, state.step)
        assertTrue(state.next())
        assertTrue(state.next())
        assertEquals(TutorialStep.CREATOR, state.step)
        assertFalse(state.next())
    }

    @Test fun migrationAndFirstRunKeepTheirExistingExitTargets() {
        val state = WelcomeNavigationState(WelcomeEntry.FirstRun)
        assertEquals(WelcomePage.Landing, state.page)
        state.openMigration()
        assertTrue(state.back())
        assertEquals(WelcomePage.Landing, state.page)
        state.openTutorial()
        assertEquals(WelcomePage.Tutorial, state.page)
        assertEquals(TutorialStep.PRESETS, state.step)
        val replay = WelcomeNavigationState(WelcomeEntry.Migration)
        assertFalse(replay.back())
    }
}
