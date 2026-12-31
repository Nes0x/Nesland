package com.sameerasw.essentials.domain.deeplink

import com.sameerasw.essentials.domain.DIYTabs
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.nes0x.nesland.ui.shell.NeslandTab
import pl.nes0x.taskerislandintegration.builder.BuilderLink
import java.io.File

class DeepLinksTest {
    private val features = FeatureRegistry.ALL_FEATURES

    @Test
    fun featureSlugsAreUniqueAndNotReserved() {
        val collisions =
            features
                .groupBy { DeepLinks.slug(it.id) }
                .filterValues { it.size > 1 }
                .mapValues { (_, list) -> list.map { it.id } }
        assertTrue("Slug collisions, add an entry to DeepLinks.slugOverrides: $collisions", collisions.isEmpty())
        features.forEach {
            val slug = DeepLinks.slug(it.id)
            assertTrue("Empty slug for ${it.id}", slug.isNotBlank())
            assertTrue("${it.id} uses the reserved slug '$slug'", slug !in DeepLinks.reservedSegments)
        }
    }

    @Test
    fun legacyIslandSettingsOpenTheirCurrentScreens() {
        val moves = listOf(
            Triple("island-brief", "Island notifications", "island_shade_theme"),
            Triple("island-notifications", "Island duration", "island_catch_up"),
            Triple("island-notifications", "Island duration", "island_catch_up_timeout"),
            Triple("island", "Island media", "island_media_peek_song_change"),
            Triple("island", "Island media", "island_media_show_previous"),
            Triple("island", "Island media", "island_media_show_like"),
            Triple("island-behavior", "Island behavior", "island_secondary_bubble"),
            Triple("island-behavior", "Island behavior", "island_secondary_bubble_split"),
            Triple("island-behavior", "Island behavior", "island_expanded_bubbles"),
            Triple("island-behavior", "Island interactions", "island_swipe_switch_bubbles"),
            Triple("island-interactions", "Island", "island_brief_app_search"),
            Triple("island-placement", "Island behavior", "island_attachments"),
            Triple("island-placement", "Island behavior", "island_secondary_bubble"),
            Triple("island-notifications", "Island notifications", "island_notif_filter_apps"),
            Triple("island-notifications", "Island notifications", "island_notif_skip_chat_pictures"),
            Triple("island", "Island behavior", "island_brief_enabled"),
            Triple("island", "Island notifications", "island_notif_hub"),
            Triple("island-notifications", "Island notifications", "island_notif_peek_style"),
            Triple("island-notifications", "Island", "island_show_notifications"),
            Triple("island-placement", "Statusbar icons", "island_statusbar_aware_width"),
            Triple("island-notifications", "Statusbar icons", "island_hide_status_bar_insets"),
            Triple("island-notifications", "Statusbar icons", "island_hide_live_updates"),
            Triple("island-notifications", "Statusbar icons", "island_dynamic_hide_status_bar"),
        )
        for ((slug, screen, key) in moves) {
            assertEquals(
                DeepLinkTarget.Feature(screen, key),
                DeepLinks.parseSegments(listOf(DeepLinks.HOST, slug, key)),
            )
        }
    }

    @Test
    fun islandSearchUsesTheScreenThatOwnsEachSetting() {
        val owners = mapOf(
            "island_show_notifications" to "Island",
            "island_timer_options_island_timers_show_screen_recorder_title" to "Island",
            "island_navigation_hide_in_app" to "Island behavior",
            "island_shade_theme" to "Island notifications",
            "island_notif_hub_panel" to "Island notifications",
            "island_notification_hub_options_edge" to "Island notifications",
            "island_catch_up" to "Island duration",
            "island_notif_touch_pause" to "Island duration",
            "island_notif_durations" to "Island duration",
            "island_notif_hub" to "Island notifications",
            "island_notif_skip_chat_pictures" to "Island notifications",
            "island_notif_filter_apps" to "Island notifications",
            "island_notif_queue" to "Island notifications",
            "island_notif_peek_style" to "Island notifications",
            "island_notif_show_time" to "Island notifications",
            "island_otp_enabled" to "Island notifications",
            "island_secondary_bubble" to "Island behavior",
            "island_attachments" to "Island behavior",
            "island_brief_enabled" to "Island behavior",
            "island_notification_hub_options_island_notif_themed_bubble_title" to "Island notifications",
            "island_pulse_shadow_on_notification" to "Island visuals",
            "island_statusbar_aware_width" to "Statusbar icons",
            "island_hide_status_bar_insets" to "Statusbar icons",
            "island_hide_live_updates" to "Statusbar icons",
            "island_dynamic_hide_status_bar" to "Statusbar icons",
        )
        for ((key, owner) in owners) {
            assertEquals(
                listOf(owner),
                features.filter { feature -> feature.searchableSettings.any { it.targetSettingHighlightKey == key } }.map { it.id },
            )
        }
    }

