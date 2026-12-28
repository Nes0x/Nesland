package com.sameerasw.essentials.ui.core.sheets

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R

@RunWith(AndroidJUnit4::class)
class UnifiedAppPickerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun ruleDraftRetainsUnavailableAppsAndCommitsOnlyOnDone() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var committed: Set<String>? = null
        val choices = mapOf("" to "All apps", "test.missing.alpha" to "Alpha", "test.missing.beta" to "Beta")
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                RuleAppMultiSelectionSheet(
                    title = "Apps",
                    choices = choices,
                    selected = setOf("test.missing.alpha"),
                    restrictToChoices = true,
                    onDismissRequest = {},
                    onSelect = { committed = it },
                )
            }
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Beta").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("unified_app_picker").assertExists()
        compose.onNodeWithText("Beta").performScrollTo().performClick()
        compose.runOnIdle { assertNull(committed) }
        compose.onNodeWithText(context.getString(R.string.island_rule_selection_done)).performClick()
        compose.runOnIdle { assertEquals(setOf("test.missing.alpha", "test.missing.beta"), committed) }
    }
}
