package com.tarotcultural.domain.legal

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegalTextTest {
    private fun read(doc: LegalDoc) = File("src/main/assets/${doc.asset}").readText()

    private fun plain(block: LegalBlock): String = when (block) {
        is LegalBlock.Title -> block.text
        is LegalBlock.Heading -> block.text
        is LegalBlock.Paragraph -> block.spans.joinToString("") { it.text }
        is LegalBlock.Bullet -> block.spans.joinToString("") { it.text }
    }

    @Test
    fun `los documentos reales se leen completos y sin marcas sueltas`() {
        for (doc in LegalDoc.entries) {
            val blocks = LegalText.parse(read(doc))
            assertTrue(doc.id, blocks.first() is LegalBlock.Title)
            val minimum = if (doc == LegalDoc.CREDITS) 4 else 10
            assertTrue(doc.id, blocks.count { it is LegalBlock.Heading } >= minimum)
            blocks.map(::plain).forEach { text ->
                assertTrue(doc.id, text.isNotBlank())
                listOf("**", "`", "](", "\n- ", "\n#", "|--").forEach { assertFalse("${doc.id}: $text", it in text) }
                assertFalse("${doc.id}: campo sin llenar en $text", Regex("""\[[^\]]+]""").containsMatchIn(text))
            }
        }
    }

    @Test
    fun `reconoce negrita, codigo, enlaces y correos`() {
        assertEquals(
            listOf(
                LegalSpan("Vea", bold = true), LegalSpan(" "), LegalSpan("esto", link = "https://a.co/b"),
                LegalSpan(" o "), LegalSpan("app.x", code = true), LegalSpan(": "),
                LegalSpan("yo@a.co", link = "mailto:yo@a.co"), LegalSpan(".")
            ),
            LegalText.spans("**Vea** [esto](https://a.co/b) o `app.x`: yo@a.co.")
        )
    }

    @Test
    fun `los saltos de linea de Windows dan el mismo resultado`() {
        val unix = "# T\n\nUno\ndos\n\n- a\n- b"
        assertEquals(LegalText.parse(unix), LegalText.parse(unix.replace("\n", "\r\n")))
        assertEquals(4, LegalText.parse(unix).size)
    }

    @Test
    fun `cada documento se busca por su id`() {
        LegalDoc.entries.forEach { assertEquals(it, LegalDoc.byId(it.id)) }
        assertNull(LegalDoc.byId("otro"))
    }
}
