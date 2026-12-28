package pl.nes0x.nesland.ui.design

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.ui.core.cards.MessageDialog
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R

@RunWith(AndroidJUnit4::class)
class NeslandDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test fun longConfirmationScrollsAndDisabledPrimaryCannotApply() {
        val visible = mutableStateOf(true)
        val enabled = mutableStateOf(false)
        var applied = 0
        compose.setContent {
            MaterialTheme {
                if (visible.value) NeslandDialog(
                    onDismissRequest = { visible.value = false },
                    title = { Text("Review") },
                    text = { Column { repeat(40) { Text("Detail ${it + 1}") } } },
                    severity = MessageSeverity.Warning,
                    confirmButton = {
                        NeslandDialogPrimaryButton(enabled = enabled.value, onClick = {
                            applied++
                            visible.value = false
                        }) { Text("Apply") }
                    },
                    dismissButton = { TextButton(onClick = { visible.value = false }) { Text("Cancel") } },
                )
            }
        }
        compose.onNodeWithText("Apply").assertIsNotEnabled()
        compose.onNodeWithText("Detail 40").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(0, applied); visible.value = true; enabled.value = true }
        compose.onNodeWithText("Apply").performClick()
        compose.runOnIdle { assertEquals(1, applied) }
    }

    @Test fun neutralErrorMessageUsesSharedDismissAction() {
        val visible = mutableStateOf(true)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            MaterialTheme {
                if (visible.value) MessageDialog("Example error", MessageSeverity.Error) { visible.value = false }
            }
        }
        compose.onNodeWithText(context.getString(R.string.message_error_title)).assertIsDisplayed()
        compose.onNodeWithText("Example error").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.action_ok)).performClick()
        compose.onNodeWithText("Example error").assertDoesNotExist()
    }
}
