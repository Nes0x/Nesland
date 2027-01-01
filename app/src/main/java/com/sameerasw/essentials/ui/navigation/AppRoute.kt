package com.sameerasw.essentials.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import com.sameerasw.essentials.FeatureSettingsActivity
import com.sameerasw.essentials.SettingsActivity
import com.sameerasw.essentials.domain.DIYTabs
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import com.sameerasw.essentials.ui.activities.YourAndroidActivity
import com.sameerasw.essentials.ui.features.display.IslandDefaultsCategory
import com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.utils.AppIconUtil
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.deeplink.DeepLinks
import pl.nes0x.nesland.ui.shell.NeslandTab

sealed interface AppRoute {
    data object Home : AppRoute

    data class HomeTab(
        val tab: DIYTabs,
        val expandPermissions: Boolean = false,
        val highlightSetting: String? = null,
        val shellTab: NeslandTab? = null,
    ) : AppRoute

    data class FeatureSettings(
        val featureId: String,
        val highlightSetting: String? = null,
    ) : AppRoute

    // Internal destination: do not expose rule contents through intents or deep links.
    sealed interface HostedDetailPage : AppRoute
    sealed interface IslandRulePage : HostedDetailPage
    data object BuilderDiagnostics : HostedDetailPage
    data object IslandRules : IslandRulePage
    data class IslandRuleDefaults(
        val highlightSetting: String? = null,
        val category: IslandDefaultsCategory? = null,
    ) : IslandRulePage
    data class IslandRuleTiming(val highlightSetting: String? = null) : IslandRulePage
    data object IslandRuleCheck : IslandRulePage
    data class IslandRuleSources(
        val openBulk: Boolean = false,
        val showElements: Boolean = false,
        val highlightSetting: String? = null,
    ) : IslandRulePage
    data class IslandRuleSource(val entryId: String, val highlightSetting: String? = null) : IslandRulePage
    data class IslandRuleEditor(val savedRule: String? = null) : IslandRulePage

    data class TabPage(
        val tab: DIYTabs,
    ) : AppRoute
}

data class ShellLinkRequest(val tab: NeslandTab, val key: String?, val expandPermissions: Boolean = false)

class AppNavigationViewModel : ViewModel() {
    val backStack = mutableStateListOf<AppRoute>(AppRoute.Home)
    var pendingTab by mutableStateOf<DIYTabs?>(null)
    var pendingShellLink by mutableStateOf<ShellLinkRequest?>(null)
    var expandSettingsPermissions by mutableStateOf(false)
    var settingsHighlight by mutableStateOf<String?>(null)
    var lastNavWasPop by mutableStateOf(false)
    var isTwoPane = false

    fun navigate(route: AppRoute) {
        if (route is AppRoute.FeatureSettings) {
            islandDisplaySettingsRoute(route.featureId, route.highlightSetting)?.let {
                navigate(it)
                return
            }
        }
        if (route is AppRoute.HomeTab) {
            if (backStack.size > 1) lastNavWasPop = true
            while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
            val shell = route.shellTab ?: when (route.tab) {
                DIYTabs.ESSENTIALS -> NeslandTab.ISLAND
                DIYTabs.SETTINGS -> NeslandTab.SETTINGS
                DIYTabs.YOUR_ANDROID -> null
            }
            if (shell != null) {
                pendingShellLink = ShellLinkRequest(shell, route.highlightSetting, route.expandPermissions)
            } else {
                if (route.expandPermissions) expandSettingsPermissions = true
                route.highlightSetting?.let { settingsHighlight = it }
                navigate(AppRoute.TabPage(route.tab))
            }
            return
        }
        // Opening an element's own controls must preserve the Sources tab on Back.
        val fromSources = backStack.lastOrNull() is AppRoute.IslandRuleSources && route is AppRoute.FeatureSettings
        val previousFeature = backStack.lastOrNull() as? AppRoute.FeatureSettings
        val fromCategoryIndex = route is AppRoute.FeatureSettings &&
            previousFeature?.featureId == route.featureId &&
            islandSettingsCategoryPage(route.featureId, route.highlightSetting) != null
        if (isTwoPane && route !is AppRoute.HostedDetailPage && !fromSources && !fromCategoryIndex) {
            val keepUntil =
                if (route is AppRoute.FeatureSettings) {
                    val parentId = FeatureRegistry.ALL_FEATURES.find { it.id == route.featureId }?.parentFeatureId
                    if (parentId == null) {
                        0
                    } else {
                        backStack.indexOfLast { it is AppRoute.FeatureSettings && it.featureId == parentId }.coerceAtLeast(0)
                    }
                } else {
                    0
                }
            while (backStack.size > keepUntil + 1) backStack.removeAt(backStack.lastIndex)
        }
        if (backStack.lastOrNull() != route) {
            lastNavWasPop = false
            backStack.add(route)
        }
    }

    fun pop() {
        if (backStack.size > 1) {
            lastNavWasPop = true
            backStack.removeAt(backStack.lastIndex)
        }
    }
}

object AppRoutes {
    const val EXTRA_NAV_FEATURE = "nav_feature"
    const val EXTRA_NAV_TARGET = "nav_target"
    const val EXTRA_NAV_TAB = "nav_tab"

