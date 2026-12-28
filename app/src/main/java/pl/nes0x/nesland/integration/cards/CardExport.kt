package pl.nes0x.nesland.integration.cards

import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.nesland.R
import pl.nes0x.islandkit.cards.configuration.ConfigurationProblem
import org.json.JSONObject
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.fieldValueOrAlias
import pl.nes0x.islandkit.cards.configuration.normalizeBriefTap
import pl.nes0x.islandkit.cards.configuration.normalizedKind
import pl.nes0x.islandkit.cards.configuration.parseConfiguration
import pl.nes0x.islandkit.cards.configuration.stringValue

data class ParsedCard(val name: String, val kind: String, val json: String)

/**
 * JSON import/export shared by the Card Studio, the Card Library and automation extra strings.
 * Accepts the same document format as TaskerIslandIntegration, so cards move between both apps.
 */
object CardExport {
    private val metadataFields = setOf("_exp", "token")

    /** One pretty JSON document for a saved card or command. Private fields stay in storage only. */
    fun pretty(configuration: IslandConfiguration, original: JSONObject = JSONObject()): String {
        val encoded = ConfigurationJson.encode(configuration, original)
        return encoded.toString(2).replace("\\/", "/")
    }

    /** Compact wire document used inside Tasker-style `json:` extras and library records. */
    fun compact(configuration: IslandConfiguration): String {
        val encoded = ConfigurationJson.encode(configuration, JSONObject())
        return encoded.toString().replace("\\/", "/")
    }

    /** Accepts one JSON object, an array of objects, or a `json:` prefixed payload. */
    fun parseMany(text: String): List<ParsedCard> {
        val raw = text.trim().removePrefix("json:").trim()
        if (raw.isEmpty()) throw ConfigurationProblem(R.string.studio_paste_first)
        val documents: List<JSONObject> = if (raw.startsWith("[")) {
            val array = ConfigurationJson.parseCollection(raw)
            (0 until array.length()).map { index ->
                array.optJSONObject(index) ?: throw ConfigurationProblem(R.string.studio_entry_invalid, index + 1)
            }
        } else {
            listOf(ConfigurationJson.parse(raw))
        }
        if (documents.isEmpty()) throw ConfigurationProblem(R.string.studio_empty_list)
        return documents.map(::parseCard)
    }

    private fun parseCard(document: JSONObject): ParsedCard {
        ConfigurationJson.checkTargets(document)
        val fields = parseConfiguration(document).toMutableMap()
        fields.keys.removeAll(metadataFields)
        if (fields.stringValue(CardCommand.FIELD).isNotBlank()) throw ConfigurationProblem(R.string.studio_command_import)
        val kind = fields.normalizedKind()
        if (kind !in CardEntries.kinds) throw ConfigurationProblem(R.string.studio_unknown_type, kind)
        if (kind == CardKind.BRIEF.wire) fields.normalizeBriefTap()
        fields["kind"] = kind
        val name = fields.fieldValueOrAlias(kind, "title")
            .ifBlank { fields.stringValue("subtitle") }
            .ifBlank { fields.stringValue("text") }
            .ifBlank { fields.stringValue("key") }
        val encoded = ConfigurationJson.encode(fields, document)
        return ParsedCard(name, kind, encoded.toString().replace("\\/", "/"))
    }
}
