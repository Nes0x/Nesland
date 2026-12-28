package pl.nes0x.nesland.ui.onboarding

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.data.repository.SettingsRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.ui.design.NavigationSwipePreference
import pl.nes0x.nesland.ui.design.NavigationSwipeActions
import pl.nes0x.nesland.ui.design.LocalRootNavigationSwipe
import pl.nes0x.nesland.ui.design.NeslandRootContent
import pl.nes0x.nesland.ui.design.navigationStepSwipe
import pl.nes0x.nesland.ui.design.rememberNavigationSwipeEnabled

@RunWith(AndroidJUnit4::class)
class NavigationSwipeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun tutorialSwipesRespectIndependentSettingsAndNeverExitAtBoundaries() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = SettingsRepository(object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("navigation_swipe_test_$name", Context.MODE_PRIVATE)
        })
        val navigation = WelcomeNavigationState(WelcomeEntry.Tutorial)
        fun reset() {
            settings.remove(SettingsRepository.KEY_SWIPE_TABS)
            settings.remove(SettingsRepository.KEY_BUILDER_STEP_SWIPE)
        }
        reset()
        try {
            assertTrue(settings.isAppNavigationSwipeEnabled())
            assertTrue(settings.isBuilderStepSwipeEnabled())
            settings.setBuilderStepSwipeEnabled(false)
            assertTrue(settings.isAppNavigationSwipeEnabled())
            compose.setContent {
                MaterialTheme {
                    val enabled = rememberNavigationSwipeEnabled(NavigationSwipePreference.APP, settings)
                    Column {
                        Box(Modifier.size(280.dp, 80.dp)
                            .navigationStepSwipe(navigation.step.navigationSwipeActions(enabled, { navigation.back() }, { navigation.next() }))
                            .testTag("lesson_heading")) { Text(navigation.step.name) }
                        Text(if (enabled) "Swipe enabled" else "Swipe disabled")
                    }
                }
            }
            val heading = compose.onNodeWithTag("lesson_heading")
            heading.performTouchInput { swipeRight() }
            compose.onNodeWithText("PRESETS").assertExists()
            heading.performTouchInput { swipeLeft() }
            compose.onNodeWithText("DOCK").assertExists()
            heading.performTouchInput { swipeRight() }
            compose.onNodeWithText("PRESETS").assertExists()
            compose.runOnIdle { repeat(5) { navigation.next() } }
            heading.performTouchInput { swipeLeft() }
            compose.onNodeWithText("CREATOR").assertExists()
            heading.performTouchInput { swipeRight() }
            compose.onNodeWithText("NOTIFICATIONS").assertExists()
            settings.setAppNavigationSwipeEnabled(false)
            settings.setBuilderStepSwipeEnabled(true)
            assertTrue(settings.isBuilderStepSwipeEnabled())
            compose.waitUntil(5_000) { compose.onAllNodesWithText("Swipe disabled").fetchSemanticsNodes().isNotEmpty() }
            heading.performTouchInput { swipeRight() }
            compose.onNodeWithText("NOTIFICATIONS").assertExists()
        } finally {
            reset()
        }
    }
    @Test
    fun tabContentReceivesSwipeButNestedScrollingKeepsControl() {
        val navigations = mutableIntStateOf(0)
        var clicks = 0
        lateinit var nestedScroll: androidx.compose.foundation.ScrollState
        compose.setContent {
            MaterialTheme {
                nestedScroll = rememberScrollState()
                CompositionLocalProvider(LocalRootNavigationSwipe provides NavigationSwipeActions(
                    previous = { navigations.intValue-- }, next = { navigations.intValue++ },
                )) {
                    NeslandRootContent(PaddingValues(), modifier = Modifier.size(280.dp, 280.dp).testTag("root_content")) {
                        Box(Modifier.fillMaxWidth().height(80.dp).clickable { clicks++ }.testTag("settings_row")) { Text("Setting") }
                        Box(Modifier.fillMaxWidth().height(80.dp).horizontalScroll(nestedScroll).testTag("nested_scroll")) {
                            Box(Modifier.width(640.dp).height(80.dp)) { Text("Scrollable control") }
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("settings_row").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(1, navigations.intValue); assertEquals(0, clicks) }
        compose.onNodeWithTag("nested_scroll").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(1, navigations.intValue); assertTrue(nestedScroll.value > 0) }
        compose.onNodeWithTag("root_content").performTouchInput { swipeUp() }
        compose.runOnIdle { assertEquals(1, navigations.intValue) }
        compose.onNodeWithTag("settings_row").performTouchInput { swipeRight() }
        compose.runOnIdle { assertEquals(0, navigations.intValue); assertEquals(0, clicks) }
    }
}
