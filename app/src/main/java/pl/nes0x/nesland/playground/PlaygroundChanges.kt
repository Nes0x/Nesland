package pl.nes0x.nesland.playground

import android.content.Context
import androidx.annotation.StringRes
import com.google.gson.Gson
import com.sameerasw.essentials.data.repository.SettingsRepository as Keys
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.IslandHapticCodec
import pl.nes0x.nesland.haptics.IslandHapticTarget
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog
import pl.nes0x.nesland.integration.automation.app.AppAutomationSetting
import pl.nes0x.nesland.integration.automation.app.AppAutomationValue

/** A review contains only current draft differences, never simulated activities or a backup. */
internal data class PlaygroundReview(
    val session: Long,
    val revision: Int,
    val changes: List<PlaygroundChange>,
    val unavailableCount: Int,
    val conflictCount: Int,
) {
    val ids: Set<String> = changes.mapTo(linkedSetOf()) { it.id }
    val hasEdits get() = changes.isNotEmpty() || unavailableCount > 0 || conflictCount > 0
}

internal data class PlaygroundChange(
    val id: String,
    @StringRes val title: Int,
    @StringRes val category: Int,
    val values: Map<String, Any?>,
    val previous: Map<String, Any?>,
    val choices: List<pl.nes0x.nesland.integration.automation.app.AppAutomationChoice> = emptyList(),
    @StringRes val scopeTitle: Int? = null,
    val displayBefore: Any? = previous.values.firstOrNull(),
    val displayAfter: Any? = values.values.firstOrNull(),
)

/** Reuse labels, typed preference definitions and source capability guards; no arbitrary store export. */
internal object PlaygroundChanges {
    private val gson = Gson()
    internal val iconModeKeys = setOf(Keys.KEY_ISLAND_ICON_COLOR_MODE, Keys.KEY_ISLAND_ICON_MATERIAL_YOU, Keys.KEY_ISLAND_ICON_COLOR_FALLBACK)
    internal val animationStyleKeys = setOf(Keys.KEY_ISLAND_ANIMATION_STYLE, Keys.KEY_ISLAND_ANIMATION_SMOOTH_VARIANT)
    private val visibilityKeys = setOf(Keys.KEY_ISLAND_SHOW_WHEN, Keys.KEY_ISLAND_HIDE_WHEN_SCREEN_OFF)
    private val hapticKeys = setOf(IslandHapticCodec.ENABLED, IslandHapticCodec.BASE_TYPE, IslandHapticCodec.BASE_INTENSITY) +
        IslandHapticTarget.entries.map(IslandHapticCodec::targetKey)
    private val sourceGroups = islandSourceLabels.values.mapTo(hashSetOf()) { it.title }
    private val groups = setOf(
        R.string.island_section_placement, R.string.island_section_visuals, R.string.island_section_duration,
        R.string.island_tab_section_elements, R.string.island_tab_section_behavior, R.string.island_section_interactions,
        R.string.island_bubbles_layout_section, R.string.island_section_notifications, R.string.duo_show_media_title,
        R.string.island_brief_title, R.string.island_progress_notifications_title, R.string.island_haptics_title,
    ) + sourceGroups
    private val catalog by lazy {
        AppAutomationCatalog.entries.filter { it.canWrite && it.groupRes in groups }
    }
    // These are not transferable consent, system controls, privacy settings or derived runtime state.
    private fun excluded(key: String) = key == Keys.KEY_ISLAND_ENABLED || key.startsWith("island_otp_") ||
        key.contains("heads_up") || key.contains("hide_status_bar") || key.contains("hide_icons") ||
        key.contains("consent") || key.contains("learned") || key.contains("trust") || key.contains("shizuku") ||
        key.contains("permission") || key.contains("display_rules") || key.contains("hide_live_updates") ||
        key.contains("dynamic_hide_status_bar") || key.contains("compact_hide_status_bar")

    private fun entry(key: String): AppAutomationSetting? = catalog.firstOrNull { it.id == key }
        ?: catalog.firstOrNull { it.preferenceKeys == setOf(key) }

    private fun supported(key: String): Boolean {
        val base = key.substringBefore('@')
        if (excluded(base)) return false
        if (key != base && SharedSettingSchema.specOf(key) == null) return false
        return base in iconModeKeys || base in hapticKeys || IslandRenderSettings.accepts(key) ||
            (base.startsWith("island_") && SharedSettingSchema.specOf(key) != null)
    }

