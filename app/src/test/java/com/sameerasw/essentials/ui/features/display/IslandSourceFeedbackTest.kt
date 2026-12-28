package com.sameerasw.essentials.ui.features.display

import org.junit.Assert.*
import org.junit.Test

class IslandSourceFeedbackTest {
    @Test fun noWarningForUntouchedDefaultsOrDisabledSource() {
        assertFalse(IslandSourceFeedback.showIssue(true, false, false))
        assertFalse(IslandSourceFeedback.showIssue(false, false, true))
    }
    @Test fun activationAttemptOrExplicitEnabledPreferenceCanRevealAnIssue() {
        assertTrue(IslandSourceFeedback.showIssue(false, true, false))
        assertTrue(IslandSourceFeedback.showIssue(true, false, true))
    }
}
