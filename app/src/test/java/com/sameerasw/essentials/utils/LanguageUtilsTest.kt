package com.sameerasw.essentials.utils

import org.junit.Assert.*
import org.junit.Test

class LanguageUtilsTest {
    @Test
    fun `picker exposes all upstream languages without duplicate aliases`() {
        val tags = LanguageUtils.languages.map { it.code }
        assertEquals(41, tags.size)
        assertEquals(tags.size, tags.toSet().size)
        assertEquals(setOf("en", "pl"), LanguageUtils.languages.filterNot { it.isCommunityTranslation }.map { it.code }.toSet())
        assertTrue(LanguageUtils.languages.all { it.nativeName.isNotBlank() })
    }

    @Test
    fun `every selected language remains selectable after restart`() {
        for (language in LanguageUtils.languages) {
            assertEquals(language.code, LanguageUtils.resolveSupportedLanguageTag(language.code))
            assertEquals(language, LanguageUtils.getLanguage(language.code))
        }
    }

    @Test
    fun `system tags and legacy aliases resolve to canonical language`() {
        val cases = mapOf(
            "en-US" to "en", "PL_pl" to "pl", "de-DE" to "de",
            "es-MX" to "es", "ar-SA" to "ar", "si-LK" to "si",
            "he-IL" to "he", "iw-IL" to "he", "in-ID" to "id", "id-ID" to "id",
            "bn" to "bn-BD", "fil" to "fil-PH", "tl-PH" to "fil-PH",
            "hi" to "hi-IN", "sk" to "sk-SK", "nb-NO" to "no", "kk-KZ" to "kk",
            "pt" to "pt-BR", "pt-BR" to "pt-BR", "pt-PT" to "pt-PT",
            "zh" to "zh-CN", "zh-Hans" to "zh-CN", "zh-Hant" to "zh-TW",
            "zh-HK" to "zh-TW", "zh-Hant-HK" to "zh-TW",
            "zh-CN" to "zh-CN", "zh-TW" to "zh-TW",
            "fr-CA" to "fr",
        )
        cases.forEach { (input, expected) ->
            assertEquals(input, expected, LanguageUtils.resolveSupportedLanguageTag(input))
        }
    }

    @Test
    fun `unsupported or missing tags fall back to English`() {
        listOf(null, "", "   ", "is-IS", "zz-ZZ", "???").forEach {
            assertEquals("en", LanguageUtils.resolveSupportedLanguageTag(it))
        }
        assertEquals("English", LanguageUtils.getLanguage("zz-ZZ").nativeName)
        assertEquals("Polski", LanguageUtils.getLanguage("pl-PL").nativeName)
    }

    @Test
    fun `regional variants have distinct flags and multilingual languages stay neutral`() {
        val brazil = LanguageUtils.getLanguage("pt-BR")
        val portugal = LanguageUtils.getLanguage("pt-PT")
        assertEquals("BR", brazil.flagCountryCode)
        assertEquals("PT", portugal.flagCountryCode)
        assertNotEquals(brazil.flagEmoji, portugal.flagEmoji)
        assertEquals(2, brazil.flagEmoji!!.codePointCount(0, brazil.flagEmoji!!.length))
        assertEquals("CN", LanguageUtils.getLanguage("zh-CN").flagCountryCode)
        assertEquals("TW", LanguageUtils.getLanguage("zh-TW").flagCountryCode)
        assertEquals("PL", LanguageUtils.getLanguage("pl").flagCountryCode)
        for (code in listOf("en", "ar", "es", "ca", "ach")) {
            assertNull(code, LanguageUtils.getLanguage(code).flagEmoji)
        }
    }

    @Test
    fun `language search includes native current language English and canonical code`() {
        val german = LanguageUtils.getLanguage("de")
        val search = german.searchKeywords(java.util.Locale.forLanguageTag("pl"))
        assertTrue(search.contains("Deutsch", ignoreCase = true))
        assertTrue(search.contains("niemiecki", ignoreCase = true))
        assertTrue(search.contains("German", ignoreCase = true))
        assertTrue(search.contains("de"))
        val portuguese = LanguageUtils.getLanguage("pt-PT")
        assertTrue(portuguese.searchKeywords(java.util.Locale.ENGLISH).contains("Portugal"))
        assertTrue(portuguese.searchKeywords(java.util.Locale.ENGLISH).contains("pt-PT"))
        assertNotEquals(
            LanguageUtils.getLanguage("zh-CN").localizedName(java.util.Locale.ENGLISH),
            LanguageUtils.getLanguage("zh-TW").localizedName(java.util.Locale.ENGLISH),
        )
    }
}