    private fun valid(context: Context, key: String, value: Any?): Boolean {
        val base = key.substringBefore('@')
        if (!supported(key)) return false
        if (value == null) return key.contains('@') || base in iconModeKeys ||
            base in hapticKeys && base != IslandHapticCodec.ENABLED ||
            listOf(Keys.KEY_ISLAND_CHIP_PREFIX, Keys.KEY_ISLAND_LAUNCHER_MODE_PREFIX,
                Keys.KEY_ISLAND_ROTATION_MODE_PREFIX, Keys.KEY_ISLAND_BRIEF_ONLY_PREFIX).any { base.startsWith(it) }
        if (base in hapticKeys) {
            if (value !is String) return false
            return when (base) {
                IslandHapticCodec.ENABLED -> value in setOf("true", "false") &&
                    (value == "false" || entry(base)?.permits(context, value) == true)
                IslandHapticCodec.BASE_TYPE -> pl.nes0x.nesland.haptics.IslandHapticType.entries.any { it.wire == value }
                IslandHapticCodec.BASE_INTENSITY -> value.toFloatOrNull()?.let { it in 0.1f..1f } == true
                else -> pl.nes0x.nesland.haptics.IslandHapticOverride.parse(value).encode() == value
            }
        }
        if (base == Keys.KEY_REDUCED_VISUAL_COST) return value is Boolean
        val spec = SharedSettingSchema.specOf(key) ?: return false
        val cleaned = spec.clean(gson.toJsonTree(value)) ?: return false
        if (cleaned != value) return false // never silently coerce a reviewed value
        // Only app-local UI preferences are eligible. Gesture action records are configured
        // through their guarded editor rather than applying a serialized draft action.
        if (spec == com.sameerasw.essentials.domain.configshare.SharedSettingSpec.GestureAction) return false
        // Ordinary source enabling and other guarded single-key toggles use the same capability
        // check as the host automation registry. No permission request or device action here.
        val setting = entry(base)
        if (setting?.id == base && setting.type == AppAutomationValue.Bool && value is Boolean) {
            if (!runCatching { setting.permits(context, value.toString()) }.getOrDefault(false)) return false
        }
        return true
    }

    private fun defaultAlreadyEffective(context: Context, key: String, value: Any?): Boolean {
        if (value == null) return true
        if (key in iconModeKeys || key.contains('@') || !supported(key)) return false
        val setting = entry(key) ?: return false
        return setting.id == key && setting.preferenceKeys == setOf(key) &&
            runCatching { setting.normalize(value.toString()) == setting.read(context) }.getOrDefault(false)
    }

    private fun groupId(key: String): String = when (key) {
        in iconModeKeys -> Keys.KEY_ISLAND_ICON_COLOR_MODE
        in animationStyleKeys -> Keys.KEY_ISLAND_ANIMATION_STYLE
        else -> key
    }

    internal fun coupledKeys(key: String): Set<String> = when (key) {
        in iconModeKeys -> iconModeKeys
        in animationStyleKeys -> animationStyleKeys
        in visibilityKeys -> visibilityKeys
        else -> setOf(key)
    }

    private fun paletteMode(values: Map<String, *>): String {
        if (values[Keys.KEY_ISLAND_ICON_COLOR_MODE] == null && values[Keys.KEY_ISLAND_ICON_MATERIAL_YOU] == null) {
            return com.sameerasw.essentials.island.model.IslandIconColorMode.Wallpaper.wire
        }
        return com.sameerasw.essentials.island.model.IslandIconColorMode.fromStored(
            values[Keys.KEY_ISLAND_ICON_COLOR_MODE] as? String,
            values[Keys.KEY_ISLAND_ICON_MATERIAL_YOU] as? Boolean ?: true,
        ).wire
    }

    private fun category(base: String, setting: AppAutomationSetting?): Int {
        if (base in hapticKeys) return R.string.island_haptics_title
        if (base in Keys.ISLAND_MOTION_KEYS || base == Keys.KEY_ISLAND_ANIMATION_SMOOTH_VARIANT ||
            base == Keys.KEY_REDUCED_VISUAL_COST || base == Keys.KEY_ISLAND_PREVIEW_RING) return R.string.settings_section_animations
        val group = setting?.groupRes
        if (group in sourceGroups) return R.string.island_sources_title
        if (group == R.string.island_tab_section_elements) return R.string.island_sources_title
        if (group != null) return group
        val feature = FeatureRegistry.ALL_FEATURES.firstOrNull { feature ->
            feature.parentFeatureId == "Island" && feature.searchableSettings.any { it.targetSettingHighlightKey == base }
        }
        return feature?.title ?: when {
            base.startsWith("island_brief_") -> R.string.island_brief_title
            base.startsWith("island_media_") -> R.string.duo_show_media_title
            base.startsWith("island_notif_") -> R.string.island_section_notifications
            listOf("time", "battery", "calendar", "timer", "alarm", "call", "signal", "network", "navigation", "devices", "starlink", "sound_mode", "caffeinate").any { base.startsWith("island_${it}_") } -> R.string.island_sources_title
            else -> R.string.island_section_visuals
        }
    }

