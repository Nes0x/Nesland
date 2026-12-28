package pl.nes0x.nesland.ui.onboarding

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TutorialBackHandlerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun androidBackDispatchWalksStepsAndExitsReplayOnlyAtTheStart() {
        val navigation = WelcomeNavigationState(WelcomeEntry.Tutorial, WelcomePosition(WelcomePage.Tutorial, TutorialStep.ACCESS_BAR))
        var exits = 0
        lateinit var dispatcher: OnBackPressedDispatcher
        compose.setContent {
            val lifecycleOwner = LocalLifecycleOwner.current
            val backDispatcher = remember { OnBackPressedDispatcher() }
            val owner = remember(lifecycleOwner) {
                object : OnBackPressedDispatcherOwner {
                    override val lifecycle get() = lifecycleOwner.lifecycle
                    override val onBackPressedDispatcher = backDispatcher
                }
            }
            SideEffect { dispatcher = backDispatcher }
            CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides owner) {
                TutorialBackHandler(navigation) { exits++ }
            }
        }
        compose.runOnIdle {
            dispatcher.onBackPressed()
            assertEquals(TutorialStep.DOCK, navigation.step)
            assertEquals(0, exits)
            dispatcher.onBackPressed()
            assertEquals(TutorialStep.PRESETS, navigation.step)
            assertEquals(0, exits)
            dispatcher.onBackPressed()
            assertEquals(1, exits)
        }
    }
}
