package com.sameerasw.essentials.ui.core.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsExplanationTest {
    @Test
    fun shortTextStaysInline() {
        assertEquals(SettingsExplanation("Shows directions.", null), settingsExplanation("Shows directions."))
        assertEquals(SettingsExplanation(null, null), settingsExplanation(" "))
    }

    @Test
    fun longTextKeepsFullHelpAndShortFirstSentence() {
        val text = "Shows additional content. Connected applications may also provide a longer description with examples and configurable restrictions."
        assertEquals(SettingsExplanation("Shows additional content.", text), settingsExplanation(text))
    }

    @Test
    fun longSingleSentenceIsNeverCutOrLost() {
        val text = "A single sentence " + "with additional information ".repeat(8).trim() + "."
        val explanation = settingsExplanation(text)
        assertNull(explanation.summary)
        assertEquals(text, explanation.details)
    }

    @Test
    fun explicitBilingualSummariesAreNotDuplicated() {
        assertEquals(SettingsExplanation("Pokazuj dodatkowe treści.", "Przykłady i zależności."), settingsExplanation("Pokazuj dodatkowe treści.", "Przykłady i zależności."))
        assertEquals(SettingsExplanation("Shows directions.", null), settingsExplanation("Shows directions.", "Shows directions."))
    }
}
