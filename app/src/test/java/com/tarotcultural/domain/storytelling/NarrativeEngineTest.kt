package com.tarotcultural.domain.storytelling

import com.tarotcultural.domain.model.MajorArcanaKnowledge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests 4 y 5 del spec: detección de temas comunes entre cartas y
 * generación narrativa con 2-3 cartas.
 */
class NarrativeEngineTest {

    private val engine = RuleBasedNarrativeEngine()

    private fun ficha(
        cardId: String,
        name: String,
        keywords: List<String>,
        hooks: List<String>
    ) = MajorArcanaKnowledge(
        cardId = cardId,
        canonicalName = name,
        symbolicKeywords = keywords,
        narrativeHooks = hooks
    )

    private val fool = ficha(
        "the_fool", "El Loco",
        listOf("umbral", "camino", "margen"),
        listOf("El que camina sin número abre el camino de lo incierto")
    )
    private val tower = ficha(
        "the_tower", "La Torre",
        listOf("caida", "fractura", "ruina"),
        listOf("El rayo no pregunta cuánto costó la torre")
    )
    private val star = ficha(
        "the_star", "La Estrella",
        listOf("esperanza", "renovacion", "promesa"),
        listOf("Después de la caída, alguien vuelve a verter agua")
    )
    private val emperor = ficha(
        "the_emperor", "El Emperador",
        listOf("orden", "ley", "trono"),
        listOf("Todo orden se sienta en un trono que alguien construyó")
    )

    @Test
    fun `detecta temas comunes entre dos cartas`() {
        val themesByCard = mapOf(
            "the_tower" to engine.themesFor(tower),
            "the_star" to engine.themesFor(star)
        )
        val shared = engine.sharedThemes(themesByCard)
        // Ambas fichas hablan de caída (la Estrella en su hook) → convergencia real.
        assertTrue(shared.isNotEmpty())
    }

    @Test
    fun `detecta contrastes por oposiciones del lexico`() {
        val themesByCard = mapOf(
            "the_emperor" to engine.themesFor(emperor),
            "the_tower" to engine.themesFor(tower)
        )
        val contrasts = engine.contrastingThemes(themesByCard)
        assertTrue(
            contrasts.any {
                it == ("orden" to "caida") || it == ("caida" to "orden")
            }
        )
    }

    @Test
    fun `genera narrativa con 3 cartas ordenada por numero de arcano`() {
        val narrative = engine.buildNarrative(listOf(star, fool, tower))

        assertTrue(narrative.title.isNotBlank())
        assertTrue(narrative.summary.isNotBlank())
        assertTrue(narrative.connectiveThemes.isNotEmpty())
        // Orden narrativo: Loco (0) antes que Torre (16) antes que Estrella (17).
        val text = narrative.fullNarrative
        assertTrue(text.indexOf("El Loco") < text.indexOf("La Torre"))
        assertTrue(text.indexOf("La Torre") < text.indexOf("La Estrella"))
        // 1 a 3 párrafos.
        val paragraphs = text.split("\n\n")
        assertTrue(paragraphs.size in 1..3)
    }

    @Test
    fun `la narrativa queda anclada en los hooks de la base, no inventa`() {
        val narrative = engine.buildNarrative(listOf(fool, tower))
        assertTrue(narrative.fullNarrative.contains("camino de lo incierto"))
        assertTrue(narrative.fullNarrative.contains("cuánto costó la torre"))
    }

    @Test
    fun `genera narrativa con solo 2 cartas`() {
        val narrative = engine.buildNarrative(listOf(emperor, tower))
        assertFalse(narrative.fullNarrative.isBlank())
        assertTrue(narrative.connectiveThemes.isNotEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rechaza menos de 2 cartas`() {
        engine.buildNarrative(listOf(fool))
    }

    @Test
    fun `los temas conectivos son legibles, no ids internos`() {
        val narrative = engine.buildNarrative(listOf(tower, star))
        narrative.connectiveThemes.forEach { theme ->
            assertFalse(theme.contains("_"))
        }
    }

    @Test
    fun `themesFor combina catalogo y ficha`() {
        val themes = engine.themesFor(fool)
        assertTrue("umbral" in themes)     // en el catálogo y en "camino" del hook
        assertTrue("transito" in themes)   // del catálogo canónico del Loco
    }

    @Test
    fun `los menores reciben articulo y los nombres se enumeran con y`() {
        val queen = ficha("queen_of_cups", "Reina de Copas", listOf("copa"), emptyList())
        val ace = ficha("ace_of_swords", "As de Espadas", listOf("espada"), emptyList())
        assertEquals("La Reina de Copas", engine.withArticle("Reina de Copas"))
        assertEquals("El As de Espadas", engine.withArticle("As de Espadas"))
        assertEquals("La Torre", engine.withArticle("La Torre"))
        assertEquals("La Torre y la Reina de Copas", engine.joinNames(listOf(tower, queen)))
        assertEquals(
            "El Loco, la Torre y el As de Espadas",
            engine.joinNames(listOf(fool, tower, ace))
        )
        assertEquals(
            "El Loco, la Torre, la Reina de Copas y otra carta",
            engine.joinNames(listOf(fool, tower, queen, ace), limit = 3)
        )
    }

    @Test
    fun `la narrativa con un menor no deja nombres pegados por coma`() {
        val queen = ficha(
            "queen_of_cups", "Reina de Copas", listOf("vision", "misterio"),
            listOf("La copa cerrada guarda su misterio")
        )
        val reading = engine.buildNarrative(listOf(tower, queen))
        assertTrue(reading.title.startsWith("La Torre y la Reina de Copas"))
        assertFalse(reading.fullNarrative.contains("Torre, Reina"))
        assertTrue(reading.fullNarrative.contains("La Reina de Copas responde"))
    }
}
