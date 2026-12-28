package pl.nes0x.nesland.ui.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertTrue
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R
import pl.nes0x.nesland.config.NeslandPreset
import pl.nes0x.nesland.config.presetIslandExample

@RunWith(AndroidJUnit4::class)
class TutorialPreviewMotionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun presetOverviewExpandsUsingSameRuntimeAndCanCollapse() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TutorialRuntimeIsland(presetIslandExample(NeslandPreset.DAILY))
                }
            }
        }
        val viewport = compose.onNodeWithTag("tutorial_runtime_island_viewport")
        val initial = viewport.getUnclippedBoundsInRoot().let { (it.bottom - it.top).value }
        compose.onNodeWithText(context.getString(R.string.tutorial_sample_show_overview)).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.tutorial_stage_expanded)).assertExists()
        val expanded = viewport.getUnclippedBoundsInRoot().let { (it.bottom - it.top).value }
        assertTrue(expanded > initial)
        compose.onNodeWithText(context.getString(R.string.tutorial_collapse_action)).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.tutorial_stage_compact)).assertExists()
    }

    @Test
    fun tutorialContainerGrowsAndShrinksThroughIntermediateHeights() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TutorialRuntimeIsland(TutorialIslandExample.Creator())
                }
            }
        }
        val viewport = compose.onNodeWithTag("tutorial_runtime_island_viewport")
        fun height() = viewport.getUnclippedBoundsInRoot().let { (it.bottom - it.top).value }
        val initial = height()
        val surface = compose.onNodeWithTag("isolated_preview_surface", useUnmergedTree = true)
        fun centered() {
            val outer = viewport.getUnclippedBoundsInRoot()
            val inner = surface.getUnclippedBoundsInRoot()
            val delta = (inner.left.value + inner.right.value - outer.left.value - outer.right.value) / 2f
            assertTrue("Preview moved horizontally: $delta dp", abs(delta) < 3f)
        }
        centered()
        val expand = compose.onNodeWithText(context.getString(R.string.tutorial_expand_action))
        compose.mainClock.autoAdvance = false
        expand.performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        assertTrue(height() > initial && height() < 330f)
        centered()
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        val expanded = height()
        assertTrue(expanded > initial)
        centered()
        compose.onNodeWithText(context.getString(R.string.tutorial_collapse_action)).performClick()
        var observedIntermediate = false
        repeat(30) {
            compose.mainClock.advanceTimeBy(50)
            compose.waitForIdle()
            centered()
            val current = height()
            if (current < expanded - 1f && current > initial + 1f) observedIntermediate = true
        }
        assertTrue(observedIntermediate)
        assertTrue(abs(height() - initial) < 2f)
    }
}
