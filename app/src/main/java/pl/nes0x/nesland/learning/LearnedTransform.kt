package pl.nes0x.nesland.learning

import com.google.re2j.Pattern

/** RE2's linear-time matching prevents user-authored regexes from blocking notification processing. */
internal data class LearnedTransform(val regex: String, val template: String = "{0}") {
    private val compiled by lazy {
        if (regex.isBlank() || regex.length > MAX_REGEX || regex.any(Char::isISOControl)) null
        else runCatching { Pattern.compile(regex) }.getOrNull()
    }

    fun valid(): Boolean {
        val pattern = compiled ?: return false
        if (template.isBlank() || template.length > MAX_TEMPLATE || template.any(Char::isISOControl)) return false
        val groups = pattern.matcher("").groupCount()
        return placeholder.findAll(template).all { it.groupValues[1].toIntOrNull()?.let { index -> index <= groups } == true }
    }

    fun render(input: String): String? {
        if (!valid()) return null
        val matcher = compiled?.matcher(input.take(1024)) ?: return null
        if (!matcher.find()) return null
        // Use literal replacement; extracted dollars or braces never become template syntax.
        return placeholder.replace(template) { token ->
            matcher.group(token.groupValues[1].toInt()).orEmpty()
        }.take(512).trim().takeIf(String::isNotBlank)
    }

    companion object {
        const val MAX_REGEX = 256
        const val MAX_TEMPLATE = 160
        private val placeholder = Regex("""\{(\d{1,3})\}""")
    }
}
