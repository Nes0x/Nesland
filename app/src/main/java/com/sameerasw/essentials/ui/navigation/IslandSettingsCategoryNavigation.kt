package com.sameerasw.essentials.ui.navigation

import com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_DURATION_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.IslandBriefCategory
import com.sameerasw.essentials.ui.features.display.IslandHapticsCategory
import com.sameerasw.essentials.ui.features.display.IslandInteractionCategory
import com.sameerasw.essentials.ui.features.display.IslandPlacementCategory
import com.sameerasw.essentials.ui.features.display.IslandTimingCategory
import com.sameerasw.essentials.ui.features.display.IslandVisibilityCategory
import com.sameerasw.essentials.ui.features.display.IslandVisualCategory
import pl.nes0x.nesland.ui.design.NeslandSettingsCategory
import pl.nes0x.nesland.ui.design.SettingsCategoryPresentation

/** Existing setting keys, including legacy aliases, select the same hosted category page. */
internal fun islandSettingsCategoryPage(featureId: String, setting: String?): NeslandSettingsCategory? {
    val category: NeslandSettingsCategory? = when (featureId) {
        ISLAND_PLACEMENT_FEATURE_ID -> IslandPlacementCategory.forSetting(setting)
        ISLAND_VISUALS_FEATURE_ID -> IslandVisualCategory.forSetting(setting)
        ISLAND_BEHAVIOR_FEATURE_ID -> IslandVisibilityCategory.forSetting(setting)
        ISLAND_DURATION_FEATURE_ID -> IslandTimingCategory.forSetting(setting)
        ISLAND_BRIEF_FEATURE_ID -> IslandBriefCategory.forSetting(setting)
        ISLAND_INTERACTIONS_FEATURE_ID -> IslandInteractionCategory.forSetting(setting)
        ISLAND_HAPTICS_FEATURE_ID -> IslandHapticsCategory.forSetting(setting)
        else -> null
    }
    return category?.takeIf { it.presentation == SettingsCategoryPresentation.Page }
}
