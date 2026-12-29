package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.model.settingKey
import com.sameerasw.essentials.ui.features.display.sheets.animationStyleSettingKeys
import com.sameerasw.essentials.ui.features.display.sheets.opensAnimationStyleSheet
import org.junit.Assert.*
import org.junit.Test

class IslandAnimationOptionsRouteTest {
    @Test fun allExistingStyleDeepLinksOpenTheSamePanel() {
        assertEquals(
            setOf("island_animation_style", "island_animation_smooth_variant") + IslandAnimationPhase.entries.map { it.settingKey },
            animationStyleSettingKeys,
        )
        animationStyleSettingKeys.forEach { assertTrue(opensAnimationStyleSheet(it)) }
        assertFalse(opensAnimationStyleSheet("island_animation_styles"))
        assertFalse(opensAnimationStyleSheet("island_animation_speed"))
        assertFalse(opensAnimationStyleSheet(null))
    }
}
