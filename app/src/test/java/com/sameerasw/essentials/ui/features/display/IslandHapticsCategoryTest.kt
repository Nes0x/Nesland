package com.sameerasw.essentials.ui.features.display

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.nesland.haptics.IslandHapticTarget

class IslandHapticsCategoryTest {
    @Test fun everyOverrideHasExactlyOneOwnerAndKeepsItsKey() {
        val targets = IslandHapticsCategory.entries.flatMap { it.targets }
        assertEquals(IslandHapticTarget.entries.size, targets.size)
        assertEquals(IslandHapticTarget.entries.toSet(), targets.toSet())
        IslandHapticsCategory.entries.forEach { category ->
            assertEquals(category, IslandHapticsCategory.forSetting(category.key))
            category.targets.forEach { target ->
                assertEquals(category, IslandHapticsCategory.forSetting("island_haptics_target_${target.key}"))
            }
        }
        val searchKeys = IslandHapticsCategory.searchableSettings.map { it.targetSettingHighlightKey }
        assertEquals(searchKeys.size, searchKeys.distinct().size)
        assertTrue(searchKeys.containsAll(targets.map(::targetHighlightKey)))
    }

    @Test fun legacyMasterAndDefaultLinksKeepTheirSeparateDestinations() {
        assertEquals(IslandHapticsCategory.Default, IslandHapticsCategory.forSetting("island_haptics_base"))
        assertNull(IslandHapticsCategory.forSetting("island_haptics_enabled"))
        assertTrue(IslandHapticsCategory.searchableSettings.any { it.targetSettingHighlightKey == "island_haptics_enabled" })
        assertNull(IslandHapticsCategory.forSetting(null))
        assertNull(IslandHapticsCategory.forSetting("island_visual_category_layout"))
    }
}
