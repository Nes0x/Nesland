package pl.nes0x.nesland.config

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.StatusBarIconRegistry
import com.sameerasw.essentials.domain.configshare.ConfigShareManager
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.utils.PermissionUtils
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.utils.StatusBarManager
import com.sameerasw.essentials.utils.applySavedStatusBarIconBlacklist
import pl.nes0x.nesland.R
import pl.nes0x.nesland.migration.EssentialsMigration
import pl.nes0x.nesland.migration.MigrationPlan
import pl.nes0x.nesland.migration.MigrationReadResult

enum class NeslandPreset(val titleRes: Int, val descriptionRes: Int) {
    MINIMAL(R.string.preset_minimal_title, R.string.preset_minimal_summary),
    DAILY(R.string.preset_daily_title, R.string.preset_daily_summary),
    ACTIVE(R.string.preset_active_title, R.string.preset_active_summary),
}

/** Named, selective configuration files and curated, explicitly applied profiles. */
object NeslandConfigs {
    internal const val FORMAT = "nesland-personal-config"
    private val gson = Gson()
    private val iconKeys = StatusBarIconRegistry.ALL_ICONS.mapTo(hashSetOf()) { it.preferencesKey }

    private val builtInSources = setOf(
        "media", "calendar", "conscious_gate", "flashlight", "calls", "timers",
        "network", "signal", "sound_mode", "alarm", "travel", "caffeinate",
        "nfc", "other_profile", "google_sports",
        "devices", "navigation", "hotspot", "device_state", "starlink",
    )

    internal fun presetValues(preset: NeslandPreset): Map<String, Any> {
        val daily = setOf("media", "calls", "timers", "navigation", "alarm")
        val active = daily + setOf("calendar", "network", "signal", "sound_mode", "travel", "caffeinate", "hotspot")
        val visible = when (preset) {
            NeslandPreset.MINIMAL -> emptySet()
            NeslandPreset.DAILY -> daily
            NeslandPreset.ACTIVE -> active
        }
        return buildMap {
            builtInSources.forEach { put("island_show_$it", it in visible) }
            put("island_show_time_battery", true)
            put("island_show_battery", true)
            put("island_show_notifications", true)
            put("island_time_battery_launcher_only", false)
            put("island_battery_only_low", false)
            put(SettingsRepository.KEY_ISLAND_BATTERY_DISPLAY_MODE, com.sameerasw.essentials.island.model.BatteryDisplayMode.Always.wire)
            put("island_hide_live_updates", preset == NeslandPreset.MINIMAL)
            put("island_brief_enabled", preset != NeslandPreset.MINIMAL)
            put("island_max_items", when (preset) {
                NeslandPreset.MINIMAL -> 3
                NeslandPreset.DAILY -> 4
                NeslandPreset.ACTIVE -> 6
            })
            // The ready-made profiles deliberately provide their own status-bar preferences.
            if (preset == NeslandPreset.MINIMAL) {
                iconKeys.forEach { put(it, false) }
                put("hide_system_icons", true)
                put("hide_system_icons_locked_only", false)
                put("hide_clock", true)
                put("hide_notification_icons", true)
            } else {
                StatusBarIconRegistry.ALL_ICONS.forEach { put(it.preferencesKey, it.defaultVisible) }
                put("hide_system_icons", false)
                put("hide_clock", false)
                put("hide_notification_icons", false)
            }
        }
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).all

    private fun typedData(values: Map<String, *>): JsonObject = JsonObject().apply {
        values.forEach { (key, value) ->
            if (SharedSettingSchema.specOf(key) == null || (key.startsWith("icon_") && key !in iconKeys)) return@forEach
            val type = PreferenceType.of(value)?.wire ?: return@forEach
            add(key, JsonObject().apply {
                addProperty("type", type)
                add("value", gson.toJsonTree(value))
            })
        }
    }

    private fun validate(data: JsonObject, current: Map<String, *>): MigrationPlan? {
        // Reuse the migration allowlist, type/range validation, section labels and apply path.
        val document = JsonObject().apply { add("essentials_prefs", data) }
        return (EssentialsMigration.parse(document.toString(), current) as? MigrationReadResult.Success)?.plan
    }

    internal fun snapshot(values: Map<String, *>): MigrationPlan? = validate(typedData(values), values)
    fun snapshot(context: Context): MigrationPlan? = snapshot(preferences(context))

    fun export(plan: MigrationPlan, name: String, selected: Set<String>): String? {
        val values = plan.sections.filter { it.id in selected }.flatMap { it.entries.entries }
            .associate { it.key to it.value }
        if (values.isEmpty() || name.trim().isEmpty()) return null
        return gson.toJson(JsonObject().apply {
            addProperty("format", FORMAT)
            addProperty("schema", 1)
            addProperty("name", name.trim().take(80))
            add("data", typedData(values))
        }).takeIf { it.toByteArray(Charsets.UTF_8).size <= ConfigShareManager.MAX_BYTES }
    }

    fun parse(context: Context, text: String): MigrationPlan? = parse(text, preferences(context))

    internal fun parse(text: String, local: Map<String, *>): MigrationPlan? {
        if (text.toByteArray(Charsets.UTF_8).size > ConfigShareManager.MAX_BYTES) return null
        val root = PreferenceDocuments.parse(text) ?: return null
        if (root.get("format")?.toString() != "\"$FORMAT\"" || root.get("schema")?.toString() != "1") return null
        val data = root.get("data") as? JsonObject ?: return null
        return validate(data, local)
    }

    fun read(context: Context, uri: Uri): MigrationPlan? = runCatching {
        if (uri.scheme != "content") return@runCatching null
        val text = context.contentResolver.openInputStream(uri)?.let(ConfigShareManager::readLimited) ?: return@runCatching null
        parse(text, preferences(context))
    }.getOrNull()

    fun preview(context: Context, preset: NeslandPreset): MigrationPlan? =
        validate(typedData(presetValues(preset)), preferences(context))

    fun apply(context: Context, plan: MigrationPlan, selected: Set<String>): Int {
        val count = EssentialsMigration.apply(context, plan, selected)
        if (count > 0) refreshStatusBar(context, plan, selected)
        return count
    }

    fun applyPreset(context: Context, plan: MigrationPlan, preset: NeslandPreset): Int {
        val local = preferences(context)
        val selected = EssentialsMigration.validatedSelection(plan, plan.defaultSectionIds, local)
        // The curated Minimal profile may enable existing icon control, not permissions or services.
        // Never set that switch when neither existing system privilege is available.
        val iconControl = preset == NeslandPreset.MINIMAL &&
            (PermissionUtils.canWriteSecureSettings(context) || ShellUtils.hasPermission(context))
        val entries = if (iconControl) selected.entriesBySection +
            ("preset-status-control" to mapOf(SettingsRepository.KEY_STATUS_BAR_ICON_CONTROL_ENABLED to true))
        else selected.entriesBySection
        val config = selected.copy(entriesBySection = entries)
        val count = ConfigShareManager.apply(context, config, config.sectionIds)
        if (count > 0) refreshStatusBar(context, plan, plan.defaultSectionIds)
        return count
    }

    private fun refreshStatusBar(context: Context, plan: MigrationPlan, selected: Set<String>) {
        if (plan.sections.none { it.id in selected && it.featureId == "Statusbar icons" }) return
        applySavedStatusBarIconBlacklist(context)
        StatusBarManager.update(context)
    }
}
