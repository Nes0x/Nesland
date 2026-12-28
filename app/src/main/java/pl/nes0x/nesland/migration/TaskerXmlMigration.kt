package pl.nes0x.nesland.migration

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler
import pl.nes0x.islandkit.cards.configuration.TOKEN_LIMIT
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.nesland.BuildConfig
import pl.nes0x.nesland.integration.tasker.NeslandTaskerProtocol
import pl.nes0x.taskerislandintegration.tasker.IslandQueryType
import pl.nes0x.taskerislandintegration.tasker.TaskerBlock
import pl.nes0x.taskerislandintegration.tasker.TaskerXmlDefinition
import pl.nes0x.taskerislandintegration.tasker.TaskerXmlRecord
import pl.nes0x.taskerislandintegration.tasker.TaskerEventFilter
import pl.nes0x.taskerislandintegration.tasker.TaskerFields
import java.io.StringReader
import java.io.OutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.SAXParserFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.xml.sax.InputSource

/** Explicitly selected Tasker exports only. No live Tasker database or app data access. */
internal object TaskerXmlMigration {
    internal const val OLD_PACKAGE = "pl.nes0x.taskerislandintergration"
    private const val OLD_BLOCK = "ti_block"
    private const val TOKEN = "ti_field_token"
    private const val REPLACE_KEYS = "net.dinglisch.android.tasker.extras.VARIABLE_REPLACE_KEYS"
    private const val SUB_BUNDLE = "net.dinglisch.android.tasker.subbundled"
    private const val MAX_BYTES = 8 * 1024 * 1024
    private const val MAX_NODES = 50_000
    private const val MAX_DEPTH = 64
    private val roots = TaskerXmlDefinition.entries.associateBy { it.tag }

    enum class ExportKind(val filename: String) {
        PROFILE("nesland-migrated.prf.xml"),
        TASK("nesland-migrated.tsk.xml"),
        PROJECT("nesland-migrated.prj.xml"),
    }

    /** Preview exposes counts only; its reviewed document is never logged or serialized into state. */
    class Plan internal constructor(
        val kind: ExportKind,
        val actions: Int,
        val events: Int,
        val states: Int,
        val unsupported: Int,
        private val document: Document,
        private val migrated: List<Element>,
    ) {
        val converted get() = actions + events + states

        /** Only called after explicit confirmation and a local SAF destination check. */
        fun writeCopy(output: OutputStream, currentToken: String?) = with(TaskerXmlMigration) {
            // Keep the reviewed in-memory copy free of credentials, even when writing fails.
            try {
                if (!currentToken.isNullOrBlank()) {
                    require(currentToken.length <= TOKEN_LIMIT)
                    migrated.forEach { it.putTyped(TOKEN, currentToken, "java.lang.String") }
                }
                TransformerFactory.newInstance().newTransformer()
                    .transform(DOMSource(document), StreamResult(output))
            } finally {
                migrated.forEach { it.removeTyped(TOKEN) }
            }
        }
    }

