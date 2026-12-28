package com.sameerasw.essentials.island

import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.ui.features.display.rulePageHelp
import com.sameerasw.essentials.ui.features.display.rulePageLink
import com.sameerasw.essentials.ui.navigation.AppRoute
import com.sameerasw.essentials.ui.navigation.islandDisplaySettingsRoute
import pl.nes0x.nesland.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RulePageHelpTest {
    @Test
    fun eachRuleSectionHasItsOwnUsefulHelp() {
        val sections = mapOf(
            R.string.island_rule_title to R.string.island_help_rules,
            R.string.island_rule_defaults_title to R.string.island_help_defaults,
            R.string.island_defaults_visibility_title to R.string.island_help_visibility,
            R.string.island_defaults_bubbles_title to R.string.island_help_bubbles,
            R.string.island_settings_daily_summary to R.string.island_help_brief,
            R.string.island_section_duration to R.string.island_help_timing,
            R.string.island_sources_title to R.string.island_help_sources,
            R.string.island_rule_sources_title to R.string.island_help_sources,
            R.string.island_source_bulk_title to R.string.island_help_bulk,
            R.string.island_rule_check to R.string.island_help_check,
            R.string.island_rule_add to R.string.island_help_editor,
            R.string.island_rule_edit to R.string.island_help_editor,
        )
        sections.forEach { (title, help) -> assertEquals(help, rulePageHelp(title)) }
    }

    @Test
    fun sourceLinksReopenTheSelectedSection() {
        fun route(title: Int): AppRoute? {
            val link = rulePageLink(title) as DeepLinkTarget.Feature
            return islandDisplaySettingsRoute(link.featureId, link.settingKey)
        }
        assertEquals(AppRoute.IslandRuleSources(showElements = true), route(R.string.island_sources_title))
        assertEquals(AppRoute.IslandRuleSources(), route(R.string.island_rule_sources_title))
        assertEquals(AppRoute.IslandRuleSources(openBulk = true), route(R.string.island_source_bulk_title))
    }

    @Test
    fun toolbarLinksResolveToRealRulePagesWithoutExposingDrafts() {
        listOf(
            R.string.island_rule_title,
            R.string.island_defaults_visibility_title,
            R.string.island_defaults_bubbles_title,
            R.string.island_settings_daily_summary,
            R.string.island_section_duration,
            R.string.island_sources_title,
            R.string.island_rule_sources_title,
            R.string.island_source_bulk_title,
            R.string.island_rule_check,
            R.string.island_rule_add,
            R.string.island_rule_edit,
        ).forEach { title ->
            val link = rulePageLink(title) as DeepLinkTarget.Feature
            val route = islandDisplaySettingsRoute(link.featureId, link.settingKey)
            assertTrue(route is AppRoute.IslandRulePage)
        }
    }
}
