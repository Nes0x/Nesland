package com.sameerasw.essentials.ui.features.display

import org.junit.Assert.*
import org.junit.Test

class IslandPlacementCategoryTest {
    @Test fun allCategoryAndChildSearchKeysHaveOneOwner() {
        val settings = IslandPlacementCategory.searchableSettings
        assertEquals(settings.size, settings.map { it.targetSettingHighlightKey }.distinct().size)
        IslandPlacementCategory.entries.forEach { category ->
            assertEquals(category, IslandPlacementCategory.forSetting(category.key))
            category.settings.forEach { setting ->
                assertEquals(category, IslandPlacementCategory.forSetting(setting.targetSettingHighlightKey))
            }
        }
    }

    @Test fun oldLinksOpenTheCorrectGroupWithoutOpeningPreviewControls() {
        assertEquals(IslandPlacementCategory.Position, IslandPlacementCategory.forSetting("island_camera_position_right_picker"))
        assertEquals(IslandPlacementCategory.Position, IslandPlacementCategory.forSetting("foldable_orientation_profiles_title_2"))
        assertEquals(IslandPlacementCategory.Size, IslandPlacementCategory.forSetting("island_cutout_gap"))
        assertEquals(IslandPlacementCategory.Expanded, IslandPlacementCategory.forSetting("island_expanded_width"))
        assertEquals(IslandPlacementCategory.Shape, IslandPlacementCategory.forSetting("island_expanded_roundness"))
        assertEquals(IslandPlacementCategory.Edges, IslandPlacementCategory.forSetting("island_bond_keep_gap"))
        assertNull(IslandPlacementCategory.forSetting("island_preview_ring_title"))
        assertNull(IslandPlacementCategory.forSetting(null))
        assertNull(IslandPlacementCategory.forSetting("island_visual_category_layout"))
    }
}
