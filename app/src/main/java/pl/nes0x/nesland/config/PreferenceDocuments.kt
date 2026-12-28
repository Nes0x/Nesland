package pl.nes0x.nesland.config

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.ByteArrayOutputStream
import java.io.InputStream
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson

/** Names used by existing full, selective and feature backups. */
internal enum class PreferenceType(val wire: String) {
    BOOLEAN("Boolean"), INT("Int"), LONG("Long"), FLOAT("Float"), STRING("String"), STRING_SET("StringSet");

    fun decode(value: JsonElement): Any? {
        val scalar = value.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
        val number = scalar?.takeIf { it.isNumber }
        return when (this) {
            BOOLEAN -> scalar?.takeIf { it.isBoolean }?.asBoolean
            INT -> number?.asBigDecimal?.intValueExact()
            LONG -> number?.asBigDecimal?.longValueExact()
            FLOAT -> number?.asFloat?.takeIf(Float::isFinite)
            STRING -> scalar?.takeIf { it.isString }?.asString
            STRING_SET -> if (!value.isJsonArray) null else value.asJsonArray.mapTo(linkedSetOf()) {
                if (!it.isJsonPrimitive || !it.asJsonPrimitive.isString) return null
                it.asString
            }
        }
    }

    companion object {
        private val byName = entries.associateBy { it.wire }
        fun fromWire(name: String): PreferenceType? = byName[name]
        fun of(value: Any?): PreferenceType? = when (value) {
            is Boolean -> BOOLEAN
            is Int -> INT
            is Long -> LONG
            is Float -> FLOAT
            is String -> STRING
            is Set<*> -> STRING_SET.takeIf { value.all { it is String } }
            else -> null
        }
    }
}

internal fun typeName(value: Any): String? = PreferenceType.of(value)?.wire

internal object PreferenceDocuments {
    private const val MAX_DEPTH = 64

    fun read(stream: InputStream, limit: Int): String? = stream.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0 || count > limit - out.size()) return null
            out.write(buffer, 0, count)
        }
        out.toByteArray().decodeToString(throwOnInvalidSequence = true)
    }

    /** The caller checks the format-specific byte budget before constructing a tree. */
    fun parse(text: String): JsonObject? = runCatching {
        ConfigurationJson.checkDocument(text, MAX_DEPTH)
        JsonParser.parseString(text) as? JsonObject
    }.getOrNull()
}
