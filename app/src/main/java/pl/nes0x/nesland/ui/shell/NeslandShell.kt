package pl.nes0x.nesland.ui.shell


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.sameerasw.essentials.SettingsContent
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.ui.modifiers.LocalCopyLinkPage
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.LocalWhatsNewScope
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import com.sameerasw.essentials.ui.navigation.ShellLinkRequest
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.builder.CardStudioScreen
import pl.nes0x.taskerislandintegration.builder.BuilderLink
import com.sameerasw.essentials.ui.navigation.Destinations
import pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.design.LocalRootNavigationSwipe
import pl.nes0x.nesland.ui.design.NavigationSwipeActions
import com.sameerasw.essentials.utils.HapticUtil

internal const val BUILDER_DIAGNOSTICS_LINK = "builder_diagnostics"

/**
 * Top-level Nesland scaffold with the docked floating navigation bar.
 * Tab state is saveable and each tab keeps its own scroll and form state.
 * Tools are hidden on the dock until enabled in Settings.
 *
 * Back order at Home: builder steps -> builder exit -> home tab.
 * The builder replaces the shell dock with its own dock until it closes.
 */
@Composable
fun NeslandShell(
    viewModel: MainViewModel,
    onOpenFeature: (String) -> Unit,
    onOpenSearchTarget: (DeepLinkTarget) -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenEssentialsMigration: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: NeslandTab = NeslandTab.ISLAND,
    linkRequest: ShellLinkRequest? = null,
    onLinkHandled: () -> Unit = {},
    navigationActive: Boolean = true,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var selectedName by rememberSaveable { mutableStateOf(initialTab.name) }
    var previousTabName by rememberSaveable {
        mutableStateOf(if (initialTab == NeslandTab.BUILDER) NeslandTab.ISLAND.name else initialTab.name)
    }
    val showTools = viewModel.showTools.value
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val dockBottomInset = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateBottomPadding()
    val searchBottomInset = NeslandTokens.DockItemHeight + dockBottomInset + 4.dp
    val dockWithSearchInset = maxOf(NeslandTokens.DockContentInset, searchBottomInset + 48.dp + 16.dp)
    var linkHighlight by rememberSaveable { mutableStateOf<String?>(null) }
    var builderLinkKey by rememberSaveable { mutableStateOf<String?>(null) }
    var linkPermissionExpanded by rememberSaveable { mutableStateOf(false) }
    var temporaryTools by rememberSaveable { mutableStateOf(false) }
    val restored = NeslandTab.restore(selectedName)
    val selected = if (restored == NeslandTab.TOOLS && !showTools && !temporaryTools) NeslandTab.SETTINGS else restored
    var builderMounted by rememberSaveable { mutableStateOf(selected == NeslandTab.BUILDER) }
    if (selected == NeslandTab.BUILDER) builderMounted = true
    val stateHolder = rememberSaveableStateHolder()
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val contentPadding = PaddingValues(
        top = topInset,
        bottom = dockWithSearchInset,
        start = NeslandTokens.ScreenPadding,
        end = NeslandTokens.ScreenPadding,
    )
    fun select(tab: NeslandTab) {
        linkHighlight = null
        builderLinkKey = null
        linkPermissionExpanded = false
        if (tab != NeslandTab.TOOLS) temporaryTools = false
        if (tab == NeslandTab.BUILDER) {
            if (selected != NeslandTab.BUILDER) previousTabName = selected.name
        } else {
            previousTabName = tab.name
        }
        selectedName = tab.name
    }
    fun exitTab(): NeslandTab =
        NeslandTab.restore(previousTabName).takeIf { it != NeslandTab.BUILDER } ?: NeslandTab.ISLAND

    fun swipeTo(tab: NeslandTab) {
        HapticUtil.performUIHaptic(view)
        select(tab)
    }
    val rootSwipe = if (navigationActive && viewModel.isSwipeTabsEnabled.value && !searchOpen && !imeVisible) {
        NavigationSwipeActions(
            previous = NeslandTab.swipeNeighbor(selected, showTools || temporaryTools, forward = false)?.let { tab -> { swipeTo(tab) } },
            next = NeslandTab.swipeNeighbor(selected, showTools || temporaryTools, forward = true)?.let { tab -> { swipeTo(tab) } },
        )
    } else null

    LaunchedEffect(selected) {
        if (selected != NeslandTab.ISLAND && pl.nes0x.nesland.playground.IslandPlayground.active.value) {
            pl.nes0x.nesland.playground.IslandPlayground.stop()
            viewModel.check(context)
        }
    }

    LaunchedEffect(linkRequest) {
        linkRequest?.let { request ->
            temporaryTools = request.tab == NeslandTab.TOOLS && !showTools
            val diagnostics = request.tab == NeslandTab.BUILDER && request.key == BUILDER_DIAGNOSTICS_LINK
            select(if (diagnostics) NeslandTab.ISLAND else request.tab)
            builderLinkKey = request.key.takeIf { request.tab == NeslandTab.BUILDER && !diagnostics }
            linkHighlight = request.key.takeUnless { request.tab == NeslandTab.BUILDER }
            linkPermissionExpanded = request.expandPermissions
            onLinkHandled()
            if (diagnostics) Destinations.openFeature(context, ISLAND_ISSUES_FEATURE_ID)
        }
    }
    LaunchedEffect(showTools, selected, temporaryTools) {
        if (!showTools && selected == NeslandTab.TOOLS && !temporaryTools) select(NeslandTab.SETTINGS)
    }

    // Outer back layers are declared first so inner screens register later and win.
    PredictiveBackAction(
        enabled = navigationActive && selected != NeslandTab.BUILDER && selected != NeslandTab.ISLAND,
    ) { select(NeslandTab.ISLAND) }

    Box(modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 24 }) togetherWith fadeOut(tween(140))
            },
            contentKey = { it.name },
            label = "nesland_tab_content",
            modifier = Modifier.fillMaxSize(),
        ) { tab ->
            stateHolder.SaveableStateProvider(tab.name) {
                CompositionLocalProvider(
                    LocalCopyLinkPage provides DeepLinkTarget.Shell(tab),
                    LocalHighlightSetting provides linkHighlight.takeIf { selected == tab },
                    LocalWhatsNewScope provides WhatsNewRegistry.scope(tab),
                    LocalRootNavigationSwipe provides rootSwipe.takeIf { selected == tab },
                ) {
                when (tab) {
                    NeslandTab.ISLAND -> IslandTabScreen(
                        viewModel = viewModel,
                        contentPadding = contentPadding,
                        onOpenFeature = onOpenFeature,
                    )

                    // The Builder is composed separately so its draft survives tab switches.
                    NeslandTab.BUILDER -> Box(Modifier.fillMaxSize())

                    NeslandTab.INTEGRATIONS -> IntegrationsTabScreen(
                        contentPadding = contentPadding,
                    )

                    NeslandTab.TOOLS -> ToolsTabScreen(
                        viewModel = viewModel,
                        contentPadding = contentPadding,
                        onOpenFeature = onOpenFeature,
                    )

                    NeslandTab.SETTINGS -> SettingsContent(
                        viewModel = viewModel,
                        contentPadding = PaddingValues(
                            top = topInset,
                            bottom = dockWithSearchInset,
                        ),
                        modifier = Modifier.fillMaxSize(),
                        highlightSetting = linkHighlight.takeIf { selected == tab },
                        expandPermissionsInitial = linkPermissionExpanded,
                        onOpenTutorial = onOpenTutorial,
                        onOpenEssentialsMigration = onOpenEssentialsMigration,
                    )
                }
                }
            }
        }
        if (builderMounted) {
            val builderActive = selected == NeslandTab.BUILDER
            Box(
                Modifier.then(
                    if (builderActive) Modifier.fillMaxSize() else Modifier.size(0.dp),
                ),
            ) {
                CompositionLocalProvider(
                    LocalCopyLinkPage provides DeepLinkTarget.Shell(NeslandTab.BUILDER),
                    LocalWhatsNewScope provides WhatsNewRegistry.BUILDER,
                ) {
                    CardStudioScreen(
                        isActive = builderActive && navigationActive,
                        onClose = { select(exitTab()) },
                        embedded = true,
                        linkDestination = BuilderLink.parse(builderLinkKey),
                        onLinkHandled = { builderLinkKey = null },
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = !imeVisible && selected != NeslandTab.BUILDER,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = NeslandTokens.ScreenPadding, bottom = searchBottomInset)
                .zIndex(2f),
        ) {
            SmallFloatingActionButton(onClick = { searchOpen = true }) {
                Icon(
                    painterResource(R.drawable.rounded_search_24),
                    contentDescription = stringResource(R.string.ux_search_title),
                )
            }
        }
        if (searchOpen) {
            NeslandSettingsSearch(
                viewModel = viewModel,
                onDismiss = { searchOpen = false },
                onOpen = onOpenSearchTarget,
            )
        }
        AnimatedVisibility(
            visible = !imeVisible && selected != NeslandTab.BUILDER,
            enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { it },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it },
            modifier = Modifier.align(Alignment.BottomCenter).zIndex(2f),
        ) {
            CompositionLocalProvider(LocalRootNavigationSwipe provides rootSwipe) {
                NeslandDockBar(selected = selected, onSelect = ::select, showTools = showTools || temporaryTools)
            }
        }
    }
}
