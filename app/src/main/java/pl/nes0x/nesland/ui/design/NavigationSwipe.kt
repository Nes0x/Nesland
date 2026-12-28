package pl.nes0x.nesland.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.data.repository.SettingsRepository
import kotlinx.coroutines.flow.collect
import pl.nes0x.taskerislandintegration.builder.builderStepSwipe

internal enum class NavigationSwipePreference(
    val key: String,
    val read: (SettingsRepository) -> Boolean,
) {
    APP(SettingsRepository.KEY_SWIPE_TABS, SettingsRepository::isAppNavigationSwipeEnabled),
    CREATOR(SettingsRepository.KEY_BUILDER_STEP_SWIPE, SettingsRepository::isBuilderStepSwipeEnabled),
}

/** The standalone Tasker editor and rule editor may not share the main Activity's ViewModel. */
@Composable
internal fun rememberNavigationSwipeEnabled(
    preference: NavigationSwipePreference,
    repository: SettingsRepository? = null,
): Boolean {
    val context = LocalContext.current
    val settings = remember(context, repository) { repository ?: SettingsRepository(context) }
    val enabled by produceState(preference.read(settings), settings, preference) {
        value = preference.read(settings)
        settings.observeKeyChanges().collect { key ->
            if (key == null || key == preference.key) value = preference.read(settings)
        }
    }
    return enabled
}

internal data class NavigationSwipeActions(
    val previous: (() -> Unit)?,
    val next: (() -> Unit)?,
)

/**
 * Full navigation surfaces share the Creator's existing axis lock, touch slop, threshold,
 * child motion consumption and layout direction. Missing neighbors never save or exit.
 * Install on the common active step/tab surface, not on individual rows. Child gestures retain priority.
 */
@Composable
internal fun Modifier.navigationStepSwipe(actions: NavigationSwipeActions?): Modifier {
    if (actions == null) return this
    return builderStepSwipe(
        previousStep = 0.takeIf { actions.previous != null },
        nextStep = 1.takeIf { actions.next != null },
        enabled = true,
        rejectLongPress = true,
    ) { target ->
        when (target) {
            0 -> actions.previous?.invoke()
            1 -> actions.next?.invoke()
            else -> Unit
        }
    }
}

/** Installed by the active top-level tab content and its dock. Detail routes own their own step actions. */
internal val LocalRootNavigationSwipe = staticCompositionLocalOf<NavigationSwipeActions?> { null }