package com.sameerasw.essentials.ui.components.sliders

import androidx.compose.runtime.mutableFloatStateOf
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
import pl.nes0x.nesland.R

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SliderPrecisionUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun tapButtonsAndDirectValueEntryUseTheSamePercentageUnits() {
        val context = RuntimeEnvironment.getApplication()
        val value = mutableFloatStateOf(1f)
        compose.setContent {
            EssentialsTheme {
                ConfigSliderItem(
                    title = "Scale",
                    value = value.floatValue,
                    onValueChange = { value.floatValue = it },
                    valueRange = 0.6f..1.6f,
                    precision = SliderPrecision.PERCENT_FACTOR,
                )
            }
        }
        compose.onNodeWithContentDescription(context.getString(R.string.content_desc_increase)).performClick()
        compose.runOnIdle { assertEquals(1.001f, value.floatValue, 0.00001f) }
        compose.onNodeWithContentDescription(context.getString(R.string.content_desc_decrease)).performClick()
        compose.runOnIdle { assertEquals(1f, value.floatValue, 0.00001f) }

        compose.onNodeWithContentDescription(
            "${context.getString(R.string.action_set_value)}: ${SliderPrecision.PERCENT_FACTOR.format(1f)}",
        ).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("123,4")
        compose.onNodeWithContentDescription(context.getString(R.string.action_save)).performClick()
        compose.runOnIdle { assertEquals(1.234f, value.floatValue, 0.00001f) }
    }
}
