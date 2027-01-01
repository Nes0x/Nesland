package com.sameerasw.essentials.ui.navigation

import com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.IslandDefaultsCategory
import com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_DURATION_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_NOTIFICATIONS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.sourceOptionsForHighlight
import org.junit.Assert.*
import org.junit.Test

class IslandSourceSettingsRouteTest {
    @Test fun playgroundLinkOpensTheIslandSwitchWithoutStartingASession() {
        val key = pl.nes0x.nesland.playground.IslandPlayground.SETTING
        val route = islandDisplaySettingsRoute("Island", key) as AppRoute.HomeTab
        assertEquals(pl.nes0x.nesland.ui.shell.NeslandTab.ISLAND, route.shellTab)
        assertEquals(key, route.highlightSetting)
    }

    @Test fun sourcesOpenTheRequestedTabAndPreserveTheBackStack() {
        for (twoPane in listOf(false, true)) {
            val nav = AppNavigationViewModel().apply { isTwoPane = twoPane }
            nav.navigate(AppRoute.FeatureSettings(ISLAND_ELEMENTS_FEATURE_ID))
            assertEquals(AppRoute.IslandRuleSources(showElements = true), nav.backStack.last())
            nav.navigate(AppRoute.FeatureSettings(ISLAND_NOTIFICATIONS_FEATURE_ID))
            nav.pop()
            assertEquals(AppRoute.IslandRuleSources(showElements = true), nav.backStack.last())
            nav.pop()
            nav.navigate(AppRoute.FeatureSettings(ISLAND_ELEMENTS_FEATURE_ID, ISLAND_SOURCE_SETTINGS_SEARCH))
            assertEquals(AppRoute.IslandRuleSources(), nav.backStack.last())
            nav.pop()
            assertEquals(listOf(AppRoute.Home), nav.backStack.toList())
        }
    }

    @Test fun mediaSettingsOpenTheWholeSourceSheetAndPreserveDisplayRoutes() {
        val feature = com.sameerasw.essentials.ui.features.display.ISLAND_MEDIA_FEATURE_ID
        assertEquals(
            AppRoute.IslandRuleSources(showElements = true, highlightSetting = ISLAND_MEDIA_OPTIONS_LINK),
            islandDisplaySettingsRoute(feature, null),
        )
        for (highlight in listOf("island_media_player_style", "island_media_keep_expanded",
            "island_media_button_shuffle", "duo_media_skip_apps_title", "media_chip_enabled")) {
            assertEquals(
                AppRoute.IslandRuleSources(showElements = true, highlightSetting = highlight),
                islandDisplaySettingsRoute(feature, highlight),
            )
            assertEquals("media", sourceOptionsForHighlight(highlight))
        }
        assertEquals("media", sourceOptionsForHighlight(ISLAND_MEDIA_OPTIONS_LINK))
        assertEquals(AppRoute.IslandRuleSource("media", "island_media_bubble"),
            islandDisplaySettingsRoute(feature, "island_media_bubble"))
        assertNull(sourceOptionsForHighlight("island_media_bubble"))
    }

    @Test fun exactElementLinksOpenOneOptionsSheetAndCapsulesStayInDisplay() {
        for ((key, id) in mapOf(
            "island_time_options_island_time_tap_opens_clock_title" to "time",
            com.sameerasw.essentials.utils.ClockAppPreference.HIGHLIGHT to "time",
            "island_alarm_options_island_alarm_show_remaining_title" to "alarm",
            "island_visibility_devices_alerts_new" to "devices",
            "battery_color_options_legacy" to "battery",
            "island_battery_options_island_battery_only_low_title" to "battery",
            "island_battery_options_island_battery_peek_alerts_title" to "battery",
            "island_battery_options_visibility_level" to "battery",
            "island_devices_battery_options_island_battery_only_low_title" to "devices",
            "island_devices_battery_options_visibility_level" to "devices",
            "island_device_state_options_keep_until_dismiss" to "device_state",
            "island_live_updates_options_count" to "live_updates",
            com.sameerasw.essentials.domain.model.NfcTap.KEY to "nfc",
            com.sameerasw.essentials.domain.model.FlashlightTap.KEY to "flashlight",
            com.sameerasw.essentials.domain.model.FinalWindow.KEY to "google_sports",
        )) {
            val nav = AppNavigationViewModel()
            nav.navigate(AppRoute.FeatureSettings("Island", key))
            assertEquals(AppRoute.IslandRuleSources(showElements = true, highlightSetting = key), nav.backStack.last())
            assertEquals(id, sourceOptionsForHighlight(key))
        }
        val shared = "island_battery_options_island_battery_percentage_title"
        assertEquals(
            AppRoute.IslandRuleSources(showElements = true, highlightSetting = shared),
            islandDisplaySettingsRoute(ISLAND_ELEMENTS_FEATURE_ID, "island_devices_battery_options_island_battery_percentage_title"),
        )
        assertEquals("battery", sourceOptionsForHighlight(shared))
        assertNull(sourceOptionsForHighlight(null))
        assertNull(sourceOptionsForHighlight("island_show_time_battery"))
        assertNull(sourceOptionsForHighlight("island_time_options_island_time_chip_title"))
        assertNull(sourceOptionsForHighlight("island_starlink_options_island_time_chip_title"))
    }


