/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Core Application Entrypoint
 * File: MainActivity.kt
 * Description: Main application entrypoint for MainActivity.kt.
 */

package com.sameerasw.essentials

import pl.nes0x.nesland.R
import androidx.compose.runtime.collectAsState
import com.sameerasw.essentials.ui.state.WhatsNewState
import com.sameerasw.essentials.ui.theme.UiDesign
import com.sameerasw.essentials.ui.theme.UiDesignState
import com.sameerasw.essentials.ui.theme.fabContentColor
import com.sameerasw.essentials.ui.theme.fabContainerColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.CompositionLocalProvider
import com.sameerasw.essentials.ui.navigation.openFeatureIds
import com.sameerasw.essentials.ui.navigation.LocalSelectedFeatureIds
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import com.sameerasw.essentials.ui.navigation.TwoPaneScene
import com.sameerasw.essentials.ui.navigation.PaneNavigation
import com.sameerasw.essentials.ui.navigation.LocalPaneNavigation
import com.sameerasw.essentials.ui.navigation.rememberPaneLayout
import com.sameerasw.essentials.ui.navigation.TwoPaneSceneStrategy
import com.sameerasw.essentials.ui.navigation.ROUTE_METADATA_KEY
import com.sameerasw.essentials.ui.navigation.UnderlayTransition
import com.sameerasw.essentials.ui.navigation.LocalBottomBarHost
import com.sameerasw.essentials.ui.navigation.BottomBarHost
import com.sameerasw.essentials.ui.navigation.AppRoutes
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.deeplink.DeepLinks
import com.sameerasw.essentials.ui.navigation.AppRoute
import com.sameerasw.essentials.ui.navigation.BottomBarSpec
import com.sameerasw.essentials.ui.navigation.ProvideBottomBar
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.sameerasw.essentials.ui.navigation.AppNavigationViewModel
import com.sameerasw.essentials.ui.navigation.AppNavTransitions
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.sameerasw.essentials.ui.features.display.IslandRuleList
import com.sameerasw.essentials.ui.features.display.IslandRuleDefaultsScreen
import com.sameerasw.essentials.ui.features.display.IslandRuleTimingScreen
import com.sameerasw.essentials.ui.features.display.IslandRuleCheckScreen
import com.sameerasw.essentials.ui.features.display.IslandRuleScreen
import com.sameerasw.essentials.ui.features.display.IslandSourcesPage
import com.sameerasw.essentials.ui.features.display.IslandRuleSourceScreen
import android.animation.ObjectAnimator
import android.content.Intent
import android.net.Uri
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.animation.PathInterpolator
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.input.clearText
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Badge
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.clearAndSetSemantics
import pl.nes0x.nesland.ui.onboarding.NeslandWelcomeFlow
import pl.nes0x.nesland.ui.onboarding.WelcomeEntry
import pl.nes0x.nesland.ui.onboarding.WelcomePage
import pl.nes0x.nesland.ui.onboarding.rememberWelcomeNavigation
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.DIYTabs
import com.sameerasw.essentials.ui.activities.YourAndroidContent
import com.sameerasw.essentials.ui.components.SplashLogoHandoff
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.essentials.ui.composables.SetupFeatures
import pl.nes0x.nesland.ui.design.NeslandWhatsNewSheet
import com.sameerasw.essentials.domain.registry.TabHelpFeatures
import com.sameerasw.essentials.ui.core.sheets.GitHubAuthSheet
import com.sameerasw.essentials.ui.core.sheets.InstructionsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.PrankBottomSheet
import com.sameerasw.essentials.ui.core.sheets.ToolbarConfigBottomSheet
import com.sameerasw.essentials.ui.core.sheets.UpdateBottomSheet
import com.sameerasw.essentials.ui.modifiers.edgeScrim
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.ui.components.TourAnchor
import com.sameerasw.essentials.ui.state.AppTour
import com.sameerasw.essentials.ui.state.TourStep
import com.sameerasw.essentials.viewmodels.GitHubAuthViewModel
import com.sameerasw.essentials.viewmodels.LocationReachedViewModel
import com.sameerasw.essentials.viewmodels.MainViewModel
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import pl.nes0x.nesland.playground.IslandPlayground

private const val SPLASH_LOGO_MIN_MS = 1450L
private const val SPLASH_EXIT_MS = 700L

class MainActivity : AppCompatActivity() {
    val viewModel: MainViewModel by viewModels()
    val locationViewModel: LocationReachedViewModel by viewModels()
    val gitHubAuthViewModel: GitHubAuthViewModel by viewModels()
    private val navViewModel: AppNavigationViewModel by viewModels()
    private val bottomBarHost = BottomBarHost()
    private var isAppReady = false
    private var showUpdateSheet by mutableStateOf(false)
    private var pendingDeepLink: DeepLinkTarget? = null
    private val splashLogoHandoff = SplashLogoHandoff()

    @OptIn(ExperimentalSharedTransitionApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // Install and configure the splash screen
        val splashStart = SystemClock.uptimeMillis()
        val splashScreen = installSplashScreen()
        val splashMinMs = if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) SPLASH_LOGO_MIN_MS else 0L