    fun inspect(xml: String): Plan? = runCatching {
        require(xml.toByteArray(Charsets.UTF_8).size <= MAX_BYTES)
        // Reject all DTDs/entities before any SAX or DOM parser sees them. A local file is untrusted.
        require(!xml.contains("<!DOCTYPE", ignoreCase = true) && !xml.contains("<!ENTITY", ignoreCase = true))
        val text = xml.removePrefix("\uFEFF")
        validateBounds(text)
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        builder.setEntityResolver { _, _ -> throw SAXException("External entities are not permitted") }
        builder.setErrorHandler(DefaultHandler())
        val document = builder.parse(InputSource(StringReader(text)))
        require(document.doctype == null)
        val root = document.documentElement
        require(root.tagName == "TaskerData")
        val definitions = root.elements()
        require(definitions.all { it.tagName in roots })
        val kind = exportKind(definitions) ?: return@runCatching null
        val migrated = mutableListOf<Element>()
        var actions = 0
        var events = 0
        var states = 0
        var unsupported = 0
        // Traverse element records structurally, never blindly replace substrings in XML or JSON.
        for (type in TaskerXmlRecord.entries) {
            val records = document.getElementsByTagName(type.tag)
            for (index in 0 until records.length) {
                val record = records.item(index) as Element
                if (!record.hasCompanionIdentity()) continue
                val values = record.argument("Bundle", "arg0")?.child("Vals")
                val block = record.verifiedBlock(type, values)
                // Never transfer the old key, even for an unrecognized companion block.
                record.scrubCompanionCredentials()
                if (block == null || values == null) {
                    unsupported++
                    continue
                }
                val newEditor = NeslandTaskerProtocol.activity(block)
                record.child("code")!!.textContent = type.pluginCode(BuildConfig.APPLICATION_ID, newEditor).toString()
                record.argument("Str", "arg1")!!.textContent = BuildConfig.APPLICATION_ID
                record.argument("Str", "arg2")!!.textContent = newEditor
                values.removeTyped(OLD_BLOCK)
                values.putTyped(NeslandTaskerProtocol.BLOCK_KEY, block.name, "java.lang.String")
                values.putTyped(NeslandTaskerProtocol.MIGRATED_OUTPUT_KEY, "true", "java.lang.Boolean")
                migrated += values
                when (type) {
                    TaskerXmlRecord.EVENT -> {
                        values.renameEventFilter()
                        events++
                    }
                    TaskerXmlRecord.STATE -> states++
                    TaskerXmlRecord.ACTION -> actions++
                }
            }
        }
        Plan(kind, actions, events, states, unsupported, document, migrated)
    }.getOrNull()

    private fun exportKind(definitions: List<Element>): ExportKind? {
        val projects = definitions.count { roots[it.tagName] == TaskerXmlDefinition.PROJECT }
        val profiles = definitions.count { roots[it.tagName] == TaskerXmlDefinition.PROFILE }
        val tasks = definitions.count { roots[it.tagName] == TaskerXmlDefinition.TASK }
        // Never reinterpret a multi-project/full backup as a normal Tasker import file.
        return when {
            projects == 1 -> ExportKind.PROJECT
            projects != 0 -> null
            profiles == 1 -> ExportKind.PROFILE
            profiles == 0 && tasks == 1 -> ExportKind.TASK
            else -> null
        }
    }

