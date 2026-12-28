package com.sameerasw.essentials

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class BilingualResourcesTest {
    private val format = Regex("""%(?:\d+\$)(?:\.\d+)?[dfs]|%[dfs]\b""")

    private fun read(directory: String): Map<String, List<String>> {
        val folder = File("src/main/res/$directory").takeIf { it.isDirectory }
            ?: File("app/src/main/res/$directory")
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val entries = mutableMapOf<String, List<String>>()
        for (file in folder.listFiles().orEmpty().filter { it.extension == "xml" }) {
            val resources = parser.parse(file).documentElement.childNodes
            for (index in 0 until resources.length) {
                val node = resources.item(index) as? Element ?: continue
                if (node.tagName !in setOf("string", "string-array", "plurals")) continue
                val key = node.tagName + "/" + node.getAttribute("name")
                if (node.getAttribute("translatable") == "false") {
                    assertEquals("Non-localizable resource $key belongs only in defaults", "values", directory)
                    continue
                }
                fun arguments(text: String) = format.findAll(text.replace("%%", "")).map { it.value }.sorted().toList()
                val tokens = if (node.tagName == "plurals") {
                    val items = node.getElementsByTagName("item")
                    val forms = (0 until items.length).associate {
                        val item = items.item(it) as Element
                        item.getAttribute("quantity") to arguments(item.textContent)
                    }
                    val required = if (directory == "values-pl") setOf("one", "few", "many", "other") else setOf("one", "other")
                    assertTrue(key, forms.keys.containsAll(required))
                    assertEquals(key, 1, forms.values.distinct().size)
                    forms.getValue("other")
                } else arguments(node.textContent)
                assertTrue("Duplicate $key", entries.put(key, tokens) == null)
            }
        }
        assertTrue(entries.isNotEmpty())
        return entries
    }

    @Test fun allTextFilesUseMatchingArgumentsAndPluralForms() {
        val english = read("values")
        val polish = read("values-pl")
        assertEquals(english.keys, polish.keys)
        english.forEach { (name, args) -> assertEquals(name, args, polish.getValue(name)) }
    }
}
