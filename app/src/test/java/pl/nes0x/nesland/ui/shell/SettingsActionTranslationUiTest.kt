package pl.nes0x.nesland.ui.shell

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.sameerasw.essentials.SettingsUpdateButton
import com.sameerasw.essentials.ui.features.consciousgate.HoldToContinueButton
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.R
import pl.nes0x.taskerislandintegration.translation.TranslationStore

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsActionTranslationUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun updateButtonShowsTranslationWithoutCheckingForUpdates() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        store.setEditingEnabled(true)
        var calls = 0
        try {
            ui.setContent { EssentialsTheme {
                SettingsUpdateButton(null, { calls++ }, Modifier.testTag("updates"))
            } }
            val button = ui.onNodeWithTag("updates", useUnmergedTree = true)
            button.performTouchInput { down(Offset(width * 0.9f, center.y)) }
            ui.mainClock.advanceTimeBy(900)
            button.performTouchInput { up() }
            ui.onNodeWithText(app.getString(KitR.string.translation_row_edit_title)).assertExists()
            ui.runOnIdle { assertEquals(0, calls) }
        } finally {
            ui.runOnIdle { store.setEditingEnabled(false) }
        }
    }

    @Test fun resetButtonInTranslationModeCannotResetEvenAfterFullHoldDuration() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        store.setEditingEnabled(true)
        var calls = 0
        var holds = 0
        try {
            ui.setContent { EssentialsTheme {
                HoldToContinueButton(
                    waitTimeProgress = 1f,
                    onContinue = { calls++ },
                    onHoldingChange = { if (it) holds++ },
                    modifier = Modifier.fillMaxWidth().testTag("reset"),
                    holdDurationMillis = 3000L,
                    holdLabelRes = R.string.settings_reset_all_hold,
                )
            } }
            val button = ui.onNodeWithTag("reset", useUnmergedTree = true)
            button.performTouchInput { down(Offset(width * 0.9f, center.y)) }
            ui.mainClock.advanceTimeBy(3500)
            button.performTouchInput { up() }
            ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
            ui.runOnIdle {
                assertEquals(0, holds)
                assertEquals(0, calls)
            }
        } finally {
            ui.runOnIdle { store.setEditingEnabled(false) }
        }
    }
}
