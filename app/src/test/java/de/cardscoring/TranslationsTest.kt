package de.cardscoring

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.w3c.dom.Element

class TranslationsTest {
    @Test
    fun englishResourcesCoverGermanStringsAndFormatArguments() {
        val german = readResources(File("src/main/res/values"))
        val english = readResources(File("src/main/res/values-en"))
        assertFalse("No German strings found", german.isEmpty())
        assertEquals("Translated resource keys", german.keys, english.keys)

        val formatArgument = Regex("%(?:\\d+\\$)?[a-zA-Z]")
        german.forEach { (key, text) ->
            val expected = formatArgument.findAll(text).map { it.value }.toSet()
            val actual = formatArgument.findAll(english.getValue(key)).map { it.value }.toSet()
            assertEquals("Format arguments for $key", expected, actual)
        }
    }

    private fun readResources(directory: File): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val files = requireNotNull(directory.listFiles()) { "Resource directory not found: $directory" }
        for (file in files.filter { it.extension == "xml" }) {
            val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
            for (index in 0 until root.childNodes.length) {
                val element = root.childNodes.item(index) as? Element ?: continue
                if (element.getAttribute("translatable") == "false") continue
                val name = element.getAttribute("name")
                when (element.tagName) {
                    "string" -> check(result.put("string:$name", element.textContent) == null)
                    "plurals" -> for (itemIndex in 0 until element.childNodes.length) {
                        val item = element.childNodes.item(itemIndex) as? Element ?: continue
                        val key = "plurals:$name:${item.getAttribute("quantity")}"
                        check(result.put(key, item.textContent) == null)
                    }
                }
            }
        }
        return result
    }
}
