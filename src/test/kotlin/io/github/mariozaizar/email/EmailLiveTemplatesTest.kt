package io.github.mariozaizar.email

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

class EmailLiveTemplatesTest {
    @Test
    fun `matches supported email file names case-insensitively`() {
        for (name in listOf("sample.eml", "SAMPLE.EML", "archive.mbox", "mail.mbx", "bulk.mboxz", "note.msg")) {
            assertTrue("Expected $name to be recognized as an email file", EmailConstants.isEmailFileName(name))
        }
        for (name in listOf("notes.txt", "index.html", "README", "trailingdot.", ".")) {
            assertFalse("Expected $name not to be recognized as an email file", EmailConstants.isEmailFileName(name))
        }
    }

    @Test
    fun `bundles valid Email Live Templates XML with EMAIL context`() {
        val stream = javaClass.classLoader.getResourceAsStream("liveTemplates/Email.xml")
        assertNotNull("Expected liveTemplates/Email.xml resource on classpath", stream)

        val doc = stream!!.use {
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it)
        }
        val root = doc.documentElement
        assertEquals("templateSet", root.tagName)
        assertEquals("Email", root.getAttribute("group"))

        val templateNodes = root.getElementsByTagName("template")
        val templates = mutableMapOf<String, String>()
        for (i in 0 until templateNodes.length) {
            val template = templateNodes.item(i) as Element
            val name = template.getAttribute("name")
            val description = template.getAttribute("description")
            templates[name] = description
            assertTrue("Template $name should have a non-empty value", template.getAttribute("value").isNotBlank())
            assertTrue("Template $name should have a description", description.isNotBlank())

            val options = template.getElementsByTagName("option")
            var hasEmailContext = false
            for (j in 0 until options.length) {
                val opt = options.item(j) as Element
                if (opt.getAttribute("name") == "EMAIL" && opt.getAttribute("value") == "true") {
                    hasEmailContext = true
                }
            }
            assertTrue("Template $name must enable the EMAIL context", hasEmailContext)
        }

        assertEquals(
            mapOf(
                "eml-plain" to "Email: Insert Plain-Text Email",
                "eml-html" to "Email: Insert HTML Email",
                "eml-multipart" to "Email: Insert Multipart Email",
            ),
            templates,
        )
    }
}
