package com.sameerasw.essentials.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import com.sameerasw.essentials.domain.registry.WhatsNewSummary
import com.sameerasw.essentials.domain.registry.WhatsNewSummaryKind
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandWhatsNewSheet

@RunWith(AndroidJUnit4::class)
class WhatsNewSummarySheetTest {
    @get:Rule val compose = createComposeRule()

    @Test fun summaryShowsAuthoredContentAndCanBeDismissed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            MaterialTheme {
                var open by remember { mutableStateOf(true) }
                if (open) NeslandWhatsNewSheet(WhatsNewSummary(WhatsNewSummaryKind.UPDATE, WhatsNewRegistry.latestSummary)) { open = false }
            }
        }
        compose.onNodeWithText(context.getString(R.string.whats_new_summary_title)).assertIsDisplayed()
        val note = WhatsNewRegistry.latestSummary.first()
        compose.onNodeWithText(context.getString(note.title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(note.description)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.whats_new_summary_done)).performClick()
        compose.onNodeWithText(context.getString(R.string.whats_new_summary_title)).assertDoesNotExist()
    }

    @Test fun welcomeUsesItsOwnTitleAndIntroduction() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            MaterialTheme {
                var open by remember { mutableStateOf(true) }
                if (open) NeslandWhatsNewSheet(WhatsNewSummary(WhatsNewSummaryKind.WELCOME, WhatsNewRegistry.launchSummary)) { open = false }
            }
        }
        compose.onNodeWithText(context.getString(R.string.welcome_summary_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.welcome_summary_intro)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.welcome_customization_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.whats_new_summary_title)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.welcome_summary_done)).performClick()
        compose.onNodeWithText(context.getString(R.string.welcome_summary_title)).assertDoesNotExist()
    }
}
