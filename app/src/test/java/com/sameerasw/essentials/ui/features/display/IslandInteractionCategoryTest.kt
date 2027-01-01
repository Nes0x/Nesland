package com.sameerasw.essentials.ui.features.display

import org.junit.Assert.*
import org.junit.Test

class IslandInteractionCategoryTest {
    @Test fun categoriesAndControlsHaveUniqueRoutes() {
        val settings = IslandInteractionCategory.searchableSettings
        assertEquals(settings.size, settings.map { it.targetSettingHighlightKey }.distinct().size)
        IslandInteractionCategory.entries.forEach { category ->
            assertEquals(category, IslandInteractionCategory.forSetting(category.key))
            category.settings.forEach { setting ->
                assertEquals(category, IslandInteractionCategory.forSetting(setting.targetSettingHighlightKey))
            }
        }
    }

    @Test fun existingSearchAndCopiedLinksOpenTheOwningPanel() {
        assertEquals(IslandInteractionCategory.Dismiss, IslandInteractionCategory.forSetting("island_swipe_switch_bubbles"))
        assertEquals(IslandInteractionCategory.Dismiss, IslandInteractionCategory.forSetting("island_dismissible"))
        assertEquals(IslandInteractionCategory.Dismiss, IslandInteractionCategory.forSetting("island_dismiss_direction"))
        assertEquals(IslandInteractionCategory.Dismiss, IslandInteractionCategory.forSetting("island_dismiss_direction_down_picker"))
        assertEquals(IslandInteractionCategory.Touch, IslandInteractionCategory.forSetting("island_tap_to_open_expanded"))
        assertEquals(IslandInteractionCategory.Touch, IslandInteractionCategory.forSetting("island_dismiss_on_outside"))
        assertEquals(IslandInteractionCategory.Touch, IslandInteractionCategory.forSetting("island_long_press_action"))
        assertEquals(IslandInteractionCategory.Horizontal, IslandInteractionCategory.forSetting("island_slide_sound_mode_shizuku"))
        assertEquals(IslandInteractionCategory.Horizontal, IslandInteractionCategory.forSetting("island_slide_invert_direction"))
        assertEquals(IslandInteractionCategory.Availability, IslandInteractionCategory.forSetting("island_gesture_hints"))
        assertEquals(IslandInteractionCategory.Availability, IslandInteractionCategory.forSetting("island_always_gestures_portrait_only"))
        assertNull(IslandInteractionCategory.forSetting(null))
        assertNull(IslandInteractionCategory.forSetting("island_visual_category_layout"))
    }
}
