package pl.nes0x.nesland.ui.design

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NeslandSelectionSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun singleChoiceUpdatesExactlyOneSelectionInSharedSheet() {
        val chosen = mutableStateOf("a")
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                NeslandChoiceSheet(
                    title = "Choose option",
                    options = listOf(SelectionOption("a", "Alpha"), SelectionOption("b", "Beta")),
                    selected = setOf(chosen.value),
                    style = SelectionStyle.SINGLE,
                    onDismissRequest = {},
                    onChoose = { chosen.value = it },
                )
            }
        }
        compose.onNodeWithTag("nesland_selection_sheet").assertExists()
        compose.onNodeWithText("Alpha").assertIsSelected()
        compose.onNodeWithText("Beta").performClick().assertIsSelected()
        compose.onNodeWithText("Alpha").assertIsNotSelected()
        compose.runOnIdle { assertEquals("b", chosen.value) }
    }
}
