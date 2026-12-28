package com.sameerasw.essentials.ui.navigation

import com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandRuleNavigationTest {
    @Test
    fun editorPreservesTheRuleListInBothNavigationLayouts() {
        for (twoPane in listOf(false, true)) {
            val navigation = AppNavigationViewModel().apply { isTwoPane = twoPane }
            val list = AppRoute.FeatureSettings(ISLAND_BEHAVIOR_FEATURE_ID, "island_display_rules")
            navigation.backStack.add(list)
            navigation.navigate(AppRoute.IslandRules)
            assertNull(Destinations.linkTarget(AppRoute.IslandRules))
            for (page in listOf(AppRoute.IslandRuleEditor(), AppRoute.IslandRuleCheck)) {
                navigation.navigate(page)
                assertEquals(listOf(AppRoute.Home, list, AppRoute.IslandRules, page), navigation.backStack.toList())
                assertNull(Destinations.linkTarget(page))
                navigation.pop()
                assertEquals(listOf(AppRoute.Home, list, AppRoute.IslandRules), navigation.backStack.toList())
            }
            navigation.pop()
            assertEquals(listOf(AppRoute.Home, list), navigation.backStack.toList())
        }
    }
    @Test
    fun sourceBulkAndDiagnosticsUseRealBackStackEntries() {
        val nav = AppNavigationViewModel()
        nav.navigate(AppRoute.IslandRuleSources())
        nav.navigate(AppRoute.IslandRuleSources(openBulk = true))
        nav.pop()
        assertEquals(AppRoute.IslandRuleSources(), nav.backStack.last())
        nav.pop()
        nav.navigate(AppRoute.BuilderDiagnostics)
        assertEquals(AppRoute.BuilderDiagnostics, nav.backStack.last())
        nav.pop()
        assertEquals(AppRoute.Home, nav.backStack.last())
    }

    @Test
    fun oneRouteCannotResetTheDismissalOfAnother() {
        val host = BottomBarHost()
        val parent = AppRoute.IslandRuleSources()
        val child = AppRoute.IslandRuleSources(openBulk = true)
        host.setDismissProgress(parent, 0.3f)
        host.setDismissProgress(child, 0.7f)
        host.clear(child)
        assertEquals(0.3f, host.dismissProgressFor(parent))
        assertEquals(0f, host.dismissProgressFor(child))
        host.setDismissProgress(parent, 0f)
        assertEquals(0f, host.dismissProgressFor(parent))
    }
}