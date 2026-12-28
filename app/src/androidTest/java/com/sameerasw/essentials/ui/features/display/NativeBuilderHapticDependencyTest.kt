package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.islandkit.cards.configuration.CardHaptics
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.core.R as CoreR
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.integration.preview.NeslandEnginePreviewRenderer
import pl.nes0x.taskerislandintegration.builder.BuilderDependencyBlock
import pl.nes0x.taskerislandintegration.builder.BuilderOptions
import pl.nes0x.taskerislandintegration.builder.BuilderState
import pl.nes0x.taskerislandintegration.builder.LocalBuilderHapticBlock
import pl.nes0x.taskerislandintegration.builder.BuilderPresentationBlocks
import pl.nes0x.taskerislandintegration.builder.LocalBuilderPresentationBlocks

@RunWith(AndroidJUnit4::class)
class NativeBuilderHapticDependencyTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun blockedSectionExplainsInsteadOfNavigatingAndPreservesDraftWhenCapabilityChanges() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val state = BuilderState().apply {
            hapticsEnabled = true
            setField(CardHaptics.PILL, CardHaptics.OFF)
        }
        val blocked = mutableStateOf(true)
        val focus = mutableStateOf<String?>(null)
        var explanations = 0
        val explanation = { explanations++; Unit }
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                CompositionLocalProvider(LocalBuilderHapticBlock provides if (blocked.value) {
                    BuilderDependencyBlock(explanation, { TextButton(onClick = explanation) { Text("Warning") } })
                } else null) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        BuilderOptions(
                            state, BuilderRules(state.mode, state.values), focus.value, null,
                            supportsExtended = true, extendedFields = emptySet(),
                            previewRenderer = NeslandEnginePreviewRenderer,
                        ) { key, _ -> focus.value = key }
                    }
                }
            }
        }
        val section = compose.onNodeWithText(context.getString(CoreR.string.builder_haptics_item))
        section.performScrollTo().performClick()
        compose.runOnIdle {
            assertNull(focus.value)
            assertEquals(1, explanations)
            assertEquals(CardHaptics.OFF, state.values[CardHaptics.PILL])
        }
        compose.onNodeWithText("Warning").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(2, explanations)
            blocked.value = false
        }
        section.performScrollTo().performClick()
        compose.onNodeWithTag("builder_options_back").assertExists()
        compose.runOnIdle { blocked.value = true }
        compose.onAllNodesWithText("Warning").assertCountEquals(1)
        compose.onAllNodesWithText(context.getString(KitR.string.builder_haptic_default)).onFirst().assertIsNotEnabled()
        compose.runOnIdle { assertEquals(CardHaptics.OFF, state.values[CardHaptics.PILL]) }
    }

    @Test
    fun globalLineBlockUsesOneWarningAndKeepsExistingLineDraft() {
        val state = BuilderState().apply {
            setField("line_visible", "true")
            setField("line_start", "Saved line")
            setField("peek", "true")
        }
        val blocked = mutableStateOf(true)
        val focus = mutableStateOf<String?>(null)
        var explanations = 0
        val explanation = { explanations++; Unit }
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalBuilderPresentationBlocks provides BuilderPresentationBlocks(
                        line = if (blocked.value) {
                            BuilderDependencyBlock(explanation, { TextButton(onClick = explanation) { Text("Line warning") } })
                        } else null,
                    ),
                ) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        BuilderOptions(
                            state, BuilderRules(state.mode, state.values), focus.value, null,
                            supportsExtended = true, extendedFields = emptySet(),
                            previewRenderer = NeslandEnginePreviewRenderer,
                        ) { key, _ -> focus.value = key }
                    }
                }
            }
        }
        compose.onNodeWithTag("builder_line_blocked").performScrollTo().assertExists()
        compose.onAllNodesWithText("Line warning").assertCountEquals(1)
        compose.onNodeWithText("Line warning").performClick()
        compose.runOnIdle {
            assertEquals(1, explanations)
            assertNull(focus.value)
            assertEquals("true", state.values["line_visible"])
            assertEquals("Saved line", state.values["line_start"])
            assertEquals("true", state.values["peek"])
            blocked.value = false
        }
        compose.onNodeWithTag("builder_line_blocked").assertDoesNotExist()
        compose.onNodeWithText("Line warning").assertDoesNotExist()
        compose.runOnIdle { assertEquals("true", state.values["line_visible"]) }
    }
}
