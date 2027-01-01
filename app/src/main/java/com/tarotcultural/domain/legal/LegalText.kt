package com.tarotcultural.domain.legal

/** Los documentos que acompañan a la app. Viajan en el APK: se leen sin conexión. */
enum class LegalDoc(val id: String, val asset: String, val label: String) {
    PRIVACY("privacidad", "legal/privacidad.md", "Política de privacidad"),
    TERMS("condiciones", "legal/condiciones.md", "Condiciones del servicio"),
    CREDITS("creditos", "legal/creditos.md", "Créditos");

    companion object {
        fun byId(id: String?): LegalDoc? = entries.firstOrNull { it.id == id }
    }
}

data class LegalSpan(val text: String, val bold: Boolean = false, val code: Boolean = false, val link: String? = null)

sealed interface LegalBlock {
    data class Title(val text: String) : LegalBlock
    data class Heading(val text: String) : LegalBlock
    data class Paragraph(val spans: List<LegalSpan>) : LegalBlock
    data class Bullet(val spans: List<LegalSpan>) : LegalBlock
}

/**
 * Lee el Markdown sencillo de assets/legal: títulos, párrafos, viñetas, negrita,
 * código, enlaces https y correos. Es a propósito mínimo; si un documento usa otra
 * cosa, la prueba lo detecta antes de que un usuario vea asteriscos sueltos.
 */
object LegalText {
    private val INLINE = Regex(
        """\*\*(.+?)\*\*|`([^`]+)`|\[([^\]]+)]\((https://[^)\s]+)\)|([\w.]+@[\w.]+\.\w+)"""
    )

    fun parse(markdown: String): List<LegalBlock> =
        markdown.replace("\r\n", "\n").trim().split(Regex("\n\\s*\n")).flatMap { raw ->
            val block = raw.trim()
            when {
                block.startsWith("# ") -> listOf(LegalBlock.Title(block.drop(2).trim()))
                block.startsWith("## ") -> listOf(LegalBlock.Heading(block.drop(3).trim()))
                block.startsWith("- ") -> block.lines().map { LegalBlock.Bullet(spans(it.removePrefix("- "))) }
                else -> listOf(LegalBlock.Paragraph(spans(block)))
            }
        }

    fun spans(text: String): List<LegalSpan> = buildList {
        var from = 0
        for (m in INLINE.findAll(text)) {
            if (m.range.first > from) add(LegalSpan(text.substring(from, m.range.first)))
            val (bold, code, label, url, mail) = m.destructured
            add(
                when {
                    bold.isNotEmpty() -> LegalSpan(bold, bold = true)
                    code.isNotEmpty() -> LegalSpan(code, code = true)
                    url.isNotEmpty() -> LegalSpan(label, link = url)
                    else -> LegalSpan(mail, link = "mailto:$mail")
                }
            )
            from = m.range.last + 1
        }
        if (from < text.length) add(LegalSpan(text.substring(from)))
    }
}