    @Test fun legacySearchTargetsKeepTheirSourceAndHighlight() {
        for ((key, source) in listOf(
            "island_visibility_navigation_lock" to "navigation",
            "island_visibility_sound_mode_rotation" to "sound_mode",
            "island_visibility_brief_launcher" to "brief",
            "island_visibility_calls_lock" to "calls",
            "island_time_options_island_time_chip_title" to "time",
            "island_visibility_provider:pl.sample_app_island_time_chip_title" to "provider:pl.sample_app",
        )) {
            assertEquals(AppRoute.IslandRuleSource(source, key), islandSourceSettingsRoute(key))
        }
    }

    @Test fun generalSearchOpensSourceListAndFeatureOnlyLinksDoNotMove() {
        assertEquals(AppRoute.IslandRuleSources(), islandSourceSettingsRoute(ISLAND_SOURCE_SETTINGS_SEARCH))
        assertEquals(AppRoute.IslandRuleSources(openBulk = true), islandSourceSettingsRoute(ISLAND_SOURCE_BULK_SEARCH))
        assertNull(islandSourceSettingsRoute("island_visibility_devices_alerts_new"))
        assertNull(islandSourceSettingsRoute("island_visibility_unknown_lock"))
        assertNull(islandSourceSettingsRoute("island_visibility_provider:_lock"))
    }
    @Test fun ownerAppExceptionSearchAndDefaultOpenDifferentPages() {
        assertEquals(AppRoute.IslandRules, islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_rule_owner_visibility"))
        assertEquals(AppRoute.IslandRules, islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_rule_owner_context"))
        assertEquals(AppRoute.IslandRules, islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_rule_owner_presentation"))
        assertEquals(AppRoute.IslandRules, islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_rule_notification_category"))
        assertEquals(AppRoute.IslandRules, islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_rule_notification_channel"))
        assertEquals(AppRoute.IslandRuleDefaults("island_hide_in_owner_app"),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_hide_in_owner_app"))
    }

    @Test fun displayRulesAndDefaultsKeepExistingEntryPoints() {
        assertEquals(AppRoute.IslandRules, islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, null))
        assertEquals(AppRoute.IslandRules, islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_display_rules"))
        assertEquals(AppRoute.HomeTab(com.sameerasw.essentials.domain.DIYTabs.ESSENTIALS, shellTab = pl.nes0x.nesland.ui.shell.NeslandTab.ISLAND), islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, ISLAND_DEFAULTS_SETTINGS_SEARCH))
        assertEquals(AppRoute.IslandRuleDefaults("island_keep_on_landscape"),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_keep_on_landscape"))
        assertEquals(AppRoute.IslandRuleDefaults("island_max_items"),
            islandDisplaySettingsRoute("Island", "island_max_items"))
        assertEquals(AppRoute.IslandRuleDefaults("foldable_hide_current_orientation_title_2"),
            islandDisplaySettingsRoute(ISLAND_PLACEMENT_FEATURE_ID, "foldable_hide_current_orientation_title_2"))
        assertEquals(AppRoute.IslandRuleSources(),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, ISLAND_SOURCE_SETTINGS_SEARCH))
        assertEquals(AppRoute.IslandRuleTiming("island_notif_keep_reading"),
            islandDisplaySettingsRoute(ISLAND_DURATION_FEATURE_ID, "island_notif_keep_reading"))
        assertNull(islandDisplaySettingsRoute(ISLAND_PLACEMENT_FEATURE_ID, "island_camera_position"))
    }
    @Test fun movedBubbleAndAttachmentLinksOpenDefaults() {
        for (highlight in listOf(
            "island_keep_on_landscape",
            "island_secondary_bubble",
            "island_secondary_bubble_side",
            "island_secondary_bubble_side_title_picker",
            "island_secondary_bubbles_count",
            "island_secondary_bubble_split",
            "island_expanded_bubbles",
            "island_live_order_picker",
            "island_attachments",
        )) {
            assertEquals(AppRoute.IslandRuleDefaults(highlight),
                islandDisplaySettingsRoute(ISLAND_PLACEMENT_FEATURE_ID, highlight))
            assertEquals(AppRoute.IslandRuleDefaults(highlight),
                islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, highlight))
        }
        assertNull(islandDisplaySettingsRoute(ISLAND_PLACEMENT_FEATURE_ID, "island_landscape_top_spacing"))
    }
    @Test fun oldBriefAndTimingLinksKeepWorking() {
        assertEquals(AppRoute.IslandRuleDefaults("island_brief_enabled"),
            islandDisplaySettingsRoute("Island", "island_brief_enabled"))
        assertEquals(AppRoute.IslandRuleDefaults("island_brief_enabled"),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_brief_enabled"))
        for (highlight in listOf("island_catch_up", "island_catch_up_timeout")) {
            assertEquals(AppRoute.IslandRuleTiming(highlight),
                islandDisplaySettingsRoute(ISLAND_NOTIFICATIONS_FEATURE_ID, highlight))
        }
        assertNull(islandDisplaySettingsRoute(ISLAND_NOTIFICATIONS_FEATURE_ID, "island_notif_hub"))
    }
    @Test fun notificationDisplayLinksStayOnTheNotificationSettingsPage() {
        for (highlight in listOf(
            "island_notif_filter_apps",
            "island_notif_skip_chat_pictures",
            "island_notif_show_time",
            "island_bubbles",
            "island_notif_expand_apps",
            "island_notif_conversations",
            "island_notif_queue",
            "island_otp_timeout_ms",
            "island_notif_conceal_locked",
        )) {
            assertNull(islandDisplaySettingsRoute(ISLAND_NOTIFICATIONS_FEATURE_ID, highlight))
            assertNull(islandDefaultsCategoryForHighlight(highlight))
        }
        assertNull(islandDefaultsCategoryForHighlight("island_notif_peek_style"))
        assertEquals(IslandDefaultsCategory.BUBBLES, islandDefaultsCategoryForHighlight("island_attachments"))
        assertEquals(IslandDefaultsCategory.BRIEF, islandDefaultsCategoryForHighlight("island_brief_enabled"))
        assertEquals(IslandDefaultsCategory.VISIBILITY, islandDefaultsCategoryForHighlight("island_keep_on_landscape"))
        assertNull(islandDefaultsCategoryForHighlight(null))
        assertNull(islandDisplaySettingsRoute(ISLAND_NOTIFICATIONS_FEATURE_ID, "island_notif_hub_panel"))
    }
    @Test fun previousBriefPageAndSettingsLinksOpenTheInlineCategory() {
        assertEquals(AppRoute.IslandRuleDefaults(category = IslandDefaultsCategory.BRIEF),
            islandDisplaySettingsRoute(ISLAND_BRIEF_FEATURE_ID, null))
        for (highlight in listOf(
            "island_brief_enabled",
            "island_brief_translucent_cards",
            "island_brief_app_search",
            "island_brief_section_order",
        )) {
            assertEquals(AppRoute.IslandRuleDefaults(highlight),
                islandDisplaySettingsRoute(ISLAND_BRIEF_FEATURE_ID, highlight))
            assertEquals(IslandDefaultsCategory.BRIEF, islandDefaultsCategoryForHighlight(highlight))
        }
        assertEquals(AppRoute.IslandRuleSource("brief", "island_visibility_brief_lock"),
            islandDisplaySettingsRoute(ISLAND_BRIEF_FEATURE_ID, "island_visibility_brief_lock"))
    }
    @Test fun ordinaryCategoryAndSourceLinksNeverHighlightASpecificSetting() {
        assertEquals(
            AppRoute.IslandRuleDefaults(category = IslandDefaultsCategory.VISIBILITY),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_visibility"),
        )
        assertEquals(
            AppRoute.IslandRuleDefaults(category = IslandDefaultsCategory.BUBBLES),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_bubbles"),
        )
        assertEquals(
            AppRoute.IslandRuleDefaults("island_secondary_bubble"),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_secondary_bubble"),
        )
        assertEquals(
            AppRoute.IslandRuleSource("media"),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_source_page:media"),
        )
        assertEquals(
            AppRoute.IslandRuleSource("media", "island_media_bubble_wide"),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, "island_media_bubble_wide"),
        )
    }
    @Test fun oldNavigationShortcutOpensTheActualVisibilitySetting() {
        val key = "island_navigation_options_island_navigation_hide_in_app_title"
        assertEquals(AppRoute.IslandRuleDefaults("island_navigation_hide_in_app"),
            islandDisplaySettingsRoute("Island", key))
        assertEquals(AppRoute.IslandRuleDefaults("island_navigation_hide_in_app"),
            islandDisplaySettingsRoute(ISLAND_BEHAVIOR_FEATURE_ID, key))
        assertEquals(AppRoute.FeatureSettings(com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID, "island_navigation_options_island_navigation_expand_title"), islandDisplaySettingsRoute("Island", "island_navigation_options_island_navigation_expand_title"))
    }
    @Test fun addOnWarningLinkOpensSourcesElementsWithoutOpeningAnUnrelatedSheet() {
        val key = com.sameerasw.essentials.ui.features.display.ISLAND_PROVIDERS_LINK
        assertEquals(AppRoute.IslandRuleSources(showElements = true, highlightSetting = key),
            islandDisplaySettingsRoute(ISLAND_ELEMENTS_FEATURE_ID, key))
        assertNull(sourceOptionsForHighlight(key))
    }
}