    @Test
    fun everyFeatureAndSettingRoundTrips() {
        features.forEach { feature ->
            val slug = DeepLinks.slug(feature.id)
            assertEquals(
                DeepLinkTarget.Feature(feature.id),
                DeepLinks.parseSegments(listOf(DeepLinks.HOST, slug)),
            )
            feature.searchableSettings.forEach { setting ->
                assertEquals(
                    DeepLinkTarget.Feature(feature.id, setting.targetSettingHighlightKey),
                    DeepLinks.parseSegments(listOf(DeepLinks.HOST, slug, setting.targetSettingHighlightKey)),
                )
            }
        }
    }

    @Test
    fun settingKeysAreUniqueWithinAFeature() {
        features.forEach { feature ->
            // Several search entries may share one highlight key (e.g. options that live in a
            // bottom sheet and highlight their parent row), but the same entry must not appear twice.
            val entries = feature.searchableSettings.map { it.title to it.targetSettingHighlightKey }
            assertEquals("Duplicate search entries in ${feature.id}", entries.size, entries.toSet().size)
        }
    }

    @Test
    fun aliasesPointAtRealFeatures() {
        val ids = features.map { it.id }.toSet()
        (DeepLinks.legacySlugs.values + DeepLinks.slugOverrides.keys).forEach {
            assertTrue("Unknown feature id '$it'", it in ids)
        }
    }

    @Test
    fun tabsRoundTrip() {
        DIYTabs.entries.forEach { tab ->
            assertEquals(
                DeepLinkTarget.Tab(tab),
                DeepLinks.parseSegments(listOf(DeepLinks.HOST, DeepLinks.TAB_SEGMENT, DeepLinks.tabSlug(tab))),
            )
        }
    }

    @Test
    fun shellLinksRoundTrip() {
        NeslandTab.entries.forEach { tab ->
            val key = if (tab == NeslandTab.BUILDER) "creator-options" else "example_setting"
            val target = DeepLinkTarget.Shell(tab, key)
            assertEquals("nesland://open/shell/${tab.name.lowercase()}/$key", DeepLinks.build(target))
            assertEquals(target, DeepLinks.parseSegments(listOf(DeepLinks.HOST, DeepLinks.SHELL_SEGMENT, tab.name.lowercase(), key)))
        }
        assertNull(DeepLinks.parseSegments(listOf(DeepLinks.HOST, DeepLinks.SHELL_SEGMENT, "unknown")))
        assertNull(DeepLinks.parseSegments(listOf(DeepLinks.HOST, DeepLinks.SHELL_SEGMENT, "settings", "a", "b")))
    }

    @Test
    fun creatorRoutesOnlyAcceptPublicSchemaKeysAndDiagnostics() {
        val prefix = listOf(DeepLinks.HOST, DeepLinks.SHELL_SEGMENT, "builder")
        val keys = BuilderLink.entries.map { it.key } + "builder_diagnostics"
        assertTrue("creator-field-text" in keys && "creator-pill" in keys)
        keys.forEach { key ->
            val target = DeepLinkTarget.Shell(NeslandTab.BUILDER, key)
            assertEquals(target, DeepLinks.parseSegments(prefix + key))
            assertEquals("nesland://open/shell/builder/" + key, DeepLinks.build(target))
        }
        listOf("creator-field-token", "creator-field-icon_b64", "creator-action-run", "invalid").forEach {
            assertNull(DeepLinks.parseSegments(prefix + it))
        }
    }

    @Test
    fun legacyCreatorDiagnosticsLinkOpensIslandHealth() {
        val target = DeepLinkTarget.Shell(NeslandTab.BUILDER, "builder_diagnostics")
        val health = pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID
        assertEquals(
            com.sameerasw.essentials.ui.navigation.AppRoute.FeatureSettings(health),
            com.sameerasw.essentials.ui.navigation.Destinations.route(target),
        )
        assertEquals(
            DeepLinkTarget.Feature(health),
            com.sameerasw.essentials.ui.navigation.Destinations.linkTarget(com.sameerasw.essentials.ui.navigation.AppRoute.BuilderDiagnostics),
        )
    }

