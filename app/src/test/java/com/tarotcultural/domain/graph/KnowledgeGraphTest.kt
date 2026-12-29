package com.tarotcultural.domain.graph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Consultas sobre un grafo de DEMOSTRACIÓN, ficticio y solo para pruebas
 * (prefijo `demo`): no describe ninguna tradición real y no se empaqueta.
 */
class KnowledgeGraphTest {

    private fun node(id: String, label: String = id.substringAfter(':'), rights: String? = null) =
        GraphNode(id, NodeType.ofNode(id)!!, label, rights = rights)

    private fun rel(
        id: String, from: String, to: String,
        type: RelationType = RelationType.HEBREW_LETTER,
        tradition: String? = "demo_a",
        evidence: List<Evidence> = listOf(Evidence("work:demo_libro", null)),
        status: Status = Status.REVIEWED,
        origin: Origin = Origin.SOURCE
    ) = Assertion(id, type, from, to, type != RelationType.OPPOSED, tradition, null, evidence, status, origin, 1)

    private val nodes = listOf(
        node("card:demo_a", "Carta A"), node("card:demo_b", "Carta B"), node("card:demo_c", "Carta C"),
        node("letter:demo_x", "X"), node("letter:demo_y", "Y"), node("sefira:demo_s", "S"),
        node("concept:demo_t", "Tema"), node("work:demo_libro", "Libro demo", rights = "dominio_publico"),
        node("fragment:demo_clase", "Clase demo", rights = "privado")
    )

    private val graph = KnowledgeGraph(
        nodes,
        listOf(
            // A y B comparten la letra X en la tradición demo_a
            rel("1", "card:demo_a", "letter:demo_x"),
            rel("2", "card:demo_b", "letter:demo_x"),
            // desacuerdo: en demo_b, A lleva Y
            rel("3", "card:demo_a", "letter:demo_y", tradition = "demo_b"),
            rel("4", "card:demo_c", "letter:demo_y", tradition = "demo_b"),
            // semilla sin cita
            rel("5", "card:demo_a", "concept:demo_t", RelationType.HAS_THEME, null, emptyList(), origin = Origin.CURATION),
            rel("6", "card:demo_c", "concept:demo_t", RelationType.HAS_THEME, null, emptyList(), origin = Origin.CURATION),
            // no publicables
            rel("7", "card:demo_b", "sefira:demo_s", status = Status.PROPOSED),
            rel("8", "card:demo_c", "sefira:demo_s", status = Status.REJECTED),
            rel("9", "card:demo_b", "letter:demo_y", evidence = listOf(Evidence("fragment:demo_clase", "1:00"))),
            // extremo inexistente y repetida
            rel("10", "card:demo_a", "letter:no_existe"),
            rel("1", "card:demo_a", "letter:demo_x")
        )
    )

    @Test
    fun soloSePublicaLoRevisadoConExtremosValidosYSinRepetir() {
        assertEquals(setOf("1", "2", "3", "4", "5", "6", "9"), graph.assertions.map { it.id }.toSet())
    }

    @Test
    fun porDefectoSoloConFuenteVerificable() {
        val ids = graph.relationsOf("card:demo_a").map { it.id }.toSet()
        assertEquals(setOf("1", "3"), ids)
        assertEquals(setOf("1", "3", "5"), graph.relationsOf("card:demo_a", GraphFilter.WITH_SEED).map { it.id }.toSet())
    }

    @Test
    fun materialPrivadoNoEsEvidenciaVerificable() {
        val privada = graph.assertions.first { it.id == "9" }
        assertFalse(graph.isVerifiable(privada))
        assertTrue(graph.relationsOf("card:demo_b").none { it.id == "9" })
    }

    @Test
    fun filtroDeTradicionYDesacuerdoSinFusionar() {
        val a = graph.relationsOf("card:demo_a", GraphFilter(traditions = setOf("demo_b")))
        assertEquals(listOf("3"), a.map { it.id })
        // las dos letras de A conviven
        assertEquals(setOf("letter:demo_x", "letter:demo_y"), graph.relationsOf("card:demo_a").map { it.to }.toSet())
    }

