/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Registries
 * File: WhatsNewRegistry.kt
 * Description: Per-release list of new features and settings, resolved up the feature hierarchy.
 */

package com.sameerasw.essentials.domain.registry

import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.R
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sameerasw.essentials.domain.DIYTabs
import pl.nes0x.nesland.ui.shell.NeslandTab

data class WhatsNewItem(
    val featureId: String,
    val settingKey: String? = null,
)

/** A revision identifies a shipped change batch independently of APK version/name. Keep it append-only. */
data class WhatsNewNote(
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
    @StringRes val description: Int,
)

data class WhatsNewBatch(
    val revision: Int,
    val items: List<WhatsNewItem>,
    val notes: List<WhatsNewNote> = emptyList(),
)

data class WhatsNewHighlights(
    val features: Set<String> = emptySet(),
    val settings: Set<Pair<String, String>> = emptySet(),
) {
    val hasChanges: Boolean get() = features.isNotEmpty()
}

object WhatsNewRegistry {
    const val SETTINGS = "Settings"
    const val ISLAND = "Island"
    const val BUILDER = "Builder"
    const val INTEGRATIONS = "Integrations"
    const val TOOLS = "Tools"
    const val CONFIG_SHARE = "config_share"
    const val PAGE_HELP = "page_help"
    const val BUILDER_PREVIEW = "builder_preview"
    const val BUILDER_OPTIONS = "builder_options"
    const val BUILDER_DIAGNOSTICS = "builder_diagnostics"

    fun tabId(tab: DIYTabs) = "tab:${tab.name}"

    fun scope(tab: NeslandTab): String = when (tab) {
        NeslandTab.ISLAND -> ISLAND
        NeslandTab.BUILDER -> BUILDER
        NeslandTab.INTEGRATIONS -> INTEGRATIONS
        NeslandTab.TOOLS -> TOOLS
        NeslandTab.SETTINGS -> SETTINGS
    }

    private val pseudoParents = mapOf(
        SETTINGS to tabId(DIYTabs.SETTINGS),
        "Statusbar icons" to ISLAND,
        "Location reached" to TOOLS,
        "Caffeinate" to TOOLS,
        "Conscious gate" to TOOLS,
    )

    // Register every user-visible change here. Never edit or reuse an acknowledged revision;
    // append a new batch, even when versionName/versionCode stay the same.
    val batches: List<WhatsNewBatch> = listOf(
        // Revisions 1 through 51 belonged to private builds. The public baseline has no badges.
        WhatsNewBatch(
            revision = 52,
            items = emptyList(),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_school_24, R.string.launch_import_title, R.string.launch_import_body),
                WhatsNewNote(R.drawable.rounded_edit_note_24, R.string.launch_creator_title, R.string.launch_creator_body),
                WhatsNewNote(R.drawable.rounded_filter_alt_24, R.string.launch_rules_title, R.string.launch_rules_body),
                WhatsNewNote(R.drawable.rounded_hub_24, R.string.launch_automation_title, R.string.launch_automation_body),
                WhatsNewNote(R.drawable.rounded_settings_accessibility_24, R.string.launch_pause_title, R.string.launch_pause_body),
                WhatsNewNote(KitR.drawable.rounded_translate_24, R.string.launch_translate_title, R.string.launch_translate_body),
            ),
        ),
        WhatsNewBatch(
            revision = 53,
            items = listOf(
                WhatsNewItem("Location reached"),
                WhatsNewItem(ISLAND, "island_show_notifications"),
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.TRANSLATION),
                WhatsNewItem(SETTINGS),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_navigation_24, R.string.audit_trip_title, R.string.audit_trip_body),
                WhatsNewNote(KitR.drawable.rounded_translate_24, R.string.audit_controls_title, R.string.audit_controls_body),
            ),
        ),
        WhatsNewBatch(
            revision = 54,
            items = listOf(
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.LANGUAGE),
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.TRANSLATION),
                WhatsNewItem(SETTINGS),
            ),
            notes = listOf(
                WhatsNewNote(KitR.drawable.rounded_translate_24, R.string.locale_update_title, R.string.locale_update_body),
            ),
        ),
        WhatsNewBatch(
            revision = 55,
            items = listOf(
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.TRANSLATION),
                WhatsNewItem(SETTINGS),
            ),
            notes = listOf(
                WhatsNewNote(KitR.drawable.rounded_translate_24, KitR.string.local_translation_github, KitR.string.local_translation_github_info),
            ),
        ),
        WhatsNewBatch(
            revision = 56,
            items = listOf(
                WhatsNewItem(ISLAND, "island_dismissible"),
                WhatsNewItem(ISLAND, "island_swipe_switch_bubbles"),
                WhatsNewItem(ISLAND, "island_notif_hub_panel"),
                WhatsNewItem(ISLAND, "island_notification_hub_options_island_notif_dismiss_elasticity"),
                WhatsNewItem(AppSettingsRegistry.FEATURE_KEY, AppSettingsRegistry.REDUCED_VISUAL_COST),
                WhatsNewItem(SETTINGS),
            ),
            notes = listOf(
                WhatsNewNote(R.drawable.rounded_swipe_right_alt_24, R.string.motion_update_title, R.string.motion_update_body),
            ),
        ),
    )

    val latestRevision: Int get() = batches.maxOfOrNull { it.revision } ?: 0

    // Keep the guided launch comparison available throughout the first public version.
    val latestSummary: List<WhatsNewNote> get() =
        if (latestRevision <= 56) batches.first().notes else latestNotes(batches)

    internal fun latestNotes(batches: List<WhatsNewBatch>): List<WhatsNewNote> =
        batches.filter { it.notes.isNotEmpty() }.maxByOrNull { it.revision }?.notes.orEmpty()

    /** A version-only rebuild must not replay old notes. */
    internal fun summaryForUpdate(
        readThrough: Int,
        batches: List<WhatsNewBatch> = this.batches,
    ): List<WhatsNewNote> = batches.asReversed()
        .filter { it.revision > readThrough }
        .flatMap { it.notes }
        .distinctBy { it.title }
        .take(8)

    private val featureParents by lazy {
        FeatureRegistry.ALL_FEATURES.associate { it.id to it.parentFeatureId } + pseudoParents
    }

    internal fun highlightsAfter(
        acknowledgedThrough: Int,
        batches: List<WhatsNewBatch> = this.batches,
        parents: Map<String, String?>? = null,
    ): WhatsNewHighlights {
        val items = batches.filter { it.revision > acknowledgedThrough }.flatMap { it.items }
        if (items.isEmpty()) return WhatsNewHighlights()
        val hierarchy = parents ?: featureParents
        val features = buildSet {
            items.forEach { item ->
                var id: String? = item.featureId
                while (id != null && add(id)) id = hierarchy[id]
            }
        }
        val settings = items.mapNotNull { item -> item.settingKey?.let { item.featureId to it } }.toSet()
        return WhatsNewHighlights(features, settings)
    }
}
