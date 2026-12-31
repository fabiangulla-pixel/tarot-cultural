package com.tarotcultural.domain.graph

/**
 * Conexiones entre las cartas de una lectura, separadas por calidad:
 *
 * - `direct`: una afirmación une las dos cartas.
 * - `paths`: caminos cortos por nodos intermedios, SOLO con afirmaciones
 *   documentadas (fuente verificable). Son una inferencia del grafo: se
 *   muestran como «camino en la red», no como interpretación. Primero los que
 *   se quedan dentro de una sola tradición; los que mezclan sistemas van
 *   después y marcados. La bibliografía no sirve de puente («ambas se estudian
 *   en Waite» no une nada: Waite trata todas las cartas).
 * - `seedThemes`: ejes temáticos que comparten según la semilla del catálogo
 *   (curaduría sin cita), aparte y rotulados.
 */
data class PairConnection(
    val a: String,
    val b: String,
    val direct: List<Assertion>,
    val paths: List<GraphPath>,
    val seedThemes: List<String>,
    val scenes: List<List<Assertion>> = emptyList()
) {
    val hasDocumented: Boolean get() = direct.isNotEmpty() || paths.isNotEmpty() || scenes.isNotEmpty()
    val routes: List<List<GraphPath>> get() = paths.groupBy { it.intermediate }.values.toList()
}

object Connections {
    private val NOT_A_BRIDGE = setOf(NodeType.WORK, NodeType.AUTHOR, NodeType.DECK, NodeType.TRADITION)

    /** Caminos de una sola tradición primero, luego el resto; sin repetir. */
    internal fun paths(
        graph: KnowledgeGraph,
        a: String,
        b: String,
        filter: GraphFilter,
        maxDepth: Int,
        limit: Int
    ): List<GraphPath> {
        val traditions = filter.traditions ?: graph.traditions.toSet()
        val single = traditions.flatMap { t ->
            graph.shortestPaths(a, b, filter.copy(traditions = setOf(t)), maxDepth, limit, NOT_A_BRIDGE)
        }
        val any = graph.shortestPaths(a, b, filter, maxDepth, limit, NOT_A_BRIDGE)
        val candidates = (single + any)
            .filter { it.length > 1 }
            .distinctBy { p -> p.steps.map { it.assertion.id } }
            .sortedWith(compareBy({ it.mixesTraditions }, { it.length }))
        // Una misma secuencia de nodos puede tener varias atribuciones. Reservamos espacio
        // para las otras rutas antes de mostrar las variantes de una misma secuencia.
        val routes = candidates.groupBy { it.intermediate }.values.take(limit)
        return routes.flatMap { it.take(limit) }
    }

    /** Límite de pares para no desbordar la pantalla con lecturas largas. */
    const val MAX_PAIRS = 6

    fun forReading(
        graph: KnowledgeGraph,
        cardIds: List<String>,
        filter: GraphFilter = GraphFilter.DEFAULT,
        maxDepth: Int = 4,
        pathsPerPair: Int = 3,
        offset: Int = 0
    ): List<PairConnection> {
        val nodes = cardIds.distinct().map { "card:$it" }.filter { graph.node(it) != null }
        val documented = filter.copy(includeSeed = false)
        val pairs = buildList {
            for (i in nodes.indices) for (j in i + 1 until nodes.size) add(nodes[i] to nodes[j])
        }.drop(offset).take(MAX_PAIRS)
        return pairs.map { (a, b) ->
            PairConnection(
                a = a,
                b = b,
                direct = graph.directRelations(a, b, documented),
                paths = paths(graph, a, b, documented, maxDepth, pathsPerPair),
                scenes = graph.sharedScenes(a, b, documented),
                seedThemes = graph.sharedNeighbors(listOf(a, b), filter.copy(includeSeed = true))
                    .filterKeys { NodeType.ofNode(it) == NodeType.CONCEPT }
                    .filterValues { list -> list.all { it.evidence.isEmpty() } }
                    .keys.map { graph.label(it) }.sorted()
            )
        }
    }
}
