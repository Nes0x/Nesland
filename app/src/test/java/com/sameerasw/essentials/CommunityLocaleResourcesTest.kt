package com.sameerasw.essentials

import com.sameerasw.essentials.utils.LanguageUtils
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class CommunityLocaleResourcesTest {
    private val res = File("src/main/res").takeIf { it.isDirectory }
        ?: File("app/src/main/res")
    private val builder = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
    }.newDocumentBuilder()
    private val formatter = Regex("""%(?:%|(?:[1-9][0-9]*\$)?[-#+ 0,(]*[0-9]*(?:\.[0-9]+)?[bBhHsScCdoxXeEfgGaA])""")
    private fun entries(file: File): List<Element> = builder.parse(file).documentElement.childNodes.let { nodes ->
        (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    }
    private fun key(resource: Element) = resource.tagName + ":" + resource.getAttribute("name")

    @Test
    fun `declared locales exactly match selectable languages and each has resources`() {
        val kit = System.getenv("ISLAND_KIT_DIR")?.let(::File) ?: File(res, "../../../../../nesland-island-kit")
        val configured = entries(File(kit, "island-cards-core/src/main/res/xml/island_kit_locales_config.xml")).map {
            it.getAttributeNS("http://schemas.android.com/apk/res/android", "name")
        }
        assertEquals(LanguageUtils.languages.map { it.code }, configured)
        for (language in LanguageUtils.languages.filter { it.isCommunityTranslation }) {
            val folder = File(res, "values-" + language.code.replace("-", "-r"))
            assertTrue(language.code, File(folder, "upstream_compatible_strings.xml").isFile)
        }
    }

    @Test
    fun `setup and editor translations are listed for every community language`() {
        val expected = listOf("welcome_nesland_title", "tutorial_finish", "builder_step_content", "locale_update_body")
        val coverage = File(res.parentFile, "assets/translation_coverage.txt").readLines().toSet()
        for (language in LanguageUtils.languages.filter { it.isCommunityTranslation }) {
            for (name in expected) {
                val entry = "${language.code}|$name"
                assertTrue(entry, entry in coverage)
            }
        }
    }

    @Test
    fun `generated community imports retain existing keys and argument signatures`() {
        val base = File(res, "values").listFiles().orEmpty().filter { it.extension == "xml" }
            .flatMap(::entries).associateBy(::key)
        for (language in LanguageUtils.languages.filter { it.isCommunityTranslation }) {
            val folder = File(res, "values-" + language.code.replace("-", "-r"))
            val generated = entries(File(folder, "upstream_compatible_strings.xml"))
            assertTrue(language.code, generated.isNotEmpty())
            assertEquals(generated.size, generated.map(::key).toSet().size)
            val manualKeys = folder.listFiles().orEmpty().filter {
                it.extension == "xml" && it.name != "upstream_compatible_strings.xml"
            }.flatMap(::entries).map(::key).toSet()
            for (translated in generated) {
                val name = key(translated)
                val original = base[name]
                assertNotNull(name, original)
                original!!
                assertEquals("string", translated.tagName)
                assertFalse(name, manualKeys.contains(name))
                assertFalse(name, original.textContent.trim() == translated.textContent.trim())
                assertEquals(name, original.getAttribute("formatted"), translated.getAttribute("formatted"))
                assertEquals(name, formatter.findAll(original.textContent).map { it.value }.toList(),
                    formatter.findAll(translated.textContent).map { it.value }.toList())
                assertFalse(name, Regex("essentials|sameerasw|sameera\\.sw|https?://", RegexOption.IGNORE_CASE)
                    .containsMatchIn(translated.textContent))
            }
        }
    }
}
