package com.sameerasw.essentials.ui.features.display

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.ui.shell.NeslandDetailDock

@RunWith(AndroidJUnit4::class)
class NeslandDetailDockTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun titleFadesOnDismissalRestoresOnCancellationAndChangesOnNavigation() {
        val collapsed = mutableStateOf(false)
        val title = mutableStateOf("Visibility")
        compose.setContent {
            MaterialTheme {
                NeslandDetailDock(title.value, onBack = {}, onCopyLink = null, collapsed = collapsed.value)
            }
        }
        compose.onNodeWithText("Visibility").assertExists()
        compose.runOnIdle { collapsed.value = true }
        compose.waitForIdle()
        compose.onNodeWithText("Visibility").assertDoesNotExist()
        compose.runOnIdle { collapsed.value = false }
        compose.waitForIdle()
        compose.onNodeWithText("Visibility").assertExists()
        compose.runOnIdle { title.value = "Daily overview" }
        compose.waitForIdle()
        compose.onNodeWithText("Visibility").assertDoesNotExist()
        compose.onNodeWithText("Daily overview").assertExists()
    }
}
