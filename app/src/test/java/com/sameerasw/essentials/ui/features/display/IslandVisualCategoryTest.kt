package com.sameerasw.essentials.ui.features.display

import org.junit.Assert.*
import org.junit.Test

class IslandVisualCategoryTest {
    @Test fun everySearchEntryHasOneOwningCategory() {
        val entries = IslandVisualCategory.searchableSettings
        assertEquals(entries.size, entries.map { it.targetSettingHighlightKey }.distinct().size)
        IslandVisualCategory.entries.forEach { category ->
            assertEquals(category, IslandVisualCategory.forSetting(category.key))
            category.settings.forEach { setting ->
                assertEquals(category, IslandVisualCategory.forSetting(setting.targetSettingHighlightKey))
            }
        }
    }

    @Test fun legacyAdvancedLinksReturnToTheirOwningPanel() {
        listOf(
            "island_glow_options_island_glow_size_title",
            "island_shadow_options_island_shadow_blur_title",
            "island_border_outline_options_island_border_outline_thickness_title",
            "island_pulse_shadow_options_island_pulse_shadow_duration_title",
        ).forEach { assertEquals(IslandVisualCategory.Effects, IslandVisualCategory.forSetting(it)) }
        assertEquals(IslandVisualCategory.Background, IslandVisualCategory.forSetting("island_backdrop_blur"))
        assertEquals(IslandVisualCategory.Colors, IslandVisualCategory.forSetting("island_wallpaper_tone"))
        assertEquals(IslandVisualCategory.Motion, IslandVisualCategory.forSetting("island_animation_expand"))
        assertNull(IslandVisualCategory.forSetting("island_preview_ring_title"))
        assertNull(IslandVisualCategory.forSetting(null))
        assertNull(IslandVisualCategory.forSetting("unrecognized"))
    }
}
