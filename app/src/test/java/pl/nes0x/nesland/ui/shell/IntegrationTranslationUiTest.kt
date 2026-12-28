package pl.nes0x.nesland.ui.shell

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
import pl.nes0x.nesland.integration.api.IslandEventContract
import pl.nes0x.taskerislandintegration.translation.TranslationStore

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IntegrationTranslationUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun numberedGuideAllowsTranslationFromNumberBadge() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        store.setEditingEnabled(true)
        try {
            ui.setContent {
                EssentialsTheme {
                    AutomationGuideStep(1, R.string.guide_connect)
                }
            }
            ui.onNodeWithText(app.getString(R.string.guide_connect)).assertExists()
            val badge = ui.onNodeWithText("1", useUnmergedTree = true)
            badge.performTouchInput { down(center) }
            ui.mainClock.advanceTimeBy(900)
            badge.performTouchInput { up() }
            ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
        } finally {
            ui.runOnIdle { store.setEditingEnabled(false) }
        }
    }

    @Test fun wholeBroadcastCopyButtonExposesTranslationWithoutCopyingWireValue() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        store.setEditingEnabled(true)
        var copiedValue: String? = null
        try {
            ui.setContent {
                EssentialsTheme {
                    BroadcastDetails(onCopy = { copiedValue = it })
                }
            }
            ui.onNodeWithText(IslandEventContract.ACTION).assertExists()
            val copy = ui.onNodeWithText(app.getString(R.string.automation_plugin_copy_event_name))
            copy.performTouchInput { down(Offset(width * 0.9f, center.y)) }
            ui.mainClock.advanceTimeBy(900)
            copy.performTouchInput { up() }
            ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
            ui.runOnIdle { assertEquals(null, copiedValue) }
        } finally {
            ui.runOnIdle { store.setEditingEnabled(false) }
        }
    }
}
