package pl.nes0x.nesland.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

internal enum class WelcomePage { Landing, Migration, Tutorial }

internal data class WelcomePosition(
    val page: WelcomePage,
    val step: TutorialStep = TutorialStep.PRESETS,
) {
    /** Null leaves a replay; first run returns to its landing screen. */
    fun previous(entry: WelcomeEntry): WelcomePosition? = when (page) {
        WelcomePage.Tutorial -> step.previous()?.let { copy(step = it) }
            ?: WelcomePosition(WelcomePage.Landing).takeIf { entry == WelcomeEntry.FirstRun }
        WelcomePage.Migration -> WelcomePosition(WelcomePage.Landing).takeIf { entry == WelcomeEntry.FirstRun }
        WelcomePage.Landing -> null
    }

    fun next(): WelcomePosition? = step.next()?.let { copy(step = it) }.takeIf { page == WelcomePage.Tutorial }

    companion object {
        fun initial(entry: WelcomeEntry) = WelcomePosition(when (entry) {
            WelcomeEntry.FirstRun -> WelcomePage.Landing
            WelcomeEntry.Migration -> WelcomePage.Migration
            WelcomeEntry.Tutorial -> WelcomePage.Tutorial
        })
    }
}

/** Single saveable owner for both the tutorial dock and system/underlay Back dispatch. */
@Stable
internal class WelcomeNavigationState(
    val entry: WelcomeEntry,
    initial: WelcomePosition = WelcomePosition.initial(entry),
) {
    var position by mutableStateOf(initial)
        private set
    val page get() = position.page
    val step get() = position.step

    fun openMigration() { position = WelcomePosition(WelcomePage.Migration) }
    fun openTutorial() { position = WelcomePosition(WelcomePage.Tutorial) }

    fun back(): Boolean = position.previous(entry)?.let { position = it; true } ?: false
    fun next(): Boolean = position.next()?.let { position = it; true } ?: false
}

@Composable
internal fun rememberWelcomeNavigation(entry: WelcomeEntry): WelcomeNavigationState =
    rememberSaveable(entry.name, saver = listSaver(
        save = { state: WelcomeNavigationState -> listOf(state.page.name, state.step.name) },
        restore = { values: List<String> ->
            val page = WelcomePage.entries.firstOrNull { it.name == values.getOrNull(0) }
            val step = TutorialStep.entries.firstOrNull { it.name == values.getOrNull(1) }
            WelcomeNavigationState(entry, if (page == null) WelcomePosition.initial(entry) else WelcomePosition(page, step ?: TutorialStep.PRESETS))
        },
    )) { WelcomeNavigationState(entry) }

/** Committed Android system gesture/button and fallback share the navigation reducer. */
@Composable
internal fun TutorialBackHandler(navigation: WelcomeNavigationState, onExit: () -> Unit) {
    androidx.activity.compose.BackHandler { if (!navigation.back()) onExit() }
}
