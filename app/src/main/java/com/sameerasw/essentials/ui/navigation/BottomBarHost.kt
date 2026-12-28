package com.sameerasw.essentials.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.text.input.TextFieldState

data class BottomBarSearch(
    val state: TextFieldState,
    val placeholder: String,
    val onClose: () -> Unit,
)

data class BottomBarSpec(
    val title: String,
    val isBeta: Boolean = false,
    val onBack: () -> Unit,
    val fabIconRes: Int? = null,
    val fabAction: (() -> Unit)? = null,
    @androidx.annotation.StringRes val fabContentDescriptionRes: Int? = null,
    val onHelpClick: (() -> Unit)? = null,
    val search: BottomBarSearch? = null,
    val hidden: Boolean = false,
    val onCopyLink: (() -> Unit)? = null,
    val titleRes: Int? = null,
)

@Stable
class BottomBarHost {
    private val specs = mutableStateMapOf<AppRoute, BottomBarSpec>()

    // Each gesture driver updates only its route; a disposed child cannot reset its parent.
    private val routeDismissProgress = mutableStateMapOf<AppRoute, Float>()

    fun dismissProgressFor(route: AppRoute): Float = routeDismissProgress[route] ?: 0f

    internal fun setDismissProgress(route: AppRoute, value: Float) {
        if (value <= 0f) routeDismissProgress.remove(route) else routeDismissProgress[route] = value
    }

    fun specFor(route: AppRoute): BottomBarSpec? = specs[route]

    internal fun set(
        route: AppRoute,
        spec: BottomBarSpec,
    ) {
        specs[route] = spec
    }

    internal fun clear(route: AppRoute) {
        specs.remove(route)
        routeDismissProgress.remove(route)
    }
}

val LocalBottomBarHost = staticCompositionLocalOf<BottomBarHost?> { null }

/** Rule screens in NavDisplay register their dock with the same host as feature settings. */
val LocalHostedDetailRoute = staticCompositionLocalOf<AppRoute.HostedDetailPage?> { null }

@Composable
fun HostedDetailRoute(
    route: AppRoute.HostedDetailPage,
    backStack: List<AppRoute>,
    lastNavWasPop: Boolean,
    content: @Composable () -> Unit,
) {
    UnderlayTransition(route, backStack, lastNavWasPop) {
        androidx.compose.runtime.CompositionLocalProvider(LocalHostedDetailRoute provides route) {
            content()
        }
    }
}

@Composable
fun ProvideBottomBar(
    route: AppRoute,
    spec: BottomBarSpec,
) {
    val host = LocalBottomBarHost.current ?: return
    SideEffect { host.set(route, spec) }
    DisposableEffect(host, route) {
        onDispose { host.clear(route) }
    }
}