    /** Bound depth and element count before building the DOM or invoking its serializer. */
    private fun validateBounds(text: String) {
        val reader = SAXParserFactory.newInstance().newSAXParser().xmlReader
        reader.entityResolver = org.xml.sax.EntityResolver { _, _ -> throw SAXException("External entities are not permitted") }
        reader.errorHandler = DefaultHandler()
        reader.contentHandler = object : DefaultHandler() {
            private var depth = 0
            private var nodes = 0
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: org.xml.sax.Attributes?) {
                if (++depth > MAX_DEPTH || ++nodes > MAX_NODES) throw SAXException("Tasker XML limit exceeded")
            }
            override fun endElement(uri: String?, localName: String?, qName: String?) { depth-- }
        }
        reader.parse(InputSource(StringReader(text)))
    }

    private fun Element.hasCompanionIdentity(): Boolean =
        elements().any { it.tagName == "Str" && (it.textContent == OLD_PACKAGE ||
            it.textContent.startsWith("$OLD_PACKAGE.Edit")) } && elements().any { it.tagName == "Bundle" }

    private fun Element.verifiedBlock(type: TaskerXmlRecord, values: Element?): TaskerBlock? {
        val parentTag = (parentNode as? Element)?.tagName
        if (parentTag != type.parent.tag) return null
        if (values == null || values.getAttribute("sr") != "val" ||
            argument("Str", "arg1")?.textContent != OLD_PACKAGE) return null
        val editor = argument("Str", "arg2")?.textContent ?: return null
        val block = TaskerBlock.entries.singleOrNull { it.activity == editor } ?: return null
        if (type != block.type.record) return null
        if (child("code")?.textContent?.trim()?.toIntOrNull() != type.pluginCode(OLD_PACKAGE, editor)) return null
        val tags = values.elements().map { it.tagName }
        if (tags.distinct().size != tags.size || values.elements().any { it.elements().isNotEmpty() }) return null
        if (values.typed(OLD_BLOCK, "java.lang.String") != block.name ||
            values.typed(TaskerFields.VERSION, "java.lang.Integer")?.trim() != TaskerFields.FORMAT.toString() ||
            values.typed(SUB_BUNDLE, "java.lang.Boolean") != "true") return null
        if (values.child(NeslandTaskerProtocol.BLOCK_KEY) != null ||
            values.child(NeslandTaskerProtocol.MIGRATED_OUTPUT_KEY) != null) return null
        if (tags.filter { it.startsWith("ti_field_") || it.startsWith("ti_part_") }
                .filterNot { it.endsWith("-type") }.any { values.typed(it, "java.lang.String") == null }) return null
        if (type == TaskerXmlRecord.EVENT && values.child("ti_field_gesture") != null) return null
        return block.takeIf { values.supportedSemantics(it) }
    }

    private fun Element.supportedSemantics(block: TaskerBlock): Boolean {
        fun field(name: String) = typed("ti_field_$name", "java.lang.String").orEmpty().trim()
        fun commandSupported(value: String) = ConfigurationJson.isVariable(value) ||
            CardCommand.fromWire(value.lowercase()) != null
        return when (block) {
            TaskerBlock.IslandAction -> commandSupported(field(CardCommand.FIELD))
            TaskerBlock.IslandQuery -> field(IslandQueryType.FIELD).let { query ->
                ConfigurationJson.isVariable(query) || IslandQueryType.entries.any { it.name == query }
            }
            TaskerBlock.AnyEvent -> field(TaskerEventFilter.FIELD).let { gesture ->
                gesture.isEmpty() || ConfigurationJson.isVariable(gesture) || TaskerEventFilter.fromGesture(gesture) != null
            }
            TaskerBlock.Json -> field("json").let { json ->
                if (ConfigurationJson.isVariable(json)) true
                else runCatching { commandSupported(ConfigurationJson.parse(json).optString(CardCommand.FIELD)) }.getOrDefault(false)
            }
            else -> true
        }
    }

    private fun Element.scrubCompanionCredentials() {
        // Malformed legacy blocks (e.g. duplicate Vals) may not be migratable but still hold a key.
        val entries = getElementsByTagName("Vals")
        for (index in 0 until entries.length) {
            (entries.item(index) as Element).stripOldCredential()
        }
    }

    private fun Element.stripOldCredential() {
        removeTyped(TOKEN)
        removeTyped("ti_part_token")
        scrubStructuredCredential("json")
        scrubStructuredCredential("entries")
        // The companion excludes token from replacement keys; also repair malformed old exports.
        child(REPLACE_KEYS)?.let { keys ->
            val original = keys.textContent.split(Regex("\\s+")).filter(String::isNotBlank)
            val filtered = original.filter { it != TOKEN && it != "ti_part_token" && !it.startsWith("ti_part_token_") }
            if (filtered != original) keys.textContent = filtered.joinToString(" ")
        }
        elements().filter { it.tagName.startsWith("ti_part_token_") }.forEach { removeChild(it) }
    }

    private data class JsonLeaf(val part: String, val value: String)

    /**
     * JSON commands and batches may contain the legacy key as a manually entered field or as
     * an independently replaced dynamic part. Remove only credential fields in the recognized
     * Island configuration / entries schema. Recompute the sorted-key paths exactly as
     * TaskerFields.write does, so a deleted token cannot shift other variable substitutions.
     */
    private fun Element.scrubStructuredCredential(field: String) {
        val prefix = "ti_part_${field}_"
        val parts = elements().filter { it.tagName.startsWith(prefix) && !it.tagName.endsWith("-type") }
        val candidates = elements().filter { it.tagName == "ti_field_$field" }
        require(candidates.size <= 1)
        val raw = candidates.singleOrNull()
        val content = raw?.textContent.orEmpty().trim().removePrefix("json:").trim()
        if (content.isEmpty() || ConfigurationJson.isVariable(content)) {
            require(parts.isEmpty())
            return
        }
        checkNotNull(raw)
        // Never export a malformed literal JSON that might conceal a credential.
        val root = if (field == "json") ConfigurationJson.parse(content) else ConfigurationJson.array(content)
        val before = jsonLeaves(root, "ti_part_$field")
        val byPart = before.entries.associate { it.value.part to it.key }
        for (part in parts) {
            val oldName = part.tagName
            val logicalPath = byPart[oldName] ?: error("Unknown Tasker JSON replacement path")
            require(typed(oldName, "java.lang.String") == before.getValue(logicalPath).value)
        }
        if (!removeJsonCredentials(root)) return
        val after = jsonLeaves(root, "ti_part_$field")
        raw.textContent = root.toString()
        val mapped = parts.associate { part -> part.tagName to after[byPart.getValue(part.tagName)]?.part }
        // Remove all original split fields before writing new indexes that may overlap them.
        parts.forEach { removeTyped(it.tagName) }
        for ((oldName, newName) in mapped) {
            if (newName == null) continue
            val logicalPath = byPart.getValue(oldName)
            putTyped(newName, after.getValue(logicalPath).value, "java.lang.String")
        }
        child(REPLACE_KEYS)?.let { keys ->
            val original = keys.textContent.split(Regex("\\s+")).filter(String::isNotBlank)
            keys.textContent = original.mapNotNull { if (it in mapped) mapped[it] else it }.joinToString(" ")
        }
    }

    private fun removeJsonCredentials(root: Any): Boolean = when (root) {
        is org.json.JSONObject -> {
            var changed = root.has("token")
            root.remove("token")
            val entries = root.opt("entries")
            when {
                entries is org.json.JSONArray -> changed = removeJsonCredentials(entries) || changed
                entries is String && entries.trimStart().startsWith("[") -> {
                    val array = ConfigurationJson.array(entries)
                    if (removeJsonCredentials(array)) {
                        root.put("entries", array.toString())
                        changed = true
                    }
                }
            }
            changed
        }
        is org.json.JSONArray -> (0 until root.length()).fold(false) { changed, index ->
            removeJsonCredentials(root.get(index)) || changed
        }
        else -> false
    }

    /** Semantic paths avoid collisions when keys are removed and their numeric indexes shift. */
    private fun jsonLeaves(root: Any, prefix: String): Map<List<String>, JsonLeaf> = buildMap {
        fun visit(node: Any, part: String, logical: List<String>, depth: Int) {
            require(depth <= 32)
            when (node) {
                is org.json.JSONObject -> node.keys().asSequence().toList().sorted().forEachIndexed { index, key ->
                    visit(node.get(key), "${part}_$index", logical + "key:$key", depth + 1)
                }
                is org.json.JSONArray -> (0 until node.length()).forEach { index ->
                    visit(node.get(index), "${part}_$index", logical + "index:$index", depth + 1)
                }
                is String -> put(logical, JsonLeaf(part, node))
            }
        }
        visit(root, prefix, emptyList(), 0)
    }

    private fun Element.renameEventFilter() {
        val old = "ti_field_${TaskerEventFilter.FIELD}"
        val value = typed(old, "java.lang.String") ?: return
        removeTyped(old)
        putTyped("ti_field_gesture", value, "java.lang.String")
        child(REPLACE_KEYS)?.let { keys ->
            val original = keys.textContent.split(Regex("\\s+")).filter(String::isNotBlank)
            if (old in original) keys.textContent = original.joinToString(" ") { if (it == old) "ti_field_gesture" else it }
        }
    }

    private fun Element.argument(tag: String, sr: String): Element? =
        elements().singleOrNull { it.tagName == tag && it.getAttribute("sr") == sr }

    private fun Element.typed(name: String, type: String): String? =
        child(name)?.textContent?.takeIf { child("$name-type")?.textContent == type }

    private fun Element.child(name: String): Element? = elements().singleOrNull { it.tagName == name }

    private fun Element.elements(): List<Element> = (0 until childNodes.length)
        .mapNotNull { childNodes.item(it) as? Element }

    private fun Element.removeTyped(name: String) {
        elements().filter { it.tagName == name || it.tagName == "$name-type" }.forEach { removeChild(it) }
    }

    private fun Element.putTyped(name: String, value: String, type: String) {
        removeTyped(name)
        appendChild(ownerDocument.createElement(name).also { it.textContent = value })
        appendChild(ownerDocument.createElement("$name-type").also { it.textContent = type })
    }
}
