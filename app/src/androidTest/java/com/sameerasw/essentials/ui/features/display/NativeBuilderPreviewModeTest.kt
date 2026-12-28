package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.builder.BuilderPreviewActions
import pl.nes0x.nesland.integration.builder.BuilderPreviewModel
import pl.nes0x.nesland.integration.builder.BuilderPreviewPanel
import pl.nes0x.nesland.integration.builder.NeslandBuilderDefaults
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderFeedback

@RunWith(AndroidJUnit4::class)
class NativeBuilderPreviewModeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun liveDispatchIsAvailableOnlyInTestModeAndResetsWhenLeaving() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val config = mapOf("key" to "preview_test", "text" to "Demo", "tap" to "callback")
        val feedback = BuilderFeedback(emptyList(), emptyList(), emptyList())
        compose.setContent {
            var expanded by remember { mutableStateOf(true) }
            var event by remember { mutableStateOf<String?>(null) }
            EssentialsTheme(darkTheme = false) {
                Box(Modifier.size(320.dp, 600.dp)) {
                    BuilderPreviewPanel(
                        model = BuilderPreviewModel("item", config, expanded, event, feedback, 500.dp),
                        actions = BuilderPreviewActions({ expanded = it }, { event = it }, {}),
                        scrollState = rememberScrollState(),
                    )
                }
            }
        }
        val views = compose.onNodeWithText(context.getString(R.string.preview_all_views))
        val test = compose.onNodeWithText(context.getString(R.string.preview_test_interaction))
        val live = compose.onNodeWithTag("builder_preview_live_events")
        views.assertIsSelected()
        live.assertDoesNotExist()
        test.performClick().assertIsSelected()
        live.performScrollTo().assertIsOff().performClick().assertIsOn()
        views.performScrollTo().performClick().assertIsSelected()
        live.assertDoesNotExist()
        test.performScrollTo().performClick()
        live.performScrollTo().assertIsOff()
    }

    @Test
    fun untouchedDraftHasTheSameNonInteractiveDotInCollapsedGalleryAndTestViews() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val config = mutableStateOf(NeslandBuilderDefaults.freshFields("item"))
        val feedback = BuilderFeedback(emptyList(), emptyList(), emptyList())
        val callbacks = mutableListOf<String>()
        compose.setContent {
            var expanded by remember { mutableStateOf(false) }
            var event by remember { mutableStateOf<String?>(null) }
            EssentialsTheme(darkTheme = false) {
                Box(Modifier.size(320.dp, 600.dp)) {
                    BuilderPreviewPanel(
                        model = BuilderPreviewModel("item", config.value, expanded, event, feedback, 500.dp),
                        actions = BuilderPreviewActions({ expanded = it }, {
                            event = it
                            if (it.isNotBlank()) callbacks += it
                        }, {}),
                        scrollState = rememberScrollState(),
                    )
                }
            }
        }
        val dot = compose.onNodeWithTag("empty_compact_preview_dot", useUnmergedTree = true)
        val collapsedBounds = dot.assertIsDisplayed().getUnclippedBoundsInRoot()
        compose.onNodeWithTag("builder_inline_preview").performClick()
        compose.onNodeWithText(context.getString(R.string.preview_all_views)).assertIsSelected()
        val galleryBounds = dot.assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(collapsedBounds.right - collapsedBounds.left, galleryBounds.right - galleryBounds.left)
        assertEquals(collapsedBounds.bottom - collapsedBounds.top, galleryBounds.bottom - galleryBounds.top)
        dot.assertHasNoClickAction()
        dot.performTouchInput { click() }
        compose.onNodeWithText(context.getString(R.string.preview_all_views)).assertIsSelected()
        compose.onNodeWithText(context.getString(R.string.preview_test_interaction)).performClick()
        dot.assertIsDisplayed().assertHasNoClickAction()
        dot.performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(emptyList<String>(), callbacks) }

        compose.onNodeWithText(context.getString(R.string.preview_all_views)).performClick()
        compose.runOnIdle { config.value = config.value + ("text" to "Example") }
        dot.assertDoesNotExist()
        compose.onNodeWithText("Example").assertIsDisplayed()
        compose.runOnIdle { config.value = mapOf("compact_visible" to "false", "line_visible" to "false") }
        dot.assertDoesNotExist()
        compose.runOnIdle { config.value = mapOf("line_visible" to "true", "line_start" to "Details") }
        dot.assertDoesNotExist()
        compose.onNodeWithText("Details").assertIsDisplayed()
    }
}
