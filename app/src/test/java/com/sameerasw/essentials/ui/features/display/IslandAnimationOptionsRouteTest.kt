package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.model.settingKey
import com.sameerasw.essentials.ui.navigation.islandSettingsCategoryPage
import org.junit.Assert.*
import org.junit.Test

class IslandAnimationOptionsRouteTest {
    @Test fun allExistingStyleDeepLinksOpenTheSameMotionPage() {
        val keys = setOf("island_animation_styles", "island_animation_style", "island_animation_smooth_variant", "island_animation_speed") +
            IslandAnimationPhase.entries.map { it.settingKey }
        keys.forEach { assertEquals(IslandVisualCategory.Motion, islandSettingsCategoryPage(ISLAND_VISUALS_FEATURE_ID, it)) }
        assertNull(islandSettingsCategoryPage(ISLAND_VISUALS_FEATURE_ID, null))
    }
}
