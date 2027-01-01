package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.island.plugins.brief.BriefPart
import org.junit.Assert.*
import org.junit.Test

class IslandBriefCategoryTest {
    @Test fun allCategoryAndChildSearchKeysHaveOneOwner() {
        val settings = IslandBriefCategory.searchableSettings
        assertEquals(settings.size, settings.map { it.targetSettingHighlightKey }.distinct().size)
        IslandBriefCategory.entries.forEach { category ->
            assertEquals(category, IslandBriefCategory.forSetting(category.key))
            category.settings.forEach { setting ->
                assertEquals(category, IslandBriefCategory.forSetting(setting.targetSettingHighlightKey))
            }
        }
    }

    @Test fun existingLinksStillResolveToTheirPanel() {
        assertEquals(IslandBriefCategory.Header, IslandBriefCategory.forSetting("island_brief_show_alarm"))
        assertEquals(IslandBriefCategory.Sections, IslandBriefCategory.forSetting("island_brief_section_order"))
        assertEquals(IslandBriefCategory.Sections, IslandBriefCategory.forSetting("island_brief_event_count_title"))
        assertEquals(IslandBriefCategory.Sections, IslandBriefCategory.forSetting("island_brief_event_count"))
        assertEquals(IslandBriefCategory.Sections, IslandBriefCategory.forSetting("island_brief_live_sources"))
        assertEquals(IslandBriefCategory.Lists, IslandBriefCategory.forSetting("island_brief_carousel_prefers"))
        assertEquals(IslandBriefCategory.Visuals, IslandBriefCategory.forSetting("island_brief_translucent_cards"))
        assertEquals(IslandBriefCategory.Behavior, IslandBriefCategory.forSetting("island_brief_app_search"))
        assertNull(IslandBriefCategory.forSetting("island_brief_enabled"))
        assertNull(IslandBriefCategory.forSetting("island_visibility_brief_lock"))
        assertNull(IslandBriefCategory.forSetting(null))
    }

    @Test fun everyLiveSourceLinkOpensSectionOptionsWithoutStaticSearchEntries() {
        BriefPart.entries.filter { it.liveSource != null }.forEach { part ->
            val key = "island_brief_part_${part.id}"
            assertEquals(IslandBriefCategory.Sections, IslandBriefCategory.forSetting(key))
            assertFalse(IslandBriefCategory.searchableSettings.any { it.targetSettingHighlightKey == key })
        }
    }
}
