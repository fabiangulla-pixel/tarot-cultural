package com.tarotcultural.domain.iconography

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseTest {

    private fun deck(id: String, year: Int) = DeckInfo(id, id, "$year", year, "", "", "", "", "")
    private fun entry(deck: String, image: Boolean = true) =
        IconographyEntry(deck, if (image) "img/$deck/x.webp" else null, null, "Public domain", null)

    private val icon = Iconography(
        decks = mapOf("dodal" to deck("dodal", 1701), "visconti" to deck("visconti", 1460)),
        cards = mapOf(
            "the_fool" to listOf(entry("dodal"), entry("visconti")),
            "the_magician" to listOf(entry("dodal")),
            "the_moon" to listOf(entry("visconti", image = false))
        )
    )

    @Test
    fun `los mazos se ordenan por fecha`() {
        assertEquals(listOf("visconti", "dodal"), icon.decksByDate.map { it.id })
    }

    @Test
    fun `las cartas de un mazo siguen el orden dado`() {
        val order = listOf("the_moon", "the_magician", "the_fool")
        assertEquals(listOf("the_magician", "the_fool"), icon.deckCards("dodal", order).map { it.first })
        assertEquals(listOf("the_moon", "the_fool"), icon.deckCards("visconti", order).map { it.first })
    }

    @Test
    fun `la estampa del dia es estable en el dia, cambia al siguiente y siempre tiene imagen`() {
        val hoy = icon.dailyPrint(20_000)
        assertNotNull(hoy)
        assertEquals(hoy, icon.dailyPrint(20_000))
        // Tres estampas con imagen: en tres días seguidos salen las tres.
        val tres = (20_000L until 20_003L).map { icon.dailyPrint(it)!! }
        assertEquals(3, tres.toSet().size)
        assertNotEquals(tres[0], tres[1])
        assertTrue(tres.all { it.entry.image != null })
        // Días negativos o muy lejanos no rompen.
        assertNotNull(icon.dailyPrint(-5))
        assertNull(Iconography.EMPTY.dailyPrint(1))
    }
}
