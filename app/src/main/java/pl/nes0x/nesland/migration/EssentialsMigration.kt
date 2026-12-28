package pl.nes0x.nesland.migration

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import pl.nes0x.nesland.config.PreferenceDocuments
import pl.nes0x.nesland.config.PreferenceType
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.StatusBarIconRegistry
import com.sameerasw.essentials.domain.configshare.ConfigParseError
import com.sameerasw.essentials.domain.configshare.ConfigParseResult
import com.sameerasw.essentials.domain.configshare.ConfigShareDescriptor
import com.sameerasw.essentials.domain.configshare.ConfigShareManager
import com.sameerasw.essentials.domain.configshare.ConfigShareRegistry
import com.sameerasw.essentials.domain.configshare.ParsedConfig
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
data class EssentialsInstallation(
    val installed: Boolean,
    val enabled: Boolean,
    val accessibilityEnabled: Boolean,
    val notificationAccessEnabled: Boolean,
    val versionName: String?,
)

class MigrationSection internal constructor(
    val id: String,
    val featureId: String,
    val titleRes: Int,
    val count: Int,
    val defaultSelected: Boolean,
    internal val entries: Map<String, Any>,
)

class MigrationPlan internal constructor(
    val sections: List<MigrationSection>,
    val ignoredCount: Int,
    val isFullBackup: Boolean,
) {
    val defaultSectionIds: Set<String> get() = sections.filter { it.defaultSelected }.mapTo(linkedSetOf()) { it.id }
}

sealed interface MigrationReadResult {
    data class Success(val plan: MigrationPlan) : MigrationReadResult
    data class Failure(val error: ConfigParseError) : MigrationReadResult
}

/**
 * Imports user-selected Essentials exports. Never reads the other application's private files,
 * requests permissions, restores opaque automation data or clears the local preference store.
 */
object EssentialsMigration {
    const val ESSENTIALS_PACKAGE = "com.sameerasw.essentials"
    private const val ESSENTIALS_FORMAT = "essentials-config"
    private const val ESSENTIALS_PREFS = "essentials_prefs"
    private const val MAX_FULL_BYTES = 4 * 1024 * 1024
    private const val MAX_FULL_KEYS = 10_000
    private val gson = Gson()
    private val featureIds = listOf("Island", "Duo", "Statusbar icons")
    private val descriptors get() = featureIds.mapNotNull(ConfigShareRegistry::descriptorFor)
    private val iconKeys by lazy { StatusBarIconRegistry.ALL_ICONS.mapTo(hashSetOf()) { it.preferencesKey } }

