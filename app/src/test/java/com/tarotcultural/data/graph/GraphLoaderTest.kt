package com.tarotcultural.data.graph

import com.tarotcultural.domain.graph.Connections
import com.tarotcultural.domain.graph.GraphFilter
import com.tarotcultural.domain.graph.NodeType
import com.tarotcultural.domain.graph.Traditions
import com.tarotcultural.domain.model.TarotCatalog
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** El asset real (`graph_seed.json`) más la semilla del catálogo. */
class GraphLoaderTest {
    private val assetText = File("src/main/assets/${GraphLoader.ASSET}").readText()
    private val graph = GraphLoader.build(assetText)

    @Test
    fun ningunaAfirmacionDelAssetSePierdeAlCargar() {
        val raw = Json.parseToJsonElement(assetText) as JsonObject
        val inFile = raw["assertions"]!!.jsonArray.size
        assertEquals(inFile, graph.assertions.count { !it.id.startsWith("seed:") })
    }

    @Test
    fun cargarDosVecesDaElMismoGrafo() {
        val again = GraphLoader.build(assetText)
        assertEquals(graph.assertions, again.assertions)
        assertEquals(graph.nodes, again.nodes)
    }

    @Test
    fun las78CartasSonNodosYTodasTienenRelacionDocumentada() {
        for (card in TarotCatalog.cards) {
            val id = "card:${card.cardId}"
            assertEquals(NodeType.CARD, graph.node(id)?.type)
            assertTrue("${card.cardId} sin relación con fuente", graph.degree(id) > 0)
        }
    }

    @Test
    fun esquemaDesconocidoSeDescartaYQuedaLaSemilla() {
        val warnings = mutableListOf<String>()
        val g = GraphLoader.build(assetText.replaceFirst("\"schemaVersion\": 1", "\"schemaVersion\": 99")) {
            warnings += it
        }
        assertTrue(warnings.isNotEmpty())
        assertTrue(g.assertions.all { it.id.startsWith("seed:") })
        assertTrue(g.assertions.isNotEmpty())
    }

    @Test
    fun sinAssetFuncionaSoloConLaSemilla() {
        val g = GraphLoader.build(null)
        assertEquals(0, g.degree("card:the_tower"))
        assertTrue(g.degree("card:the_tower", GraphFilter.WITH_SEED) > 0)
    }

    @Test
    fun laSemillaNuncaPasaPorDocumentada() {
        assertTrue(graph.assertions.filter { it.id.startsWith("seed:") }.none { graph.isVerifiable(it) })
    }

    @Test
    fun ningunDatoDeDemostracionEnProduccion() {
        assertTrue(graph.nodes.keys.none { "demo" in it })
        assertTrue(graph.assertions.none { "demo" in it.id })
    }

    @Test
    fun elLocoConservaSusTresLetras() {
        val letters = graph.relationsOf("card:the_fool")
            .filter { it.type.id == "letra_hebrea" }
            .associate { it.tradition to graph.label(it.to) }
        assertEquals(mapOf(Traditions.GOLDEN_DAWN to "Álef", Traditions.LEVI to "Shin", "mellet" to "Tav"), letters)
    }

    @Test
    fun elLocoYElJuicioSoloSeUnenMezclandoTradicionesYAsiSeMarca() {
        // Lévi da Shin al Loco; la Golden Dawn, al Juicio. Ningún sistema solo los une por la letra.
        val pair = Connections.forReading(graph, listOf("the_fool", "judgement")).single()
        val viaShin = pair.paths.first { p -> p.intermediate == listOf("letter:shin") }
        assertTrue(viaShin.mixesTraditions)
    }

    @Test
    fun lasObrasNoSirvenDePuente() {
        val pair = Connections.forReading(graph, listOf("death", "the_star")).single()
        assertTrue(pair.paths.none { p -> p.intermediate.any { it.startsWith("work:") } })
    }

    @Test
    fun caminosDeUnaSolaTradicionVanPrimero() {
        val pair = Connections.forReading(graph, listOf("four_of_pentacles", "the_hierophant")).single()
        val firstMixed = pair.paths.indexOfFirst { it.mixesTraditions }
        val lastSingle = pair.paths.indexOfLast { !it.mixesTraditions }
        assertTrue(firstMixed == -1 || lastSingle < firstMixed)
    }

    @Test
    fun todaCartaTieneAfinesYNingunaEsEllaMisma() {
        for (card in TarotCatalog.cards) {
            val id = "card:${card.cardId}"
            val kindred = graph.kindred(id)
            assertTrue("${card.cardId} sin cartas afines", kindred.isNotEmpty())
            assertTrue(kindred.none { it.cardId == id })
            assertTrue(card.cardId, kindred.all { it.direct.isNotEmpty() || it.shared.isNotEmpty() })
        }
    }

    @Test
    fun elDecanatoAcercaUnMenorASusMayores() {
        // Cinco de Copas: Marte en Escorpio, la Torre y la Muerte en la Golden Dawn.
        val kindred = graph.kindred("card:five_of_cups", limit = 78).associate { it.cardId to it.shared }
        assertTrue("planet:marte" in kindred.getValue("card:the_tower"))
        assertTrue("sign:escorpio" in kindred.getValue("card:death"))
    }

    @Test
    fun elComparadorAgrupaAtribucionesYSeparaLasEscenas() {
        val pair = Connections.forReading(graph, listOf("the_fool", "wheel_of_fortune")).single()
        val routes = pair.routes.single { it.first().intermediate == listOf("deity:horus", "deity:set") }
        assertTrue(routes.any { it.mixesTraditions })
        assertTrue(routes.any { !it.mixesTraditions })
        assertTrue(pair.scenes.isNotEmpty())
        assertTrue(pair.scenes.all { it.size == 2 && it.all(graph::isVerifiable) })
        assertTrue(pair.paths.none { it.intermediate.any { id -> id.startsWith("work:") } })
    }

    @Test
    fun losParesSePuedenRecorrerSinDuplicarRelacionesDirectas() {
        val cards = listOf("strength", "justice", "the_fool", "the_star", "the_sun")
        val first = Connections.forReading(graph, cards)
        val next = Connections.forReading(graph, cards, offset = first.size)
        assertEquals(10, (first + next).map { it.a to it.b }.distinct().size)
        assertTrue(first.first().direct.isNotEmpty())
        assertTrue(first.first().paths.none { it.length == 1 })
    }

    @Test
    fun unaSemillaDañadaDejaElCatalogoDisponible() {
        val g = GraphLoader.build("{")
        assertTrue(g.degree("card:the_fool", GraphFilter.WITH_SEED) > 0)
    }

    @Test
    fun laAfinidadNoMezclaTradiciones() {
        // Shin es del Loco en Lévi y del Juicio en la Golden Dawn: no los emparienta.
        val judgement = graph.kindred("card:the_fool", limit = 78).firstOrNull { it.cardId == "card:judgement" }
        assertTrue(judgement == null || "letter:shin" !in judgement.shared)
    }
}
