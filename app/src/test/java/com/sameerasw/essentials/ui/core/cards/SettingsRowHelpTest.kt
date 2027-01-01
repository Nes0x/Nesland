package com.sameerasw.essentials.ui.core.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsRowHelpTest {
    @Test
    fun shortExplanationNeedsNoRedundantButton() {
        val summary = MessageParagraph("Shows the next turn.", 1)
        assertEquals(SettingsRowHelp(summary.text, null), settingsRowHelp(summary))
    }

    @Test
    fun longAndAuthoredHelpKeepFullTextAndSeparateTranslationIdentities() {
        val description = MessageParagraph("Shows directions. The app uses available navigation notifications to show the next turn.", 1)
        val details = MessageParagraph("Start a route before expecting an update.", 2)
        val result = settingsRowHelp(description, details)
        assertEquals("Shows directions.", result.summary)
        assertEquals(SettingsRowMessage(MessageSeverity.Information, listOf(description, details)), result.message)
    }

    @Test
    fun oneWarningIncludesIndependentInformationAndOrdinaryHelp() {
        val description = MessageParagraph("Shows upcoming events.", 1)
        val details = MessageParagraph("Only events from your selected calendars appear.", 2)
        val info = MessageParagraph("Accessibility may be needed for some sources.", 3)
        val warning = FeatureMessage("Grant calendar access", MessageSeverity.Warning)
        val result = settingsRowHelp(description, details, info, status = warning)
        assertEquals(description.text, result.summary)
        assertEquals(
            SettingsRowMessage(MessageSeverity.Warning, listOf(MessageParagraph(warning.text), info, description, details)),
            result.message,
        )
    }

    @Test
    fun replacingStatusRetainsOriginalMeaningInHelpAndDeduplicatesMessages() {
        val description = MessageParagraph("Shows directions.", 1)
        val info = MessageParagraph("Grant notification access", 2)
        val status = FeatureMessage(info.text, MessageSeverity.Warning, replacesDescription = true)
        val result = settingsRowHelp(description, description, info, status = status)
        assertNull(result.summary)
        assertEquals(SettingsRowMessage(MessageSeverity.Warning, listOf(info, description)), result.message)
    }

    @Test
    fun errorTakesPriorityOverInformationalOrWarningBody() {
        val result = settingsRowHelp(
            null,
            information = MessageParagraph("Cannot read the source"),
            informationSeverity = MessageSeverity.Error,
            status = FeatureMessage("Permission required", MessageSeverity.Warning),
        )
        assertEquals(MessageSeverity.Error, result.message?.severity)
        assertEquals("Cannot read the source", result.message?.paragraphs?.first()?.text)
    }

    @Test
    fun plainHelpWithoutInlineDescriptionRemainsReachable() {
        val detail = MessageParagraph("Shows the current time on the Island.", 1)
        assertEquals(SettingsRowHelp(null, SettingsRowMessage(MessageSeverity.Information, listOf(detail))), settingsRowHelp(null, detail))
    }
}
