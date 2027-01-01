package com.sameerasw.essentials.ui.navigation

import com.sameerasw.essentials.domain.deeplink.IslandDisplaySettingLinks
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.IslandDefaultsCategory
import com.sameerasw.essentials.ui.features.display.ISLAND_DURATION_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_MEDIA_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.STARLINK_CHIP_HIGHLIGHT
import com.sameerasw.essentials.ui.features.display.TIME_CHIP_HIGHLIGHT

internal const val ISLAND_DEFAULTS_SETTINGS_SEARCH = "island_display_defaults"
internal const val ISLAND_SOURCE_SETTINGS_SEARCH = "island_source_display_settings"
internal const val ISLAND_SOURCE_BULK_SEARCH = "island_source_bulk_settings"
internal const val ISLAND_MEDIA_OPTIONS_LINK = "island_media_options_main"
private const val VISIBILITY_PREFIX = "island_visibility_"
private val visibilityOptions = listOf(
    "_lock",
    "_launcher",
    "_rotation",
    "_island_brief_only_title",
    "_island_show_in_bubble_title",
    "_island_time_chip_title",
    "_provider_chip",
)

/** Keep saved source links pointing at the canonical source display settings. */
internal fun islandSourceSettingsRoute(highlight: String?): AppRoute.IslandRulePage? {
    fun known(id: String) = id in islandSourceLabels ||
        (IslandPriorityEntries.isProvider(id) && IslandPriorityEntries.providerPackage(id).isNotBlank())
    when (highlight) {
        ISLAND_SOURCE_SETTINGS_SEARCH -> return AppRoute.IslandRuleSources()
        ISLAND_SOURCE_BULK_SEARCH -> return AppRoute.IslandRuleSources(openBulk = true)
        TIME_CHIP_HIGHLIGHT -> return AppRoute.IslandRuleSource("time", highlight)
        STARLINK_CHIP_HIGHLIGHT -> return AppRoute.IslandRuleSource("starlink", highlight)
        "island_media_bubble", "island_media_bubble_wide", "island_media_bubble_fill_art" ->
            return AppRoute.IslandRuleSource("media", highlight)
    }
    if (highlight?.startsWith("island_source_page:") == true) {
        val id = highlight.removePrefix("island_source_page:")
        return if (known(id)) AppRoute.IslandRuleSource(id) else null
    }
    if (highlight == null || !highlight.startsWith(VISIBILITY_PREFIX)) return null
    val suffix = visibilityOptions.firstOrNull { highlight.endsWith(it) } ?: return null
    val id = highlight.removePrefix(VISIBILITY_PREFIX).removeSuffix(suffix)
    return if (known(id)) AppRoute.IslandRuleSource(id, highlight) else null
}


internal fun islandDefaultsCategoryForHighlight(highlight: String?): IslandDefaultsCategory? = when {
    highlight == null || highlight == ISLAND_DEFAULTS_SETTINGS_SEARCH -> null
    highlight.startsWith("island_brief_") -> IslandDefaultsCategory.BRIEF
    highlight in IslandDisplaySettingLinks.notifications -> null
    highlight == "island_defaults_bubbles" || highlight in IslandDisplaySettingLinks.bubbles -> IslandDefaultsCategory.BUBBLES
    else -> IslandDefaultsCategory.VISIBILITY
}

internal fun isIslandTabSetting(key: String?) = key == null ||
    key == com.sameerasw.essentials.data.repository.SettingsRepository.KEY_ISLAND_ENABLED ||
    key == pl.nes0x.nesland.playground.IslandPlayground.SETTING

internal fun islandDisplaySettingsRoute(featureId: String, highlight: String?): AppRoute? {
    islandSourceSettingsRoute(highlight)?.let { return it }
    if (featureId in setOf("Island", ISLAND_ELEMENTS_FEATURE_ID) && highlight?.startsWith("island_brief_") == true) {
        return AppRoute.IslandRuleDefaults(highlight)
    }
    if (featureId == ISLAND_BRIEF_FEATURE_ID) {
        val actual = highlight?.takeIf { it.startsWith("island_brief_") }
        return if (actual == null) AppRoute.IslandRuleDefaults(category = IslandDefaultsCategory.BRIEF)
        else AppRoute.IslandRuleDefaults(actual)
    }
    if (featureId in setOf("Island", ISLAND_ELEMENTS_FEATURE_ID, ISLAND_BEHAVIOR_FEATURE_ID) &&
        highlight == "island_navigation_options_island_navigation_hide_in_app_title"
    ) {
        return AppRoute.IslandRuleDefaults("island_navigation_hide_in_app")
    }
    val owner = IslandDisplaySettingLinks.ownerFor(featureId, highlight) ?: featureId
    // Native media styling and behavior are source options, while the three
    // media bubble links are still handled by islandSourceSettingsRoute above.
    if (owner == ISLAND_MEDIA_FEATURE_ID) {
        return AppRoute.IslandRuleSources(showElements = true, highlightSetting = highlight ?: ISLAND_MEDIA_OPTIONS_LINK)
    }
    if (owner == ISLAND_DURATION_FEATURE_ID) return AppRoute.IslandRuleTiming(highlight)
    if (owner == ISLAND_BEHAVIOR_FEATURE_ID) {
        return when (highlight) {
            null, "island_display_rules", "island_rule_owner_visibility", "island_rule_owner_context", "island_rule_notification_category", "island_rule_notification_channel", "island_rule_owner_presentation" -> AppRoute.IslandRules
            ISLAND_DEFAULTS_SETTINGS_SEARCH -> AppRoute.HomeTab(com.sameerasw.essentials.domain.DIYTabs.ESSENTIALS, shellTab = pl.nes0x.nesland.ui.shell.NeslandTab.ISLAND)
            "island_defaults_visibility" -> AppRoute.IslandRuleDefaults(category = IslandDefaultsCategory.VISIBILITY)
            "island_defaults_bubbles" -> AppRoute.IslandRuleDefaults(category = IslandDefaultsCategory.BUBBLES)
            else -> AppRoute.IslandRuleDefaults(highlight)
        }
    }
    if (featureId == ISLAND_ELEMENTS_FEATURE_ID) {
        val target = when (highlight) {
            "island_devices_battery_options_island_battery_percentage_title",
            "island_devices_battery_options_island_battery_percentage_conditional_title" -> highlight.replaceFirst("devices_", "")
            else -> highlight
        }
        return AppRoute.IslandRuleSources(showElements = true, highlightSetting = target)
    }
    if (featureId == "Island") {
        return if (isIslandTabSetting(highlight)) {
            AppRoute.HomeTab(com.sameerasw.essentials.domain.DIYTabs.ESSENTIALS, highlightSetting = highlight, shellTab = pl.nes0x.nesland.ui.shell.NeslandTab.ISLAND)
        } else {
            AppRoute.FeatureSettings(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, highlight)
        }
    }
    return null
}