    private val specialLabels = mapOf(
        Keys.KEY_ISLAND_USE_AUTO_DETECT to R.string.island_auto_align_camera,
        Keys.KEY_ISLAND_ICON_COLOR_CUSTOM to R.string.island_icon_color_custom,
        Keys.KEY_ISLAND_BORDER_OUTLINE_COLOR to R.string.playground_outline_color,
        Keys.KEY_ISLAND_GLOW_COLOR to R.string.playground_glow_color,
        Keys.KEY_ISLAND_GLOW_DYNAMIC to R.string.playground_glow_dynamic,
        Keys.KEY_ISLAND_PULSE_SHADOW_SPREAD_DP to R.string.island_pulse_shadow_spread_title,
        Keys.KEY_ISLAND_PULSE_SHADOW_DURATION_MS to R.string.island_pulse_shadow_duration_title,
        Keys.KEY_ISLAND_ANIMATION_SMOOTH_VARIANT to R.string.island_animation_variant_title,
        Keys.KEY_ISLAND_STATUSBAR_AWARE_WIDTH to R.string.playground_statusbar_width,
        Keys.KEY_ISLAND_PREVIEW_STAGE to R.string.island_settings_preview_stage,
        Keys.KEY_REDUCED_VISUAL_COST to R.string.label_reduced_visual_cost,
    )

    private fun title(context: Context, base: String, setting: AppAutomationSetting?): Int {
        if (base in hapticKeys && setting?.id != base) return setting?.groupRes ?: R.string.island_haptics_title
        if (setting != null) return setting.titleRes
        specialLabels[base]?.let { return it }
        FeatureRegistry.ALL_FEATURES.asSequence().filter { it.parentFeatureId == "Island" }
            .flatMap { it.searchableSettings.asSequence() }.firstOrNull { it.targetSettingHighlightKey == base }
            ?.let { return it.title }
        for (name in listOf("${base}_title", base)) {
            val resource = context.resources.getIdentifier(name, "string", context.resources.getResourcePackageName(R.string.playground_mode_title))
            if (resource != 0) return resource
        }
        return 0
    }

    fun review(context: Context, session: Long, revision: Int, drafts: Map<String, Any?>,
               baseline: Map<String, Any?>, current: Map<String, *>): PlaygroundReview {
        val changed = drafts.filter { (key, value) ->
            current[key] != value && !(current[key] == null && defaultAlreadyEffective(context, key, value))
        }
        var unavailable = 0
        var conflicts = 0
        val rows = changed.entries.groupBy { groupId(it.key) }.mapNotNull { (id, entries) ->
            val base = id.substringBefore('@')
            val setting = entry(base)
            val values = entries.associate { it.key to it.value }
            val label = if (values.keys.all(::supported)) title(context, base, setting) else 0
            // Coupled keys represent one user-facing selection. If any part conflicts, keep all
            // of it untouched, including a sibling that was written externally during the session.
            if (coupledKeys(id).any { it in baseline && current[it] != baseline[it] }) {
                conflicts++
                null
            } else if (label == 0 || values.any { (key, value) -> !valid(context, key, value) }) {
                unavailable++
                null
            } else {
                val before = values.keys.associateWith { current[it] }
                val displayKey = id.takeIf { it in values } ?: values.keys.first()
                PlaygroundChange(id, label, category(base, setting), values, before,
                    (setting?.type as? AppAutomationValue.Choice)?.options.orEmpty(),
                    setting?.groupRes?.takeIf { it in sourceGroups && it != label },
                    when (id) {
                        Keys.KEY_ISLAND_ICON_COLOR_MODE -> paletteMode(current)
                        Keys.KEY_ISLAND_SHOW_WHEN -> Keys(context).getIslandShowWhen()
                        else -> before[displayKey]
                    },
                    if (id == Keys.KEY_ISLAND_ICON_COLOR_MODE) paletteMode(current + values) else values[displayKey],
                )
            }
        }.sortedWith(compareBy({ it.category }, { it.title }, { it.id }))
        return PlaygroundReview(session, revision, rows, unavailable, conflicts)
    }
}
