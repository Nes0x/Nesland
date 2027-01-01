package com.sameerasw.essentials.ui.navigation

import com.sameerasw.essentials.ui.features.display.*
import org.junit.Assert.*
import org.junit.Test

class IslandSettingsCategoryNavigationTest {
    @Test fun complexCategoriesUseExistingFeatureRoutesAndKeepTheParentOnBack() {
        for (twoPane in listOf(false, true)) {
            val nav = AppNavigationViewModel().apply { isTwoPane = twoPane }
            val parent = AppRoute.FeatureSettings(ISLAND_VISUALS_FEATURE_ID)
            val child = AppRoute.FeatureSettings(ISLAND_VISUALS_FEATURE_ID, IslandVisualCategory.Colors.key)
            nav.navigate(parent)
            nav.navigate(child)
            assertEquals(listOf(AppRoute.Home, parent, child), nav.backStack.toList())
            assertEquals(IslandVisualCategory.Colors, islandSettingsCategoryPage(ISLAND_VISUALS_FEATURE_ID, "island_wallpaper_tone"))
            nav.pop()
            assertEquals(parent, nav.backStack.last())

            val overview = AppRoute.IslandRuleDefaults(category = IslandDefaultsCategory.BRIEF)
            nav.navigate(overview)
            nav.navigate(AppRoute.FeatureSettings(ISLAND_BRIEF_FEATURE_ID, IslandBriefCategory.Sections.key))
            assertEquals(AppRoute.IslandRuleDefaults(IslandBriefCategory.Sections.key), nav.backStack.last())
            nav.pop()
            assertEquals(overview, nav.backStack.last())
        }
    }

    @Test fun timingCategoriesOwnEveryExistingSettingAndKeepAppPageBackNavigation() {
        val expected = mapOf(
            "island_timeout_ms" to IslandTimingCategory.Preview,
            "island_timeout_after_marquee" to IslandTimingCategory.Preview,
            "island_notif_touch_pause" to IslandTimingCategory.Preview,
            "island_expanded_timeout_ms" to IslandTimingCategory.Expanded,
            "island_notif_keep_reading" to IslandTimingCategory.Expanded,
            "island_catch_up" to IslandTimingCategory.Icons,
            "island_catch_up_timeout" to IslandTimingCategory.Icons,
            "island_notif_durations" to IslandTimingCategory.Apps,
        )
        for ((key, category) in expected) {
            assertEquals(category, IslandTimingCategory.forSetting(key))
            assertEquals(listOf(category), IslandTimingCategory.entries.filter { it.owns(key) })
            assertEquals(1, IslandTimingCategory.searchableSettings.count { it.targetSettingHighlightKey == key })
        }
        for (category in IslandTimingCategory.entries) {
            assertEquals(category, IslandTimingCategory.forSetting(category.key))
            assertEquals(
                category.takeIf { it == IslandTimingCategory.Apps },
                islandSettingsCategoryPage(ISLAND_DURATION_FEATURE_ID, category.key),
            )
        }
        assertEquals(IslandTimingCategory.Apps, islandSettingsCategoryPage(ISLAND_DURATION_FEATURE_ID, "island_notif_durations"))
        for (twoPane in listOf(false, true)) {
            val nav = AppNavigationViewModel().apply { isTwoPane = twoPane }
            val parent = AppRoute.IslandRuleTiming()
            val child = AppRoute.IslandRuleTiming(IslandTimingCategory.Apps.key)
            nav.navigate(AppRoute.FeatureSettings(ISLAND_DURATION_FEATURE_ID))
            nav.navigate(AppRoute.FeatureSettings(ISLAND_DURATION_FEATURE_ID, IslandTimingCategory.Apps.key))
            assertEquals(listOf(AppRoute.Home, parent, child), nav.backStack.toList())
            nav.pop()
            assertEquals(parent, nav.backStack.last())
        }
    }

    @Test fun simpleGroupsRemainSheetsAndComplexGroupsResolveThroughTheirOldLinks() {
        assertNull(islandSettingsCategoryPage(ISLAND_VISUALS_FEATURE_ID, IslandVisualCategory.Layout.key))
        assertNull(islandSettingsCategoryPage(ISLAND_PLACEMENT_FEATURE_ID, IslandPlacementCategory.Size.key))
        assertNull(islandSettingsCategoryPage(ISLAND_BEHAVIOR_FEATURE_ID, IslandVisibilityCategory.Screen.key))
        assertNull(islandSettingsCategoryPage(ISLAND_INTERACTIONS_FEATURE_ID, IslandInteractionCategory.Dismiss.key))
        assertNull(islandSettingsCategoryPage(ISLAND_HAPTICS_FEATURE_ID, IslandHapticsCategory.Default.key))
        assertEquals(IslandInteractionCategory.Touch, islandSettingsCategoryPage(ISLAND_INTERACTIONS_FEATURE_ID, "island_long_press_action"))
        assertEquals(IslandVisualCategory.Effects, islandSettingsCategoryPage(ISLAND_VISUALS_FEATURE_ID, "island_shadow_options_island_shadow_blur_title"))
        assertEquals(IslandBriefCategory.Sections, islandSettingsCategoryPage(ISLAND_BRIEF_FEATURE_ID, "island_brief_section_order"))
        assertEquals(IslandHapticsCategory.Elements, islandSettingsCategoryPage(ISLAND_HAPTICS_FEATURE_ID, "island_haptics_target_pill"))
    }
}