        WindowCompat.setDecorFitsSystemWindows(window, false)
        super.onCreate(savedInstanceState)
        showUpdateSheet = savedInstanceState?.getBoolean("show_update_sheet")
            ?: intent.getBooleanExtra("show_update_sheet", false)
        enableEdgeToEdge()
        com.sameerasw.essentials.utils.ShortcutUtil
            .updateLauncherDynamicShortcuts(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        // Keep splash screen visible while app is loading
        splashScreen.setKeepOnScreenCondition {
            !isAppReady || SystemClock.uptimeMillis() - splashStart < splashMinMs
        }

        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            try {
                val splashScreenView = splashScreenViewProvider.view
                val splashIcon =
                    try {
                        splashScreenViewProvider.iconView
                    } catch (e: Exception) {
                        null
                    }

                val exitInterpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
                val fadeOut =
                    ObjectAnimator.ofFloat(splashScreenView, "alpha", 1f, 0f).apply {
                        interpolator = exitInterpolator
                        duration = SPLASH_EXIT_MS
                    }
                fadeOut.doOnEnd {
                    splashScreenViewProvider.remove()
                    // Re-apply after removal, splash cleanup can reset it
                    enableEdgeToEdge()
                }

                val handedOff =
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        splashIcon != null &&
                        splashLogoHandoff.animate(splashScreenViewProvider, splashIcon, SPLASH_EXIT_MS) {
                            splashScreenViewProvider.remove()
                            enableEdgeToEdge()
                        }
                if (handedOff) return@setOnExitAnimationListener

                // Some OEMs (One UI 8, Xiaomi on Android 16) don't provide iconView
                try {
                    @Suppress("SENSELESS_COMPARISON")
                    if (splashIcon != null) {
                        splashIcon
                            .animate()
                            .scaleX(1.25f)
                            .scaleY(1.25f)
                            .setInterpolator(exitInterpolator)
                            .setDuration(SPLASH_EXIT_MS)
                            .start()
                    } else {
                        Log.w("SplashScreen", "iconView is null - OEM device detected")
                    }
                } catch (e: NullPointerException) {
                    Log.w("SplashScreen", "NullPointerException on iconView animation - likely OEM device", e)
                }

                fadeOut.start()
            } catch (e: Exception) {
                Log.e("SplashScreen", "Exception during splash screen animation", e)
                try {
                    splashScreenViewProvider.remove()
                } catch (e2: Exception) {
                    Log.e("SplashScreen", "Exception during splash screen removal", e2)
                }
            }
        }

        Log.d("MainActivity", "onCreate with action: ${intent?.action}")
        if (savedInstanceState == null) {
            AppRoutes.fromIntent(intent)?.let { navViewModel.navigate(it) }
            queueDeepLink(intent)
        }
        handleLocationIntent(intent)

