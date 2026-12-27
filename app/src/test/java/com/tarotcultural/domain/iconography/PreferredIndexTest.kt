package com.tarotcultural.domain.iconography

import org.junit.Assert.assertEquals
import org.junit.Test

class PreferredIndexTest {

    private fun deck(id: String, year: Int) = DeckInfo(id, id, "$year", year, "", "", "", "", "")
    private fun entry(id: String, image: Boolean) =
        IconographyEntry(id, if (image) "img/$id/x.webp" else null, null, "Public domain", null)
    private fun item(id: String, year: Int, image: Boolean = true) = deck(id, year) to entry(id, image)

    @Test
    fun `abre con el Marsella preferido aunque haya mazos mas antiguos`() {
        val t = listOf(item("visconti-sforza", 1460), item("vieville", 1650), item("marseille", 1890))
        assertEquals(2, Iconography.preferredIndex(t))
    }

    @Test
    fun `salta un preferido sin imagen`() {
        val t = listOf(item("dodal", 1701, image = false), item("etteilla", 1885), item("marseille", 1890))
        assertEquals(2, Iconography.preferredIndex(t))
    }

    @Test
    fun `sin preferidos usa la primera con imagen`() {
        val t = listOf(item("rider-waite", 1909, image = false), item("sola-busca", 1491))
        assertEquals(1, Iconography.preferredIndex(t))
    }

    @Test
    fun `sin imagenes usa la primera y vacia da menos uno`() {
        assertEquals(0, Iconography.preferredIndex(listOf(item("rider-waite", 1909, image = false))))
        assertEquals(-1, Iconography.preferredIndex(emptyList()))
    }
}