    @Test
    fun movedReportLinksAndSearchEntriesResolveOnlyToIslandHealth() {
        val health = pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID
        val registry = FeatureRegistry.ALL_FEATURES.single { it.id == health }
        for (key in listOf(AppSettingsRegistry.BUG_REPORT, AppSettingsRegistry.CRASH_REPORTS)) {
            assertNull(AppSettingsRegistry.find(key))
            assertEquals(1, registry.searchableSettings.count { it.targetSettingHighlightKey == key })
            assertEquals(
                com.sameerasw.essentials.ui.navigation.AppRoute.FeatureSettings(health, key),
                com.sameerasw.essentials.ui.navigation.Destinations.route(DeepLinkTarget.Settings(key)),
            )
            assertEquals(
                com.sameerasw.essentials.ui.navigation.AppRoute.FeatureSettings(health, key),
                com.sameerasw.essentials.ui.navigation.Destinations.featureRoute(AppSettingsRegistry.FEATURE_KEY, key),
            )
        }
    }

    @Test
    fun appSettingsRoundTrip() {
        val keys = AppSettingsRegistry.ALL.map { it.key }
        assertEquals("Duplicate app setting keys", keys.size, keys.toSet().size)
        assertEquals(DeepLinkTarget.Settings(), DeepLinks.parseSegments(listOf(DeepLinks.HOST, DeepLinks.SETTINGS_SEGMENT)))
        keys.forEach { key ->
            assertEquals(
                DeepLinkTarget.Settings(key),
                DeepLinks.parseSegments(listOf(DeepLinks.HOST, DeepLinks.SETTINGS_SEGMENT, key)),
            )
            assertEquals(
                "nesland://open/settings/$key",
                DeepLinks.build(AppSettingsRegistry.FEATURE_KEY, key),
            )
        }
    }

    @Test
    fun remoteConfigLinksAreRejected() {
        assertNull(DeepLinks.parseSegments(listOf(DeepLinks.HOST, "config", "calm-island-12")))
        assertNull(DeepLinks.parseSegments(listOf("example.com", "open", "config", "calm-island-12")))
    }

    @Test
    fun unknownLinksAreRejected() {
        assertNull(DeepLinks.parseSegments(listOf(DeepLinks.HOST, "definitely-not-a-feature")))
        assertNull(DeepLinks.parseSegments(listOf(DeepLinks.HOST, DeepLinks.TAB_SEGMENT, "nope")))
        assertNull(DeepLinks.parseSegments(listOf("elsewhere", "statusbar-icons")))
        assertNull(DeepLinks.parseSegments(listOf("example.com", "other", "statusbar-icons")))
    }

    @Test
    fun buildsShareableUrls() {
        assertEquals(
            "nesland://open/statusbar-icons/hide_clock",
            DeepLinks.build("Statusbar icons", "hide_clock"),
        )
        assertEquals("nesland://open/tab/your-android", DeepLinks.build(DIYTabs.YOUR_ANDROID))
        assertEquals(
            "nesland://open/statusbar-icons/Network%20download%20rate",
            DeepLinks.build("Statusbar icons", "Network download rate"),
        )
    }

    @Test
    fun writesDeepLinkReference() {
        if (System.getProperty("updateDeepLinksDoc") != "true") return
        val docs = File("../docs")
        if (!docs.isDirectory) return
        val text =
            buildString {
                appendLine("# Deep links")
                appendLine()
                appendLine("Generated by `DeepLinksTest`. Do not edit by hand.")
                appendLine()
                appendLine("Links use the `nesland://open/...` scheme directly.")
                appendLine()
                appendLine("## Tabs")
                appendLine()
                DIYTabs.entries.forEach { appendLine("- `${DeepLinks.build(it)}`") }
                appendLine()
                appendLine("## Creator")
                appendLine()
                BuilderLink.entries.distinctBy { it.key }.forEach {
                    appendLine("- " + DeepLinks.build(DeepLinkTarget.Shell(NeslandTab.BUILDER, it.key)))
                }
                appendLine()
                appendLine("## App settings")
                appendLine()
                AppSettingsRegistry.ALL.forEach { appendLine("- `${DeepLinks.build(DeepLinkTarget.Settings(it.key))}`") }
                appendLine()
                appendLine("## Features")
                features.sortedBy { DeepLinks.slug(it.id) }.forEach { feature ->
                    appendLine()
                    appendLine("### ${feature.id}")
                    appendLine()
                    appendLine("- `${DeepLinks.build(feature.id)}`")
                    feature.searchableSettings.map { it.targetSettingHighlightKey }.distinct().forEach {
                        appendLine("- `${DeepLinks.build(feature.id, it)}`")
                    }
                }
            }
        File(docs, "DEEP_LINKS.md").writeText(text)
    }
}