        // Initialize viewModel state early for correct initial composition
        viewModel.check(this)
        AppTour.init(viewModel.settingsRepository)
        // The overlay can end a session without the user touching the switch.
        // A background activity already refreshes from disk on its next resume.
        lifecycleScope.launch {
            IslandPlayground.active.drop(1).collect { active ->
                if (!active && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    viewModel.check(this@MainActivity)
                }
            }
        }
        setContent {
            val isPitchBlackThemeEnabled by viewModel.isPitchBlackThemeEnabled
            val isSwipeTabsEnabled by viewModel.isSwipeTabsEnabled
            EssentialsTheme(pitchBlackTheme = isPitchBlackThemeEnabled) {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sameerasw.essentials.ui.state.LocalMenuStateManager provides
                        remember {
                            com.sameerasw.essentials.ui.state
                                .MenuStateManager()
                        },
                    LocalBottomBarHost provides bottomBarHost,
                    LocalPaneNavigation provides
                        remember {
                            PaneNavigation(
                                pop = { navViewModel.pop() },
                                lastNavWasPop = { navViewModel.lastNavWasPop },
                                navigate = navViewModel::navigate,
                            )
                        },
                ) {
                    val backStack = navViewModel.backStack
                    LaunchedEffect(backStack.lastOrNull()) {
                        val target = backStack.lastOrNull()
                        val inIsland = target == AppRoute.Home || target is AppRoute.IslandRulePage ||
                            (target is AppRoute.FeatureSettings &&
                                (target.featureId == "Island" || target.featureId in com.sameerasw.essentials.ui.features.display.ISLAND_SUB_PAGE_IDS))
                        if (!inIsland && IslandPlayground.active.value) {
                            IslandPlayground.stop()
                        }
                    }
                    val topRoute = backStack.lastOrNull() ?: AppRoute.Home
                    val isAtHome = backStack.size <= 1
                    val paneLayout = rememberPaneLayout()
                    val paneStrategy = remember(paneLayout) { TwoPaneSceneStrategy(paneLayout) }
                    navViewModel.isTwoPane = paneLayout != null
                    val barRoute = topRoute
                    val barAtHome = barRoute is AppRoute.Home
                    val context = LocalContext.current
                    val view = LocalView.current
                    try {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    } catch (_: Exception) {
                        stringResource(R.string.label_unknown)
                    }

                    var showInstructionsSheet by remember { mutableStateOf(false) }
                    val updateInfo by viewModel.updateInfo
                    val isUpdateAvailable by viewModel.isUpdateAvailable

                    var showGitHubAuthSheet by remember { mutableStateOf(false) }
                    var showToolbarConfigSheet by remember { mutableStateOf(false) }
                    if (showToolbarConfigSheet) {
                        ToolbarConfigBottomSheet(
                            viewModel = viewModel,
                            onDismissRequest = { showToolbarConfigSheet = false },
                        )
                    }
                    var isSearchActive by remember { mutableStateOf(false) }
                    val gitHubToken by viewModel.gitHubToken
                    val gitHubUser by gitHubAuthViewModel.currentUser
                    val isOnboardingCompleted by viewModel.isOnboardingCompleted
                    val isWhatsNewVisible by viewModel.isWhatsNewVisible
                    var replayEntry by rememberSaveable { mutableStateOf<String?>(null) }
                    val welcomeEntry = if (!isOnboardingCompleted) WelcomeEntry.FirstRun else replayEntry?.let { WelcomeEntry.valueOf(it) }
                    val welcomeNavigation = welcomeEntry?.let { rememberWelcomeNavigation(it) }

                    LaunchedEffect(Unit) {
                        gitHubAuthViewModel.loadCachedUser(context)
                    }

                    LaunchedEffect(gitHubToken) {
                        if (gitHubToken != null && gitHubUser == null) {
                            gitHubAuthViewModel.loadUser(gitHubToken!!, context)
                        }
                    }

                    // Preserve the existing permission flow, but do not interrupt first-run setup.
                    LaunchedEffect(isOnboardingCompleted) {
                        if (isOnboardingCompleted && !viewModel.isPostNotificationsEnabled.value) {
                            viewModel.requestNotificationPermission(this@MainActivity)
                        }
                    }
                    LaunchedEffect(isOnboardingCompleted, showUpdateSheet) {
                        if (isOnboardingCompleted && !viewModel.isUpdateAvailable.value) {
                            viewModel.checkForUpdates(context)
                        }
                    }

                    val toolbarTabs by viewModel.toolbarTabs
                    val tabs = remember(toolbarTabs) {
                        DIYTabs.toolbarTabs(toolbarTabs)
                    }
                    val currentTabs by rememberUpdatedState(tabs)

                    val defaultTab by viewModel.defaultTab
                    val initialPage =
                        remember(tabs, defaultTab) {
                            val index = tabs.indexOf(defaultTab)
                            if (index != -1) index else 0
                        }
                    val pagerState =
                        rememberPagerState(
                            initialPage = initialPage,
                            pageCount = { currentTabs.size },
                        )
                    val shownTabs = remember { TabsHolder(tabs) }
                    if (shownTabs.tabs != tabs) {
                        val previousTab = shownTabs.tabs.getOrNull(pagerState.currentPage)
                        shownTabs.tabs = tabs
                        val newIndex = previousTab?.let { tabs.indexOf(it) } ?: -1
                        pagerState.requestScrollToPage(if (newIndex != -1) newIndex else 0)
                    }
                    val tabSwitchProgress = remember { Animatable(1f) }
                    var tabSwitchDirection by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
                    val jumpToTab: suspend (Int) -> Unit = { target ->
                        val current = pagerState.currentPage
                        if (kotlin.math.abs(target - current) <= 1) {
                            pagerState.animateScrollToPage(target)
                        } else {
                            tabSwitchDirection = if (target > current) 1f else -1f
                            tabSwitchProgress.snapTo(0f)
                            pagerState.scrollToPage(target)
                            tabSwitchProgress.animateTo(
                                1f,
                                androidx.compose.animation.core.spring(
                                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                    }
                    LaunchedEffect(navViewModel.pendingTab) {
                        navViewModel.pendingTab?.let { tab ->
                            val index = tabs.indexOf(tab)
                            if (index != -1) jumpToTab(index) else navViewModel.navigate(AppRoute.TabPage(tab))
                            navViewModel.pendingTab = null
                        }
                    }

                    LaunchedEffect(intent) {
                        intent?.getStringExtra("target_tab")?.let { tabName ->
                            try {
                                val tab = DIYTabs.valueOf(tabName)
                                val index = tabs.indexOf(tab)
                                if (index != -1) pagerState.scrollToPage(index)
                                else navViewModel.navigate(AppRoute.TabPage(tab))
                                intent.removeExtra("target_tab")
                            } catch (e: Exception) {
                                // Ignore
                            }
                        }
                    }

                    // Haptic feedback on tab page change
                    LaunchedEffect(pagerState) {
                        var isFirst = true
                        snapshotFlow { pagerState.currentPage }
                            .collect {
                                if (isFirst) {
                                    isFirst = false
                                } else if (isSwipeTabsEnabled) {
                                    HapticUtil.performHeavyHaptic(view)
                                }
                            }
                    }

                    // Bucketed rumble haptic while swiping between tabs
                    var lastSwipeHapticBucket by androidx.compose.runtime.mutableIntStateOf(0)
                    LaunchedEffect(pagerState) {
                        snapshotFlow { pagerState.currentPageOffsetFraction }
                            .collect { offset ->
                                if (!isSwipeTabsEnabled) return@collect
                                val fraction = kotlin.math.abs(offset)
                                val currentBucket = (fraction * 10).toInt()
                                if (currentBucket != lastSwipeHapticBucket) {
                                    if (fraction > 0f) {
                                        HapticUtil.performSliderHaptic(view)
                                    }
                                    lastSwipeHapticBucket = currentBucket
                                }
                            }
                    }
                    val backProgress = remember { Animatable(0f) }
                    val scope = rememberCoroutineScope()

                    // Handle predictive back button for tab navigation
                    PredictiveBackHandler(enabled = welcomeNavigation == null && isAtHome && pagerState.currentPage != initialPage) { progress ->
                        try {
                            progress.collect { backEvent ->
                                backProgress.snapTo(backEvent.progress)
                            }
                            scope.launch {
                                jumpToTab(initialPage)
                            }
                            scope.launch {
                                backProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 400),
                                )
                            }
                        } catch (e: java.util.concurrent.CancellationException) {
                            scope.launch {
                                backProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 300),
                                )
                            }
                        }
                    }

                    if (isOnboardingCompleted && welcomeEntry == null && showUpdateSheet) {
                        UpdateBottomSheet(
                            updateInfo = updateInfo,
                            isChecking = viewModel.isCheckingUpdate.value,
                            onDismissRequest = { showUpdateSheet = false },
                        )
                    }

                    if (showInstructionsSheet) {
                        InstructionsBottomSheet(
                            onDismissRequest = { showInstructionsSheet = false },
                        )
                    }

                    if (showGitHubAuthSheet) {
                        GitHubAuthSheet(
                            viewModel = gitHubAuthViewModel,
                            onDismissRequest = { showGitHubAuthSheet = false },
                        )
                    }

                    val isAprilFoolsSheetVisible by viewModel.isAprilFoolsSheetVisible
                    val prankSheetState =
                        androidx.compose.material3.rememberModalBottomSheetState(
                            skipPartiallyExpanded = true,
                        )

                    if (isAprilFoolsSheetVisible) {
                        PrankBottomSheet(
                            viewModel = viewModel,
                            sheetState = prankSheetState,
                            onDismissRequest = {
                                viewModel.isAprilFoolsSheetVisible.value = false
                                viewModel.settingsRepository.putBoolean(
                                    SettingsRepository.KEY_APRIL_FOOLS_SHOWN,
                                    true,
                                )
                            },
                        )
                    }

                    val yourAndroidViewModel: com.sameerasw.essentials.ui.activities.YourAndroidViewModel =
                        androidx.lifecycle.viewmodel.compose
                            .viewModel()
                    val deviceInfo = remember { com.sameerasw.essentials.utils.DeviceUtils.getDeviceInfo(context) }
                    var showFabProfileMenu by remember { mutableStateOf(false) }

                    val backupAppListLauncher =
                        rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.CreateDocument("application/json"),
                        ) { uri ->
                            uri?.let { yourAndroidViewModel.exportAppList(context, it) }
                        }