    @Suppress("DEPRECATION")
    fun detect(context: Context): EssentialsInstallation {
        val info = try {
            context.packageManager.getPackageInfo(ESSENTIALS_PACKAGE, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }
        if (info == null) return EssentialsInstallation(false, false, false, false, null)
        val accessibility = runCatching {
            context.getSystemService(AccessibilityManager::class.java)
                ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?.any { it.resolveInfo.serviceInfo.packageName == ESSENTIALS_PACKAGE } == true
        }.getOrDefault(false)
        val notificationAccess = runCatching {
            ESSENTIALS_PACKAGE in NotificationManagerCompat.getEnabledListenerPackages(context)
        }.getOrDefault(false)
        return EssentialsInstallation(true, info.applicationInfo?.enabled == true, accessibility, notificationAccess, info.versionName)
    }

    /** Only an explicitly selected content URI is read; no persistable access is taken. */
    suspend fun read(context: Context, uri: Uri): MigrationReadResult = withContext(Dispatchers.IO) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@withContext failure(ConfigParseError.INVALID)
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext failure(ConfigParseError.INVALID)
            val text = PreferenceDocuments.read(stream, MAX_FULL_BYTES) ?: return@withContext failure(ConfigParseError.TOO_LARGE)
            parse(context, text)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failure(ConfigParseError.INVALID)
        }
    }

    fun parse(context: Context, text: String): MigrationReadResult =
        parse(text, context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).all)

    internal fun parse(text: String, local: Map<String, *>): MigrationReadResult {
        if (text.toByteArray(Charsets.UTF_8).size > MAX_FULL_BYTES) return failure(ConfigParseError.TOO_LARGE)
        val root = PreferenceDocuments.parse(text) ?: return failure(ConfigParseError.INVALID)
        return when {
            root.has("format") -> parseFeature(root, text, local)
            root.has(ESSENTIALS_PREFS) -> parseFull(root, local)
            else -> failure(ConfigParseError.INVALID)
        }
    }

    private fun parseFeature(root: JsonObject, text: String, local: Map<String, *>): MigrationReadResult {
        if (text.toByteArray(Charsets.UTF_8).size > ConfigShareManager.MAX_BYTES) return failure(ConfigParseError.TOO_LARGE)
        if (root.text("format") != ESSENTIALS_FORMAT) return failure(ConfigParseError.INVALID)
        val schema = root.get("schema")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
            ?.asString?.toIntOrNull() ?: return failure(ConfigParseError.INVALID)
        if (schema > ConfigShareManager.SCHEMA) return failure(ConfigParseError.NEWER_SCHEMA)
        if (schema != ConfigShareManager.SCHEMA) return failure(ConfigParseError.INVALID)
        val feature = root.text("feature") ?: return failure(ConfigParseError.INVALID)
        val descriptor = descriptors.firstOrNull { it.featureId == feature } ?: return failure(ConfigParseError.NEWER_SCHEMA)
        val data = root.get("data") as? JsonObject ?: return failure(ConfigParseError.INVALID)
        if (data.size() > 600) return failure(ConfigParseError.TOO_LARGE)
        val sections = validatedSections(descriptor, data, local)
        return plan(sections, data.size(), false)
    }

    private fun parseFull(root: JsonObject, local: Map<String, *>): MigrationReadResult {
        val primary = root.get(ESSENTIALS_PREFS) as? JsonObject ?: return failure(ConfigParseError.INVALID)
        val total = root.entrySet().sumOf { (_, value) -> (value as? JsonObject)?.size()?.toLong() ?: 1L }
        if (total > MAX_FULL_KEYS) return failure(ConfigParseError.TOO_LARGE)
        val sections = descriptors.flatMap { validatedSections(it, primary, local) }
        return plan(sections, total.toInt(), true)
    }

    /**
     * The full export contains typed entries from numerous private preference files. Convert only
     * known entries from the primary file into a standard feature import and reuse its validation.
     */
    private fun validatedSections(
        descriptor: ConfigShareDescriptor,
        data: JsonObject,
        local: Map<String, *>,
    ): List<MigrationSection> {
        val supported = JsonObject()
        data.entrySet().forEach { (key, raw) ->
            if (!allowedKey(descriptor, key)) return@forEach
            val obj = raw as? JsonObject ?: return@forEach
            val value = obj.get("value") ?: return@forEach
            val type = obj.text("type")?.let(PreferenceType::fromWire) ?: return@forEach
            val clean = typedClean(key, type, value) ?: return@forEach
            supported.add(key, JsonObject().apply {
                addProperty("type", type.wire)
                add("value", gson.toJsonTree(clean))
            })
        }
        if (supported.size() == 0) return emptyList()
        val document = JsonObject().apply {
            addProperty("format", ESSENTIALS_FORMAT)
            addProperty("schema", ConfigShareManager.SCHEMA)
            addProperty("feature", descriptor.featureId)
            add("data", supported)
        }
        val parsed = (ConfigShareManager.parseWithLocal(descriptor, document.toString()) { local } as? ConfigParseResult.Success)?.config
            ?: return emptyList()
        return descriptor.sections.mapNotNull { section ->
            val entries = parsed.entriesBySection[section.id] ?: return@mapNotNull null
            MigrationSection(
                id = "${descriptor.featureId}:${section.id}",
                featureId = descriptor.featureId,
                titleRes = section.titleRes,
                count = entries.size,
                defaultSelected = section.defaultSelected,
                entries = entries.toMap(),
            )
        }
    }

    private fun allowedKey(descriptor: ConfigShareDescriptor, key: String): Boolean {
        if (descriptor.sectionOf(key) == null || SharedSettingSchema.specOf(key) == null) return false
        // The general sharing schema accepts a pattern for icons; migration only accepts actual icons.
        if (descriptor.featureId == "Statusbar icons" && key.startsWith("icon_") && key !in iconKeys) return false
        return true
    }

    private fun typedClean(key: String, type: PreferenceType, value: JsonElement): Any? {
        // Check the declared storage type before applying feature-specific ranges.
        if (runCatching { type.decode(value) }.getOrNull() == null) return null
        val clean = runCatching { SharedSettingSchema.clean(key, value) }.getOrNull() ?: return null
        return clean.takeIf { PreferenceType.of(it) == type }
    }

    /**
     * Call only after explicit user confirmation. Recheck current preference types and the same
     * allowlist; never clear, modify platform permissions or write any foreign preference file.
     */
    fun apply(context: Context, plan: MigrationPlan, selectedSectionIds: Set<String>): Int {
        val local = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).all
        val selected = validatedSelection(plan, selectedSectionIds, local)
        return ConfigShareManager.apply(context, selected, selected.sectionIds)
    }

    internal fun validatedSelection(
        plan: MigrationPlan,
        selectedSectionIds: Set<String>,
        local: Map<String, *>,
    ): ParsedConfig {
        val bySection = linkedMapOf<String, Map<String, Any>>()
        for (descriptor in descriptors) {
            for (section in descriptor.sections) {
                val id = "${descriptor.featureId}:${section.id}"
                if (id !in selectedSectionIds) continue
                val candidate = plan.sections.firstOrNull { it.id == id && it.featureId == descriptor.featureId } ?: continue
                val validated = candidate.entries.mapNotNull { (key, value) ->
                    if (!allowedKey(descriptor, key) || descriptor.sectionOf(key) != section.id) return@mapNotNull null
                    val type = PreferenceType.of(value) ?: return@mapNotNull null
                    val current = local[key]
                    if (current != null && PreferenceType.of(current) != type) return@mapNotNull null
                    val clean = typedClean(key, type, gson.toJsonTree(value)) ?: return@mapNotNull null
                    key to clean
                }.toMap()
                if (validated.isNotEmpty()) bySection[id] = validated
            }
        }
        // All selected entries go through the ordinary configuration writer in one edit.
        return ParsedConfig("Essentials migration", "", 0, "", null, bySection)
    }

    private fun plan(sections: List<MigrationSection>, total: Int, full: Boolean): MigrationReadResult {
        if (sections.isEmpty()) return failure(ConfigParseError.EMPTY)
        return MigrationReadResult.Success(MigrationPlan(sections, (total - sections.sumOf { it.count }).coerceAtLeast(0), full))
    }

    private fun JsonObject.text(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

    private fun failure(error: ConfigParseError) = MigrationReadResult.Failure(error)
}
