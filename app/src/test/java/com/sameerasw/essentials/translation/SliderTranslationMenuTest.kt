package com.sameerasw.essentials.translation

import pl.nes0x.taskerislandintegration.translation.TranslationEditorRequests
import pl.nes0x.taskerislandintegration.translation.TranslationStore
import pl.nes0x.islandkit.cards.ui.R as KitR
import android.content.Context
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableStateOf
import org.junit.Assert.assertTrue
import pl.nes0x.taskerislandintegration.design.SwitchRow
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.modifiers.linkTarget
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.shell.NeslandTab

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SliderTranslationMenuTest {
    @get:Rule val compose = createComposeRule()

    @Test fun holdingTheSwitchUsesTheWholeRowAndPreservesLegacyPreferences() {
        val app = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(app)
        val before = store.editing
        val checked = mutableStateOf(false)
        try {
            compose.runOnIdle {
                store.setEditingEnabled(true)
                assertTrue(app.getSharedPreferences("nesland_translations", Context.MODE_PRIVATE).getBoolean("editing", false))
            }
            compose.setContent {
                EssentialsTheme {
                    SwitchRow(KitR.string.builder_step_options, checked.value) { checked.value = it }
                }
            }
            val row = compose.onNode(isToggleable())
            row.performTouchInput { down(Offset(width - 24f, center.y)) }
            compose.mainClock.advanceTimeBy(900)
            row.performTouchInput { up() }
            compose.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
            row.assertIsOff()
        } finally {
            compose.runOnIdle { TranslationEditorRequests.clear(); store.setEditingEnabled(before) }
        }
    }

    @Test fun oneHoldOffersValueTranslationAndCopyWithoutChangingTheDraft() {
        val context = RuntimeEnvironment.getApplication()
        val store = TranslationStore.get(context)
        val before = store.editing
        val title = R.string.island_haptics_intensity
        try {
            compose.runOnIdle { store.setEditingEnabled(true) }
            compose.setContent {
                EssentialsTheme {
                    ConfigSliderItem(
                        titleRes = title, value = 0.5f, showValue = false,
                        onValueChange = { error("Menu changed slider") },
                        modifier = Modifier.linkTarget(DeepLinkTarget.Shell(NeslandTab.BUILDER, "creator-haptics")),
                    )
                }
            }
            val label = compose.onNodeWithText(store.resolve(context, title), useUnmergedTree = true)
            label.performTouchInput { down(center) }
            compose.mainClock.advanceTimeBy(900)
            label.performTouchInput { up() }
            compose.onNodeWithText(store.resolve(context, R.string.action_set_value)).assertExists()
            compose.onNodeWithText(store.resolve(context, R.string.action_copy_link)).assertExists()
            compose.onNodeWithText(store.resolve(context, KitR.string.translation_row_edit_title)).performClick()
            compose.onNodeWithText(context.getString(KitR.string.local_translation_english)).assertExists()
            compose.onNode(hasSetTextAction()).assertExists()
        } finally {
            compose.runOnIdle { TranslationEditorRequests.clear(); store.setEditingEnabled(before) }
        }
    }
}
