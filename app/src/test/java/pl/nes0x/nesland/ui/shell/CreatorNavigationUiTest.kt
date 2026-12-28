package pl.nes0x.nesland.ui.shell

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.deeplink.DeepLinks
import pl.nes0x.taskerislandintegration.translation.TranslationStore
import com.sameerasw.essentials.ui.core.pickers.LanguagePicker
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.builder.CardStudioScreen
import pl.nes0x.taskerislandintegration.builder.BuilderLink

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CreatorNavigationUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun searchResultOpensNestedOptionAndBackKeepsUnfinishedContent() {
        val app = RuntimeEnvironment.getApplication()
        val target = DeepLinkTarget.Shell(NeslandTab.BUILDER, "creator-field-text2")
        val result = settingsIndex(app, emptyList()).first { it.target == target }
        assertTrue(result.score("text2", listOf("text2")) >= 0)
        val parsed = DeepLinks.parse(Uri.parse(DeepLinks.build(result.target))) as DeepLinkTarget.Shell
        val link = mutableStateOf<BuilderLink?>(null)
        ui.setContent {
            EssentialsTheme {
                CardStudioScreen(onClose = { error("Unexpected exit") }, embedded = true,
                    linkDestination = link.value, onLinkHandled = { link.value = null })
            }
        }
        ui.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("draft42")
        ui.runOnIdle { link.value = requireNotNull(BuilderLink.parse(parsed.settingKey)) }
        ui.onNodeWithTag("builder_options_back").performClick()
        ui.onNodeWithTag("builder_options_back").performClick()
        ui.onNodeWithTag("builder_options_back").assertDoesNotExist()
        ui.onNodeWithText(app.getString(KitR.string.builder_step_content)).performClick()
        ui.onNode(hasSetTextAction() and hasText("draft42")).assertExists()
    }

    @Test fun holdingSharedStepShowsTranslateAndCopyWithoutSelectingTheStep() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        store.setEditingEnabled(true)
        try {
            ui.setContent { EssentialsTheme { CardStudioScreen(onClose = {}, embedded = true) } }
            val label = ui.onNodeWithText(app.getString(KitR.string.builder_step_options), useUnmergedTree = true)
            label.performTouchInput { down(center) }
            ui.mainClock.advanceTimeBy(900)
            label.performTouchInput { up() }
            ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
            ui.onNodeWithText(app.getString(R.string.action_copy_link)).assertExists()
            ui.onNodeWithText(app.getString(KitR.string.builder_step_content)).assertIsSelected()
        } finally {
            ui.runOnIdle { store.setEditingEnabled(false) }
        }
    }

    @Test fun welcomeAndSettingsPickerMatchesByCodeAndMarksCurrentChoice() {
        val current = mutableStateOf("en")
        ui.setContent {
            EssentialsTheme {
                LanguagePicker(current.value, { current.value = it })
            }
        }
        ui.onNodeWithText("English").performClick()
        ui.onNode(hasText("English") and isSelected()).assertExists()
        ui.onNode(hasSetTextAction()).performTextInput("pt-PT")
        ui.onNodeWithText("Português (Brasil)").assertDoesNotExist()
        ui.onNodeWithText("Português (Portugal)").performClick()
        ui.runOnIdle { assertEquals("pt-PT", current.value) }
    }

    @Test fun holdingBlankTemplateButtonAreaTranslatesWithoutOpeningTemplates() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        store.setEditingEnabled(true)
        try {
            ui.setContent { EssentialsTheme {
                CardStudioScreen(onClose = {}, embedded = true)
            } }
            val label = app.getString(KitR.string.inline_start_with_a_template_db97a523)
            val button = ui.onNode(hasText(label) and hasClickAction())
            button.performTouchInput { down(androidx.compose.ui.geometry.Offset(width * 0.9f, center.y)) }
            ui.mainClock.advanceTimeBy(900)
            button.performTouchInput { up() }
            ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
            ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).performClick()
            ui.onNodeWithText(app.getString(KitR.string.local_translation_english)).assertExists()
        } finally {
            ui.runOnIdle { store.setEditingEnabled(false) }
        }
    }

    @Test fun wholeExportButtonExposesTranslationWithoutActivating() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        store.setEditingEnabled(true)
        var calls = 0
        try {
            ui.setContent {
                EssentialsTheme {
                    androidx.compose.foundation.layout.Column {
                        pl.nes0x.taskerislandintegration.design.HostOutlinedButton(
                            R.string.card_studio_library_title, { calls++ },
                            androidx.compose.ui.Modifier.fillMaxWidth().testTag("full_export_button"),
                        )
                        NeslandDockBar(NeslandTab.ISLAND, { calls++ })
                    }
                }
            }
            val button = ui.onNodeWithTag("full_export_button", useUnmergedTree = true)
            button.performTouchInput { down(androidx.compose.ui.geometry.Offset(width * 0.9f, center.y)) }
            ui.mainClock.advanceTimeBy(900)
            button.performTouchInput { up() }
            ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
            ui.runOnIdle { assertEquals(0, calls) }
        } finally {
            ui.runOnIdle { store.setEditingEnabled(false) }
        }
    }

    @Test fun holdingInactiveDockTabOffersTranslationAndCopyWithoutNavigation() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        store.setEditingEnabled(true)
        var calls = 0
        try {
            ui.setContent { EssentialsTheme {
                NeslandDockBar(NeslandTab.ISLAND, { calls++ })
            } }
            val tab = ui.onNodeWithContentDescription(app.getString(NeslandTab.INTEGRATIONS.label))
            tab.performTouchInput { down(center) }
            ui.mainClock.advanceTimeBy(900)
            tab.performTouchInput { up() }
            ui.onNodeWithText(app.getString(KitR.string.translation_row_edit_title)).assertExists()
            ui.onNodeWithText(app.getString(R.string.action_copy_link)).assertExists()
            ui.runOnIdle { assertEquals(0, calls) }
        } finally {
            ui.runOnIdle { store.setEditingEnabled(false) }
        }
    }
}