    fun fromIntent(intent: Intent?): AppRoute? {
        if (intent == null) return null
        intent.getStringExtra(EXTRA_NAV_FEATURE)?.let {
            return AppRoute.FeatureSettings(it, intent.getStringExtra("highlight_setting"))
        }
        intent.getStringExtra(EXTRA_NAV_TAB)?.let { name ->
            DIYTabs.entries.find { it.name == name }?.let { return AppRoute.HomeTab(it) }
        }
        return when (intent.getStringExtra(EXTRA_NAV_TARGET) ?: intent.component?.className) {
            pl.nes0x.nesland.integration.diagnostics.CardDiagnosticsActivity::class.java.name -> AppRoute.BuilderDiagnostics
            FeatureSettingsActivity::class.java.name -> {
                val featureId = intent.getStringExtra("feature") ?: intent.getStringExtra("FEATURE_ID") ?: return null
                AppRoute.FeatureSettings(featureId, intent.getStringExtra("highlight_setting"))
            }
            YourAndroidActivity::class.java.name -> AppRoute.HomeTab(DIYTabs.YOUR_ANDROID)
            SettingsActivity::class.java.name ->
                AppRoute.HomeTab(
                    DIYTabs.SETTINGS,
                    intent.getBooleanExtra("expand_permissions", false),
                    intent.getStringExtra("highlight_setting"),
                )
            else -> null
        }
    }

    fun toIntent(
        context: Context,
        route: AppRoute,
    ): Intent =
        when (route) {
            is AppRoute.FeatureSettings ->
                Intent(context, FeatureSettingsActivity::class.java).apply {
                    putExtra("feature", route.featureId)
                    route.highlightSetting?.let { putExtra("highlight_setting", it) }
                }
            is AppRoute.HomeTab ->
                if (route.shellTab != null) mainIntent(context).putExtra(DeepLinks.EXTRA_URI, DeepLinks.build(DeepLinkTarget.Shell(route.shellTab, route.highlightSetting))) else when (route.tab) {
                    DIYTabs.YOUR_ANDROID -> Intent(context, YourAndroidActivity::class.java)
                    DIYTabs.SETTINGS ->
                        Intent(context, SettingsActivity::class.java).apply {
                            putExtra("expand_permissions", route.expandPermissions)
                            route.highlightSetting?.let { putExtra("highlight_setting", it) }
                        }
                    else -> mainIntent(context).putExtra(EXTRA_NAV_TAB, route.tab.name)
                }
            is AppRoute.TabPage -> mainIntent(context).putExtra(EXTRA_NAV_TAB, route.tab.name)
            is AppRoute.IslandRuleDefaults ->
                toIntent(
                    context,
                    if (route.highlightSetting != null) {
                        AppRoute.FeatureSettings(ISLAND_BEHAVIOR_FEATURE_ID, route.highlightSetting)
                    } else when (route.category) {
                        IslandDefaultsCategory.BRIEF -> AppRoute.FeatureSettings(ISLAND_BRIEF_FEATURE_ID)
                        IslandDefaultsCategory.VISIBILITY -> AppRoute.FeatureSettings(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_visibility")
                        IslandDefaultsCategory.BUBBLES -> AppRoute.FeatureSettings(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_bubbles")
                        null -> AppRoute.FeatureSettings(ISLAND_BEHAVIOR_FEATURE_ID, ISLAND_DEFAULTS_SETTINGS_SEARCH)
                    },
                )
            is AppRoute.IslandRuleSources -> toIntent(context, AppRoute.FeatureSettings(
                com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID,
                when {
                    route.openBulk -> ISLAND_SOURCE_BULK_SEARCH
                    route.showElements -> route.highlightSetting
                    else -> ISLAND_SOURCE_SETTINGS_SEARCH
                },
            ))
            is AppRoute.IslandRuleSource -> toIntent(context, AppRoute.FeatureSettings(
                ISLAND_BEHAVIOR_FEATURE_ID, route.highlightSetting ?: "island_source_page:${route.entryId}",
            ))
            is AppRoute.IslandRuleTiming ->
                toIntent(context, AppRoute.FeatureSettings(
                    com.sameerasw.essentials.ui.features.display.ISLAND_DURATION_FEATURE_ID,
                    route.highlightSetting,
                ))
            AppRoute.BuilderDiagnostics -> Intent(context, pl.nes0x.nesland.integration.diagnostics.CardDiagnosticsActivity::class.java)
            is AppRoute.IslandRulePage ->
                toIntent(context, AppRoute.FeatureSettings(com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID))
            AppRoute.Home -> mainIntent(context)
        }

    private fun mainIntent(context: Context): Intent =
        AppIconUtil.mainIntent(context).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

    fun redirectToMain(activity: Activity) {
        activity.startActivity(
            AppIconUtil.mainIntent(activity).apply {
                activity.intent?.extras?.let { putExtras(it) }
                putExtra(EXTRA_NAV_TARGET, activity.javaClass.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
        )
        activity.finish()
        @Suppress("DEPRECATION")
        activity.overridePendingTransition(0, 0)
    }
}

fun Context.findFragmentActivity(): FragmentActivity {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is FragmentActivity) return ctx
        ctx = ctx.baseContext
    }
    error("Screen must be hosted in a FragmentActivity")
}

val LocalSelectedFeatureIds = androidx.compose.runtime.compositionLocalOf<Set<String>> { emptySet() }

fun List<AppRoute>.openFeatureIds(): Set<String> =
    mapNotNullTo(HashSet()) { route ->
        when (route) {
            is AppRoute.FeatureSettings -> route.featureId
            else -> null
        }
    }

