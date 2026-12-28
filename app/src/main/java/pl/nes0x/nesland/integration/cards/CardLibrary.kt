package pl.nes0x.nesland.integration.cards

import android.content.Context
import pl.nes0x.nesland.R
import pl.nes0x.islandkit.cards.configuration.validation.modeLabelResource
import androidx.core.content.edit
import java.util.UUID
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.MAX_REQUEST_CHARS
import pl.nes0x.taskerislandintegration.builder.DraftImport

data class CardProject(val identifier: String, val name: String, val kind: String, val json: String)

/** Standalone project library for cards built in Nesland. Stored in private preferences. */
class CardLibrary(context: Context) {
    private val context = context.applicationContext
    private val preferences = context.getSharedPreferences("nesland_card_projects", Context.MODE_PRIVATE)

    fun list(): List<CardProject> = preferences.all.mapNotNull { (identifier, value) ->
        runCatching {
            val document = ConfigurationJson.readDocument(value as String)
            CardProject(identifier, document.getString("name"), document.getString("kind"), document.getString("json"))
        }.getOrNull()
    }.sortedBy { it.name.lowercase() }

    fun save(
        name: String,
        kind: String,
        json: String,
        identifier: String = UUID.randomUUID().toString(),
    ): String {
        val record = validatedRecord(name, kind, json)
        preferences.edit { putString(identifier, record) }
        return identifier
    }

    private fun validatedRecord(name: String, kind: String, json: String): String {
        require(name.isNotBlank()) { context.getString(R.string.studio_name_required) }
        require(json.length <= MAX_REQUEST_CHARS) {
            context.getString(pl.nes0x.islandkit.cards.core.R.string.inline_payload_too_large_for_ipc_19cbeff0)
        }
        val draft = DraftImport.parse(context, json, nativePresentationEnabled = true)
        require(draft.mode == kind) { context.getString(R.string.studio_type_mismatch) }
        draft.validate(context, nativePresentationEnabled = true)
        return ConfigurationJson.document(
            "name" to name.trim(),
            "kind" to kind,
            "json" to ConfigurationJson.publicDocument(draft.original),
        )
    }

    fun delete(identifier: String) = preferences.edit { remove(identifier) }

    /** Import TaskerIslandIntegration or Nesland JSON documents into saved projects. */
    fun importJson(text: String): List<CardProject> {
        val records = CardExport.parseMany(text).map { parsed ->
            val identifier = UUID.randomUUID().toString()
            val name = parsed.name.ifBlank { modeLabelResource(parsed.kind)?.let(context::getString).orEmpty() }
            val record = validatedRecord(name, parsed.kind, parsed.json)
            val document = ConfigurationJson.readDocument(record)
            CardProject(identifier, document.getString("name"), document.getString("kind"), document.getString("json")) to record
        }
        // Validate the entire import before changing the library.
        preferences.edit { records.forEach { (project, record) -> putString(project.identifier, record) } }
        return records.map { it.first }
    }
}
