package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.builder.CardStudioScreen

@RunWith(AndroidJUnit4::class)
class NativeBuilderLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun shortNativeEditorKeepsDiagnosticsAndFormReachableInBothThemes() {
        val dark = mutableStateOf(false)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            EssentialsTheme(darkTheme = dark.value) {
                Box(Modifier.size(width = 320.dp, height = 350.dp)) {
                    CardStudioScreen(onClose = {}, embedded = true)
                }
            }
        }

        fun assertLayout() {
            compose.onNodeWithContentDescription(context.getString(R.string.card_diag_title)).assertIsDisplayed()
            val form = compose.onNodeWithTag("builder_form").assertIsDisplayed().getUnclippedBoundsInRoot()
            val footer = compose.onNodeWithTag("builder_footer").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(form.bottom > form.top)
            assertTrue(form.bottom <= footer.top)
        }

        assertLayout()
        compose.onNodeWithText(context.getString(KitR.string.builder_step_options)).performClick().assertIsSelected()
        compose.runOnIdle { dark.value = true }
        compose.waitForIdle()
        assertLayout()
        compose.onNodeWithText(context.getString(KitR.string.builder_step_content)).performClick().assertIsSelected()
    }
}
