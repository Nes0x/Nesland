package pl.nes0x.nesland.config

import android.content.Context
import android.net.Uri
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.configshare.ConfigShareManager
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.domain.configshare.SharedSettingSpec
import java.io.InputStream

internal enum class BackupFileKind { FULL, SELECTIVE, FEATURE, ESSENTIALS_FEATURE }

/** Identify the existing file formats before showing a confirmation or writing any settings. */
internal object NeslandBackupFiles {
    private const val MAX_FULL_BYTES = 16 * 1024 * 1024
    private const val MAX_ENTRIES = 20_000

    fun read(context: Context, uri: Uri): String? = runCatching {
        if (uri.scheme != "content") return@runCatching null
        context.contentResolver.openInputStream(uri)?.let(::readBounded)
    }.getOrNull()

    internal fun readBounded(stream: InputStream): String? = PreferenceDocuments.read(stream, MAX_FULL_BYTES)

    fun kind(text: String): BackupFileKind? {
        val bytes = text.toByteArray(Charsets.UTF_8).size
        if (bytes > MAX_FULL_BYTES) return null
        val root = PreferenceDocuments.parse(text) ?: return null
        if (!root.has("format")) return BackupFileKind.FULL.takeIf { decodeFiles(root) != null }
        if (bytes > ConfigShareManager.MAX_BYTES) return null
        return when (root.get("format")?.stringValue()) {
            NeslandConfigs.FORMAT -> BackupFileKind.SELECTIVE
            ConfigShareManager.FORMAT -> BackupFileKind.FEATURE
            "essentials-config" -> BackupFileKind.ESSENTIALS_FEATURE
            else -> null
        }
    }

    /** Decode all files before any editor can remove a local key. */
    fun full(text: String): Map<String, Map<String, Any>>? {
        if (text.toByteArray(Charsets.UTF_8).size > MAX_FULL_BYTES) return null
        return PreferenceDocuments.parse(text)?.let(::decodeFiles)
    }

    private fun decodeFiles(root: JsonObject): Map<String, Map<String, Any>>? {
        if (!root.has(SettingsRepository.PREFS_NAME) || root.keySet().any { it !in SettingsRepository.CONFIG_PREF_FILES }) return null
        val decoded = linkedMapOf<String, Map<String, Any>>()
        var entries = 0
        for ((fileName, rawFile) in root.entrySet()) {
            val file = rawFile as? JsonObject ?: return null
            if (file.size() > MAX_ENTRIES - entries) return null
            entries += file.size()
            val values = linkedMapOf<String, Any>()
            for ((key, raw) in file.entrySet()) {
                val item = raw as? JsonObject ?: return null
                val type = item.get("type")?.stringValue()?.let(PreferenceType::fromWire) ?: return null
                val value = item.get("value") ?: return null
                val result = runCatching { type.decode(value) }.getOrNull() ?: return null
                if (!SettingsRepository.isBackupKey(key)) continue
                values[key] = if (fileName == SettingsRepository.PREFS_NAME) {
                    compatibleValue(key, result) ?: return null
                } else result
            }
            if (values.isNotEmpty() || file.size() == 0) decoded[fileName] = values
        }
        return decoded.takeIf { it.values.any { file -> file.isNotEmpty() } }
    }

    // On a fresh install there is no previous value to check against. Preserve unknown private
    // settings and historical integer dimensions, without applying the sharing preset ranges.
    private fun compatibleValue(key: String, value: Any): Any? = when (SharedSettingSchema.specOf(key)) {
        SharedSettingSpec.Bool -> value as? Boolean
        is SharedSettingSpec.IntRange -> value as? Int
        is SharedSettingSpec.LongRange -> value as? Long
        is SharedSettingSpec.FloatRange -> if (value is Int) value.toFloat() else value as? Float
        is SharedSettingSpec.NameSet -> value as? Set<*>
        SharedSettingSpec.SportsFilter -> (value as? String)?.takeIf(com.sameerasw.essentials.domain.model.SportsOptions::validFilter)
        SharedSettingSpec.ClockApp -> (value as? String)?.takeIf(com.sameerasw.essentials.utils.ClockAppPreference::isValid)
        is SharedSettingSpec.Choice, is SharedSettingSpec.HexColor,
        is SharedSettingSpec.CsvList, SharedSettingSpec.GestureAction -> value as? String
        null -> value
    }

    private fun JsonElement.stringValue(): String? = takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

}
