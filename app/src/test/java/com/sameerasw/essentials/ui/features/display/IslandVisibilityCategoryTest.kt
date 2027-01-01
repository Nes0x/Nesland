package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.ui.navigation.AppRoute
import com.sameerasw.essentials.ui.navigation.islandDefaultsCategoryForHighlight
import com.sameerasw.essentials.ui.navigation.islandDisplaySettingsRoute
import org.junit.Assert.*
import org.junit.Test

class IslandVisibilityCategoryTest {
    @Test fun everyCategoryAndSearchSettingOpensItsVisibilityPanel() {
        val settings = IslandVisibilityCategory.searchableSettings
        assertEquals(settings.size, settings.map { it.targetSettingHighlightKey }.distinct().size)
        IslandVisibilityCategory.entries.forEach { category ->
            val keys = listOf(category.key) + category.settings.map { it.targetSettingHighlightKey } + category.legacyKeys
            keys.forEach { key ->
                assertEquals(category, IslandVisibilityCategory.forSetting(key))
                assertEquals(IslandDefaultsCategory.VISIBILITY, islandDefaultsCategoryForHighlight(key))
                assertEquals(
                    AppRoute.IslandRuleDefaults(key),
                    islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, key),
                )
            }
        }
    }

    @Test fun legacyPlacementLinksAndNestedSelectorsStillOpenTheirOwnPanel() {
        assertEquals(IslandVisibilityCategory.Screen, IslandVisibilityCategory.forSetting("island_hide_when_screen_off"))
        assertEquals(IslandVisibilityCategory.Screen, IslandVisibilityCategory.forSetting("island_show_when_always_picker"))
        assertEquals(IslandVisibilityCategory.Modes, IslandVisibilityCategory.forSetting("foldable_hide_current_orientation_title_2"))
        assertEquals(IslandVisibilityCategory.Elements, IslandVisibilityCategory.forSetting("island_max_items_title_picker"))
        assertEquals(
            AppRoute.IslandRuleDefaults("island_keep_on_landscape"),
            islandDisplaySettingsRoute(ISLAND_PLACEMENT_FEATURE_ID, "island_keep_on_landscape"),
        )
        assertEquals(
            AppRoute.IslandRuleDefaults("island_hide_in_owner_app"),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_hide_in_owner_app"),
        )
    }

    @Test fun otherPagesAndTheStatusBarShortcutNeverOpenVisibilityPanels() {
        listOf(
            null,
            "island_defaults_visibility",
            "island_defaults_bubbles",
            "island_secondary_bubble",
            "island_brief_enabled",
            "island_rule_owner_context",
            "feat_statusbar_icons_title",
            "island_preview_ring_title",
        ).forEach { assertNull(IslandVisibilityCategory.forSetting(it)) }
        assertEquals(
            AppRoute.IslandRuleDefaults(category = IslandDefaultsCategory.VISIBILITY),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_visibility"),
        )
        assertEquals(IslandDefaultsCategory.BUBBLES, islandDefaultsCategoryForHighlight("island_secondary_bubble"))
        assertEquals(IslandDefaultsCategory.BRIEF, islandDefaultsCategoryForHighlight("island_brief_enabled"))
    }
}
