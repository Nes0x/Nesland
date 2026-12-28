package pl.nes0x.nesland.ui.design

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sameerasw.essentials.ui.core.pickers.LanguagePicker
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguagePickerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun languagePickerOpensSharedSheetAndSearchSelectsRegionalLanguage() {
        val selected = mutableStateOf("en")
        var changes = 0
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                LanguagePicker(
                    selectedLanguageCode = selected.value,
                    onLanguageSelected = { selected.value = it; changes++ },
                )
            }
        }

        compose.onNodeWithText("English").performClick()
        compose.onNodeWithTag("nesland_selection_sheet").assertExists()
        compose.onNode(
            hasAnyAncestor(hasTestTag("nesland_selection_sheet")) and hasText("English"),
        ).assertIsSelected()
        compose.onNode(hasSetTextAction()).performTextInput("pt-PT")
        compose.onNodeWithText("Portugu\u00eas (Portugal)").performClick()
        compose.onNodeWithTag("nesland_selection_sheet").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals("pt-PT", selected.value)
            assertEquals(1, changes)
        }
    }
}