                    val openTab: (DIYTabs) -> Unit = { target ->
                        val tabIndex = tabs.indexOf(target)
                        if (tabIndex != -1) {
                            scope.launch { jumpToTab(tabIndex) }
                        } else {
                            viewModel.onSearchQueryChanged("", context)
                            isSearchActive = false
                            navViewModel.navigate(AppRoute.TabPage(target))
                        }
                    }

                    val tabContent: @Composable (DIYTabs, PaddingValues) -> Unit = { tab, contentPadding ->
                        val tabNameInToolbar =
                            tab !in tabs ||
                                (viewModel.isToolbarShowLabels.value && tabs.size <= DIYTabs.MAX_LABELED_TOOLBAR_ITEMS)
                        when (tab) {
                            DIYTabs.ESSENTIALS -> {
                                SetupFeatures(
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = contentPadding,
                                    isSearchActive = isSearchActive,
                                    onHelpClick = { showInstructionsSheet = true },
                                    onNavigateToTab = openTab,
                                    tabNameInToolbar = tabNameInToolbar,
                                )
                            }

                            DIYTabs.YOUR_ANDROID -> {
                                val yourAndroidHighlight = navViewModel.settingsHighlight
                                LaunchedEffect(yourAndroidHighlight) {
                                    if (yourAndroidHighlight != null) {
                                        delay(4000)
                                        navViewModel.settingsHighlight = null
                                    }
                                }
                                CompositionLocalProvider(
                                    LocalHighlightSetting provides yourAndroidHighlight,
                                ) {
                                    YourAndroidContent(
                                        deviceInfo = deviceInfo,
                                        hasRunStartupAnimation = yourAndroidViewModel.hasRunStartupAnimation,
                                        onAnimationRun = { yourAndroidViewModel.hasRunStartupAnimation = true },
                                        backupAppListLauncher = backupAppListLauncher,
                                        viewModel = yourAndroidViewModel,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }

                            DIYTabs.SETTINGS -> {
                                val settingsHighlight = navViewModel.settingsHighlight
                                LaunchedEffect(settingsHighlight) {
                                    if (settingsHighlight != null) {
                                        delay(4000)
                                        navViewModel.settingsHighlight = null
                                    }
                                }
                                SettingsContent(
                                    viewModel = viewModel,
                                    contentPadding = contentPadding,
                                    expandPermissionsInitial = navViewModel.expandSettingsPermissions,
                                    highlightSetting = settingsHighlight,
                                    modifier = Modifier.fillMaxSize(),
                                    tabNameInToolbar = tabNameInToolbar,
                                    onOpenTutorial = { replayEntry = WelcomeEntry.Tutorial.name },
                                    onOpenEssentialsMigration = { replayEntry = WelcomeEntry.Migration.name },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        // First run has no hidden settings or Builder composition behind it.
                        if (isOnboardingCompleted) Scaffold(
                            modifier = if (welcomeEntry != null) Modifier.clearAndSetSemantics { } else Modifier,
                            contentWindowInsets =
                                WindowInsets(
                                    0,
                                    0,
                                    0,
                                    0,
                                ),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            topBar = {},
                        ) { innerPadding ->
                            val statusBarHeightPx =
                                with(androidx.compose.ui.platform.LocalDensity.current) {
                                    WindowInsets.statusBars
                                        .asPaddingValues()
                                        .calculateTopPadding()
                                        .toPx()
                                }

                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .edgeScrim(
                                            height = statusBarHeightPx * 1.15f,
                                            top = true,
                                        ),
                            ) {
                                val currentTab =
                                    remember(tabs, pagerState.currentPage) {
                                        tabs.getOrNull(pagerState.currentPage) ?: tabs.firstOrNull()
                                            ?: DIYTabs.ESSENTIALS
                                    }

                                SideEffect {
                                    AppTour.enabled = isOnboardingCompleted && welcomeEntry == null && !isWhatsNewVisible && !isSearchActive
                                    AppTour.homeTab = if (barAtHome) currentTab else null
                                }

                                val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
                                val searchFocusRequester = remember { FocusRequester() }
                                val pageTab = (barRoute as? AppRoute.TabPage)?.tab
                                val searchQuery = viewModel.searchQuery.value
                                val onSearchQueryChange: (String) -> Unit = {
                                    viewModel.onSearchQueryChanged(it, context)
                                }
                                val closeSearch = {
                                    focusManager.clearFocus()
                                    viewModel.onSearchQueryChanged("", context)
                                    isSearchActive = false
                                }

                                BackHandler(enabled = welcomeNavigation == null && isAtHome && isSearchActive) { closeSearch() }

                                LaunchedEffect(pagerState.currentPage) {
                                    if (isSearchActive) closeSearch()
                                }

                                SharedTransitionLayout(
                                    modifier =
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .zIndex(1f),
                                ) {
                                    val bottomBarState = rememberSharedContentState(key = "bottom_bar")
                                    val isDetail = !barAtHome
                                    val registeredSpec = if (isDetail) bottomBarHost.specFor(barRoute) else null
                                    var lastDockSpec by remember { mutableStateOf<BottomBarSpec?>(null) }
                                    if (registeredSpec != null) lastDockSpec = registeredSpec
                                    val detailSpec = if (isDetail) registeredSpec else lastDockSpec
                                    val detailSearch = detailSpec?.search
                                    val routeTitle =
                                        when (val route = barRoute) {
                                            is AppRoute.FeatureSettings ->
                                                com.sameerasw.essentials.domain.registry.FeatureRegistry.ALL_FEATURES
                                                    .find { it.id == route.featureId }
                                                    ?.let { stringResource(it.title) }
                                                    ?: route.featureId
                                            is AppRoute.TabPage -> stringResource(route.tab.displayTitle)
                                            else -> ""
                                        }
                                    val barMode = if ((barAtHome && isSearchActive) || detailSearch != null) "search" else "bar"
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = !barAtHome && detailSpec?.hidden != true && (barRoute !is AppRoute.HostedDetailPage || registeredSpec != null),
                                        enter = fadeIn() + slideInVertically { it },
                                        exit = fadeOut() + slideOutVertically { it },
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.BottomCenter,
                                        ) {
                                            AnimatedContent(
                                                targetState = barMode,
                                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                                label = "bottom_bar",
                                            ) { mode ->
                                                val morphBounds =
                                                    if (transition.isRunning) {
                                                        Modifier.sharedBounds(bottomBarState, this@AnimatedContent)
                                                    } else {
                                                        Modifier
                                                    }
                                                if (mode == "search") {
                                                    LaunchedEffect(Unit) { searchFocusRequester.requestFocus() }
                                                    Surface(
                                                        modifier =
                                                            Modifier
                                                                .then(morphBounds)
                                                                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                                                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                                                                .fillMaxWidth(),
                                                        shape = SearchBarDefaults.inputFieldShape,
                                                        color = SearchBarDefaults.colors().containerColor,
                                                        shadowElevation = 6.dp,
                                                    ) {
                                                        if (detailSearch != null) {
                                                            SearchBarDefaults.InputField(
                                                                detailSearch.state,
                                                                onSearch = { focusManager.clearFocus() },
                                                                expanded = true,
                                                                onExpandedChange = {},
                                                                modifier = Modifier.focusRequester(searchFocusRequester),
                                                                placeholder = { Text(detailSearch.placeholder, maxLines = 1) },
                                                                leadingIcon = {
                                                                    IconButton(onClick = {
                                                                        HapticUtil.performVirtualKeyHaptic(view)
                                                                        focusManager.clearFocus()
                                                                        detailSearch.onClose()
                                                                    }) {
                                                                        Icon(
                                                                            painter = painterResource(id = R.drawable.rounded_arrow_back_24),
                                                                            contentDescription = stringResource(R.string.content_desc_back),
                                                                        )
                                                                    }
                                                                },
                                                                trailingIcon = {
                                                                    if (detailSearch.state.text.isNotEmpty()) {
                                                                        IconButton(onClick = { detailSearch.state.clearText() }) {
                                                                            Icon(
                                                                                painter = painterResource(id = R.drawable.rounded_close_24),
                                                                                contentDescription = stringResource(R.string.action_clear),
                                                                            )
                                                                        }
                                                                    }
                                                                },
                                                            )
                                                        } else {
                                                        SearchBarDefaults.InputField(
                                                            query = searchQuery,
                                                            onQueryChange = onSearchQueryChange,
                                                            onSearch = {
                                                                focusManager.clearFocus()
                                                            },
                                                            expanded = true,
                                                            onExpandedChange = {},
                                                            modifier = Modifier.focusRequester(searchFocusRequester),
                                                            placeholder = {
                                                                TranslatableText(stringResId = R.string.search_placeholder,
                                                                    maxLines = 1,
                                                                )
                                                            },
                                                            leadingIcon = {
                                                                IconButton(onClick = {
                                                                    HapticUtil.performVirtualKeyHaptic(view)
                                                                    closeSearch()
                                                                }) {
                                                                    Icon(
                                                                        painter = painterResource(id = R.drawable.rounded_arrow_back_24),
                                                                        contentDescription = stringResource(R.string.content_desc_back),
                                                                    )
                                                                }
                                                            },
                                                            trailingIcon = {
                                                                if (viewModel.isSearching.value) {
                                                                    LoadingIndicator(modifier = Modifier.size(32.dp))
                                                                } else if (searchQuery.isNotEmpty()) {
                                                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                                                        Icon(
                                                                            painter = painterResource(id = R.drawable.rounded_close_24),
                                                                            contentDescription = stringResource(R.string.action_clear),
                                                                        )
                                                                    }
                                                                }
                                                            },
                                                        )
                                                        }
                                                    }
                                                } else {
                                                    DisposableEffect(isDetail) {
                                                        if (isDetail) splashLogoHandoff.targetBounds = null
                                                        onDispose { splashLogoHandoff.targetBounds = null }
                                                    }
                                                    val dismissing by remember(bottomBarHost, barRoute) {
                                                        derivedStateOf { bottomBarHost.dismissProgressFor(barRoute) >= AppNavTransitions.thresholdProgress }
                                                    }
                                                    val pageAction = detailSpec?.fabAction ?: detailSpec?.onHelpClick
                                                    val actionIcon = detailSpec?.fabIconRes ?: R.drawable.rounded_help_24
                                                    val actionLabel = detailSpec?.fabContentDescriptionRes ?: R.string.action_help_guide
                                                    val actionContent: (@Composable () -> Unit)? = if (pageAction == null) null else {
                                                        {
                                                            Box {
                                                                pl.nes0x.nesland.ui.shell.NeslandDetailDockAction(actionIcon, actionLabel) { if (isDetail) pageAction() }
                                                                if (pageTab == DIYTabs.YOUR_ANDROID && gitHubUser != null) {
                                                                    SegmentedDropdownMenu(expanded = showFabProfileMenu, onDismissRequest = { showFabProfileMenu = false }) {
                                                                        SegmentedDropdownMenuItem(text = { Text(gitHubUser!!.name ?: gitHubUser!!.login) }, onClick = { showFabProfileMenu = false })
                                                                        SegmentedDropdownMenuItem(labelRes = R.string.action_sign_out, onClick = { gitHubAuthViewModel.signOut(context); showFabProfileMenu = false })
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    pl.nes0x.nesland.ui.shell.NeslandDetailDock(
                                                        title = detailSpec?.title ?: routeTitle,
                                                        titleRes = detailSpec?.titleRes ?: when (val route = barRoute) {
                                                            is AppRoute.FeatureSettings -> com.sameerasw.essentials.domain.registry.FeatureRegistry.ALL_FEATURES.find { it.id == route.featureId }?.title
                                                            is AppRoute.TabPage -> route.tab.displayTitle
                                                            else -> null
                                                        },
                                                        onBack = { if (isDetail) (detailSpec?.onBack ?: navViewModel::pop).invoke() },
                                                        onCopyLink = detailSpec?.onCopyLink ?: Destinations.linkTarget(barRoute)?.let { target -> { Destinations.copyLink(view.context, target) } },
                                                        modifier = morphBounds,
                                                        collapsed = !isDetail || dismissing,
                                                        isBeta = detailSpec?.isBeta == true,
                                                        action = actionContent,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                CompositionLocalProvider(
                                    LocalSelectedFeatureIds provides if (paneLayout != null) backStack.openFeatureIds() else emptySet(),
                                ) {
                                    AppNavTransitions.TrackPredictiveBackRelease()
                                    NavDisplay(
                                        backStack = backStack,
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .edgeScrim(
                                                    height = if (isAtHome || topRoute is AppRoute.HostedDetailPage || topRoute == AppRoute.Home) 0f
                                                        else with(androidx.compose.ui.platform.LocalDensity.current) { 150.dp.toPx() },
                                                ),
                                        onBack = {
                                            // During replay a previously registered Navigation3 callback may win.
                                            // Route it through the same saveable step state, never pop the underlay.
                                            val welcome = welcomeNavigation
                                            if (welcome == null) navViewModel.pop()
                                            else if (welcome.page == WelcomePage.Tutorial && !welcome.back()) replayEntry = null
                                        },
                                        sceneStrategies = listOf(paneStrategy),
                                        entryDecorators =
                                            listOf(
                                                rememberSaveableStateHolderNavEntryDecorator(),
                                                rememberViewModelStoreNavEntryDecorator(),
                                                remember { AppNavTransitions.predictiveBackDecorator<AppRoute>() },
                                            ),
                                        transitionSpec = {
                                            if (initialState is TwoPaneScene || targetState is TwoPaneScene) AppNavTransitions.paneFade() else AppNavTransitions.push()
                                        },
                                        popTransitionSpec = {
                                            if (initialState is TwoPaneScene || targetState is TwoPaneScene) AppNavTransitions.paneFade() else AppNavTransitions.pop()
                                        },
                                        predictivePopTransitionSpec = { swipeEdge ->
                                            if (initialState is TwoPaneScene || targetState is TwoPaneScene) AppNavTransitions.paneFade() else AppNavTransitions.predictivePop(swipeEdge)
                                        },
                                        entryProvider =
                                            entryProvider<AppRoute> {
                                                entry<AppRoute.Home>(metadata = mapOf(ROUTE_METADATA_KEY to AppRoute.Home)) {
                                                    UnderlayTransition(route = AppRoute.Home, backStack = backStack, lastNavWasPop = navViewModel.lastNavWasPop) {
                                                        androidx.compose.runtime.CompositionLocalProvider(
                                                            androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner provides this@MainActivity,
                                                        ) {
                                                            pl.nes0x.nesland.ui.shell.NeslandShell(
                                                                viewModel = viewModel,
                                                                navigationActive = welcomeNavigation == null && isAtHome,
                                                                linkRequest = navViewModel.pendingShellLink,
                                                                onLinkHandled = { navViewModel.pendingShellLink = null },
                                                                onOpenTutorial = { replayEntry = WelcomeEntry.Tutorial.name },
                                                                onOpenEssentialsMigration = { replayEntry = WelcomeEntry.Migration.name },
                                                                onOpenSearchTarget = { target ->
                                                                    Destinations.openDeepLink(this@MainActivity, target, navViewModel::navigate)
                                                                },
                                                                onOpenFeature = { featureId: String ->
                                                                    navViewModel.navigate(AppRoute.FeatureSettings(featureId))
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                                entry<AppRoute.TabPage>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    UnderlayTransition(route = route, backStack = backStack, lastNavWasPop = navViewModel.lastNavWasPop) {
                                                        Box(
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxSize()
                                                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                                        ) {
                                                            CompositionLocalProvider(
                                                                LocalViewModelStoreOwner provides this@MainActivity,
                                                            ) {
                                                                tabContent(
                                                                    route.tab,
                                                                    PaddingValues(
                                                                        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                                                                        bottom = 150.dp,
                                                                        start = 16.dp,
                                                                        end = 16.dp,
                                                                    ),
                                                                )
                                                            }
                                                            ProvideBottomBar(
                                                                route = route,
                                                                spec =
                                                                    BottomBarSpec(
                                                                        title = stringResource(route.tab.displayTitle),
                                                                        titleRes = route.tab.displayTitle,
                                                                        onBack = { navViewModel.pop() },
                                                                        onHelpClick = null,
                                                                        fabIconRes =
                                                                            when (route.tab) {
                                                                                DIYTabs.YOUR_ANDROID -> R.drawable.brand_github
                                                                                else -> null
                                                                            },
                                                                        fabContentDescriptionRes =
                                                                            when (route.tab) {
                                                                                DIYTabs.YOUR_ANDROID ->
                                                                                    if (gitHubUser != null) R.string.action_profile else R.string.action_sign_in_github
                                                                                else -> null
                                                                            },
                                                                        fabAction =
                                                                            when (route.tab) {
                                                                                DIYTabs.YOUR_ANDROID -> {
                                                                                    {
                                                                                        if (gitHubUser != null) {
                                                                                            showFabProfileMenu = true
                                                                                        } else {
                                                                                            showGitHubAuthSheet = true
                                                                                        }
                                                                                    }
                                                                                }
                                                                                else -> null
                                                                            },
                                                                    ),
                                                            )
                                                        }
                                                    }
                                                }
                                                entry<AppRoute.BuilderDiagnostics>(metadata = mapOf(ROUTE_METADATA_KEY to AppRoute.BuilderDiagnostics)) { route ->
                                                    com.sameerasw.essentials.ui.navigation.HostedDetailRoute(route, backStack, navViewModel.lastNavWasPop) {
                                                        pl.nes0x.nesland.integration.diagnostics.CardDiagnosticsScreen(onClose = navViewModel::pop)
                                                    }
                                                }
                                                entry<AppRoute.IslandRules>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    com.sameerasw.essentials.ui.navigation.HostedDetailRoute(route, backStack, navViewModel.lastNavWasPop) {
                                                        IslandRuleList(
                                                            onBack = navViewModel::pop,
                                                            onCheck = { navViewModel.navigate(AppRoute.IslandRuleCheck) },
                                                            onOpenRule = { navViewModel.navigate(AppRoute.IslandRuleEditor(it)) },
                                                        )
                                                    }
                                                }
                                                entry<AppRoute.IslandRuleDefaults>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    com.sameerasw.essentials.ui.navigation.HostedDetailRoute(route, backStack, navViewModel.lastNavWasPop) {
                                                        IslandRuleDefaultsScreen(
                                                            viewModel = viewModel,
                                                            onBack = navViewModel::pop,
                                                            highlightSetting = route.highlightSetting,
                                                            initialCategory = route.category,
                                                        )
                                                    }
                                                }
                                                entry<AppRoute.IslandRuleTiming>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    com.sameerasw.essentials.ui.navigation.HostedDetailRoute(route, backStack, navViewModel.lastNavWasPop) {
                                                        IslandRuleTimingScreen(viewModel, navViewModel::pop, route.highlightSetting)
                                                    }
                                                }
                                                entry<AppRoute.IslandRuleSources>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    com.sameerasw.essentials.ui.navigation.HostedDetailRoute(route, backStack, navViewModel.lastNavWasPop) {
                                                        IslandSourcesPage(
                                                            viewModel = viewModel,
                                                            route = route,
                                                            onBack = navViewModel::pop,
                                                            onOpenSource = { navViewModel.navigate(AppRoute.IslandRuleSource(it)) },
                                                            onOpenBulk = { navViewModel.navigate(AppRoute.IslandRuleSources(openBulk = true)) },
                                                            isActive = backStack.lastOrNull() == route,
                                                        )
                                                    }
                                                }
                                                entry<AppRoute.IslandRuleSource>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    com.sameerasw.essentials.ui.navigation.HostedDetailRoute(route, backStack, navViewModel.lastNavWasPop) {
                                                        IslandRuleSourceScreen(entryId = route.entryId, onBack = navViewModel::pop, highlightSetting = route.highlightSetting)
                                                    }
                                                }
                                                entry<AppRoute.IslandRuleCheck>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    com.sameerasw.essentials.ui.navigation.HostedDetailRoute(route, backStack, navViewModel.lastNavWasPop) {
                                                        IslandRuleCheckScreen(onBack = navViewModel::pop)
                                                    }
                                                }
                                                entry<AppRoute.IslandRuleEditor>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    com.sameerasw.essentials.ui.navigation.HostedDetailRoute(route, backStack, navViewModel.lastNavWasPop) {
                                                        IslandRuleScreen(savedRule = route.savedRule, onClose = navViewModel::pop, isActive = backStack.lastOrNull() == route)
                                                    }
                                                }
                                                entry<AppRoute.FeatureSettings>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { route ->
                                                    UnderlayTransition(route = route, backStack = backStack, lastNavWasPop = navViewModel.lastNavWasPop) {
                                                        Box(
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxSize()
                                                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                                        ) {
                                                            FeatureSettingsScreen(
                                                                route = route,
                                                                onBack = { navViewModel.pop() },
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                    )
                                }
                            }
                        }

                        if (welcomeEntry != null) {
                            key(welcomeEntry) {
                                NeslandWelcomeFlow(
                                    navigation = requireNotNull(welcomeNavigation),
                                    viewModel = viewModel,
                                    onFinish = {
                                        if (welcomeEntry == WelcomeEntry.FirstRun) {
                                            viewModel.setOnboardingCompleted(true, context)
                                        }
                                        replayEntry = null
                                    },
                                    onLogoPlaced = if (welcomeEntry == WelcomeEntry.FirstRun) {
                                        { splashLogoHandoff.welcomeBounds = it }
                                    } else null,
                                    logoAlpha = if (welcomeEntry == WelcomeEntry.FirstRun) {
                                        { splashLogoHandoff.welcomeLogoAlpha.floatValue }
                                    } else null,
                                )
                            }
                        } else if (isWhatsNewVisible && !showUpdateSheet && !showInstructionsSheet) {
                            NeslandWhatsNewSheet(
                                summary = remember(isWhatsNewVisible) { WhatsNewState.pendingSummary(context) },
                                onDismiss = { viewModel.completeWhatsNew(context) },
                            )
                        }
                    }
                    // Mark app as ready after a short delay to ensure first frame is painted
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(100)
                        isAppReady = true
                    }
                }
            }
        }
    }

    private var skipNextResumeCheck = true

    override fun onStop() {
        if (!isChangingConfigurations) IslandPlayground.stop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        if (skipNextResumeCheck) skipNextResumeCheck = false else viewModel.check(this)
        pendingDeepLink?.let { target ->
            pendingDeepLink = null
            Destinations.openDeepLink(this, target) { navViewModel.navigate(it) }
        }
    }

    private fun queueDeepLink(intent: Intent?) {
        val raw = intent?.getStringExtra(DeepLinks.EXTRA_URI) ?: return
        intent.removeExtra(DeepLinks.EXTRA_URI)
        val target = DeepLinks.parse(Uri.parse(raw))
        if (target == null) {
            Toast.makeText(this, R.string.deep_link_unsupported, Toast.LENGTH_LONG).show()
        } else {
            pendingDeepLink = target
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("show_update_sheet", showUpdateSheet)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("show_update_sheet", false)) showUpdateSheet = true
        Log.d("MainActivity", "onNewIntent with action: ${intent.action}")
        AppRoutes.fromIntent(intent)?.let { navViewModel.navigate(it) }
        queueDeepLink(intent)
        handleLocationIntent(intent)
    }

    override fun startActivity(
        intent: Intent,
        options: Bundle?,
    ) {
        val route = AppRoutes.fromIntent(intent)
        if (route != null && intent.component?.className != MainActivity::class.java.name) {
            navViewModel.navigate(route)
            return
        }
        super.startActivity(intent, options)
    }

    private fun handleLocationIntent(intent: Intent?) {
        intent?.let {
            if (locationViewModel.handleIntent(it)) {
                val settingsIntent =
                    Intent(this, FeatureSettingsActivity::class.java).apply {
                        putExtra("feature", "Location reached")
                    }
                startActivity(settingsIntent)
            }
        }
    }
}

private class TabsHolder(
    var tabs: List<DIYTabs>,
)

@Composable
private fun SettingsTabBadge() {
    run {
        Badge(
            modifier = Modifier.size(18.dp),
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        ) {
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.update_motion))
            val progress by animateLottieCompositionAsState(
                composition = composition,
                iterations = LottieConstants.IterateForever,
            )
            val onErrorColor = MaterialTheme.colorScheme.onError
            val dynamicProperties =
                rememberLottieDynamicProperties(
                    rememberLottieDynamicProperty(
                        property = LottieProperty.COLOR_FILTER,
                        value = PorterDuffColorFilter(onErrorColor.toArgb(), PorterDuff.Mode.SRC_ATOP),
                        keyPath = arrayOf("**"),
                    ),
                )
            LottieAnimation(
                composition = composition,
                progress = { progress },
                dynamicProperties = dynamicProperties,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
