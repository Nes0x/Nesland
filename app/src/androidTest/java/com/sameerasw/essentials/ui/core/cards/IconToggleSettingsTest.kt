package com.sameerasw.essentials.ui.core.cards

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import pl.nes0x.nesland.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IconToggleSettingsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun settingsCanRemainAvailableWhenSourceIsOff() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        var opened = 0
        var toggled = 0
        val title = app.getString(R.string.island_notification_source_title)
        compose.setContent {
            MaterialTheme {
                IconToggleItem(
                    title = title,
                    isChecked = false,
                    onSettingsClick = { opened++ },
                    onCheckedChange = { toggled++ },
                )
            }
        }
        compose.onNodeWithContentDescription(app.getString(R.string.content_desc_feature_settings, title)).performClick()
        compose.runOnIdle {
            assertEquals(1, opened)
            assertEquals(0, toggled)
        }
    }

    @Test
    fun settingsOnOffAndOrdinaryNavigationRowsAreIndependentOfTheirMainAction() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        var opened = 0
        var navigated = 0
        compose.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    IconToggleItem(
                        title = "Off with navigation",
                        isChecked = false,
                        onClick = { navigated++ },
                        onSettingsClick = { opened++ },
                    )
                    IconToggleItem(
                        title = "No options",
                        isChecked = false,
                    )
                }
            }
        }
        compose.onNodeWithContentDescription(app.getString(R.string.content_desc_feature_settings, "Off with navigation")).performClick()
        compose.onAllNodesWithContentDescription(app.getString(R.string.content_desc_feature_settings, "No options")).assertCountEquals(0)
        compose.runOnIdle {
            assertEquals(1, opened)
            assertEquals(0, navigated)
        }
    }

    @Test
    fun unavailableRowOnlyExplainsAndNeverTogglesOrOpensSettings() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        var opened = 0
        var toggled = 0
        val title = "Unavailable feature"
        val reason = "This feature is unsupported"
        compose.setContent {
            MaterialTheme {
                IconToggleItem(
                    title = title,
                    isChecked = true,
                    onSettingsClick = { opened++ },
                    onCheckedChange = { toggled++ },
                    helpText = "Help should not add another warning",
                    infoText = "Old warning",
                    infoWarning = true,
                    unavailableReason = reason,
                )
            }
        }
        compose.onAllNodesWithContentDescription(app.getString(R.string.message_show_warning)).assertCountEquals(1)
        compose.onAllNodesWithContentDescription(app.getString(R.string.content_desc_feature_settings, title)).assertCountEquals(0)
        compose.onNodeWithText(title).performClick()
        compose.onNodeWithText(reason).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(0, opened)
            assertEquals(0, toggled)
        }
    }

    @Test
    fun unavailableNavigationOffersRecoveryOnlyAfterConfirmation() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        var opened = 0
        var recovered = 0
        compose.setContent {
            MaterialTheme {
                IconToggleItem(
                    title = "Unavailable page",
                    showToggle = false,
                    onClick = { opened++ },
                    unavailableReason = "System setting is disabled",
                    onUnavailableOpenSettings = { recovered++ },
                )
            }
        }
        compose.onNodeWithText("Unavailable page").performClick()
        compose.onNodeWithText("System setting is disabled").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, recovered) }
        compose.onNodeWithText(app.getString(R.string.builder_dependency_open_settings)).performClick()
        compose.runOnIdle {
            assertEquals(1, recovered)
            assertEquals(0, opened)
        }
    }

    @Test
    fun unavailableFeatureCardOffersSameRecoveryFromWarning() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        var opened = 0
        var recovered = 0
        compose.setContent {
            MaterialTheme {
                FeatureCard(
                    title = "Unavailable feature",
                    isEnabled = true,
                    onToggle = {},
                    onClick = { opened++ },
                    showToggle = false,
                    unavailableReason = "System setting is disabled",
                    onUnavailableOpenSettings = { recovered++ },
                )
            }
        }
        compose.onNodeWithContentDescription(app.getString(R.string.message_show_warning)).performClick()
        compose.onNodeWithText("System setting is disabled").assertIsDisplayed()
        compose.onNodeWithText(app.getString(R.string.builder_dependency_open_settings)).performClick()
        compose.runOnIdle {
            assertEquals(1, recovered)
            assertEquals(0, opened)
        }
    }

    @Test
    fun unavailableNavigationOnlyExplains() {
        var opened = 0
        compose.setContent {
            MaterialTheme {
                IconToggleItem(
                    title = "Unavailable page",
                    showToggle = false,
                    onClick = { opened++ },
                    unavailableReason = "System setting is disabled",
                )
            }
        }
        compose.onNodeWithText("Unavailable page").performClick()
        compose.onNodeWithText("System setting is disabled").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, opened) }
    }

    @Test
    fun contextualInformationAndWarningShareOneButtonWithoutToggling() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        var toggled = 0
        val title = "Live details"
        val help = "Shows the next turn from a supported navigation notification."
        val warning = "Notification access required"
        compose.setContent {
            MaterialTheme {
                IconToggleItem(
                    title = title,
                    description = "Shows directions.",
                    helpText = help,
                    statusMessage = FeatureMessage(warning, MessageSeverity.Warning),
                    onCheckedChange = { toggled++ },
                )
            }
        }
        compose.onAllNodesWithContentDescription(app.getString(R.string.message_show_information) + ": " + title).assertCountEquals(0)
        val warningLabel = app.getString(R.string.message_show_warning) + ": " + title
        compose.onAllNodesWithContentDescription(warningLabel).assertCountEquals(1)
        compose.onNodeWithContentDescription(warningLabel).performClick()
        compose.onNodeWithText(warning).assertIsDisplayed()
        compose.onNodeWithText(help).assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, toggled) }
    }
}