    @Test
    fun gradoDependeDelFiltro() {
        assertEquals(2, graph.degree("card:demo_a"))
        assertEquals(3, graph.degree("card:demo_a", GraphFilter.WITH_SEED))
        assertEquals(1, graph.degree("card:demo_a", GraphFilter(traditions = setOf("demo_a"))))
    }

    @Test
    fun caminoCortoConPasosJustificados() {
        val paths = graph.shortestPaths("card:demo_a", "card:demo_b")
        assertEquals(1, paths.size)
        assertEquals(listOf("1", "2"), paths[0].steps.map { it.assertion.id })
        assertFalse(paths[0].mixesTraditions)
    }

    @Test
    fun lasCartasNoSonIntermediasYElLimiteDeProfundidadSeRespeta() {
        // B -> C solo podría ir por A (carta) o por la semilla: sin semilla no hay camino
        assertTrue(graph.shortestPaths("card:demo_b", "card:demo_c").isEmpty())
        assertTrue(graph.shortestPaths("card:demo_a", "card:demo_b", maxDepth = 1).isEmpty())
    }

    @Test
    fun caminoQueMezclaTradicionesSeMarca() {
        val mixed = KnowledgeGraph(
            nodes,
            listOf(
                rel("1", "card:demo_a", "letter:demo_x", tradition = "demo_a"),
                rel("2", "card:demo_b", "letter:demo_x", tradition = "demo_b")
            )
        ).shortestPaths("card:demo_a", "card:demo_b").single()
        assertTrue(mixed.mixesTraditions)
    }

    @Test
    fun ciclosNoCuelganLaBusquedaYHayLimiteDeResultados() {
        val many = (1..10).flatMap { i ->
            listOf(
                rel("a$i", "card:demo_a", "letter:l$i"),
                rel("b$i", "card:demo_b", "letter:l$i"),
                rel("c$i", "letter:l$i", "letter:l${i % 10 + 1}", RelationType.OPPOSED)
            )
        }
        val g = KnowledgeGraph(nodes + (1..10).map { node("letter:l$it") }, many)
        assertEquals(3, g.shortestPaths("card:demo_a", "card:demo_b", limit = 3).size)
    }

    @Test
    fun vecinosComunesExcluyenCartas() {
        val shared = graph.sharedNeighbors(listOf("card:demo_a", "card:demo_b"))
        assertEquals(setOf("letter:demo_x"), shared.keys)
    }

    @Test
    fun sinEvidenciaLaConexionLoDice() {
        val pair = Connections.forReading(graph, listOf("demo_b", "demo_c")).single()
        assertFalse(pair.hasDocumented)
        assertTrue(pair.seedThemes.isEmpty())
        val ac = Connections.forReading(graph, listOf("demo_a", "demo_c")).single()
        assertTrue(ac.hasDocumented) // por la letra Y en demo_b
        assertEquals(listOf("Tema"), ac.seedThemes)
    }

    @Test
    fun frasesLeiblesEnAmbosSentidos() {
        val a = graph.assertions.first { it.id == "1" }
        assertTrue(graph.sentence(a).contains("Carta A lleva la letra hebrea X"))
        assertTrue(graph.sentence(a, "letter:demo_x").contains("X es la letra de Carta A"))
    }

    @Test
    fun losGradosPrecalculadosCoincidenConLasRelacionesDeCadaNodo() {
        val filters = listOf(GraphFilter.DEFAULT, GraphFilter.WITH_SEED, GraphFilter(traditions = setOf("demo_b")))
        for (f in filters) {
            val degrees = graph.degrees(f)
            for (id in graph.nodes.keys) {
                assertEquals("$id con $f", graph.relationsOf(id, f).size, degrees[id] ?: 0)
                assertEquals(graph.relationsOf(id, f).size, graph.degree(id, f))
            }
        }
    }

    @Test
    fun laBusquedaIndexadaIgnoraAcentosYConservaElOrden() {
        val all = graph.search("")
        assertEquals(all.sortedWith(compareBy({ it.type.ordinal }, { it.label.lowercase() })).map { it.type }, all.map { it.type })
        assertEquals(graph.search("DEMO").size, graph.search("demo").size)
    }
}
