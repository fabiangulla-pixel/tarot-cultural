package com.tarotcultural.domain.graph

import com.tarotcultural.domain.normalization.ArcanaNameNormalizer

/**
 * Grafo en memoria. Es pequeño (cientos de nodos, cientos de afirmaciones), se
 * construye una vez desde el asset y el catálogo, y responde sin red ni base
 * de datos. Inmutable: varias pantallas pueden consultarlo a la vez.
 */
class KnowledgeGraph(nodes: Collection<GraphNode>, assertions: Collection<Assertion>) {

    val nodes: Map<String, GraphNode> = nodes.associateBy { it.id }

    /** Solo lo publicable: revisado, con extremos existentes, sin repetidos. */
    val assertions: List<Assertion> = assertions
        .filter { it.status == Status.REVIEWED && it.from in this.nodes && it.to in this.nodes }
        .distinctBy { it.id }

    private val byNode: Map<String, List<Assertion>> = buildMap<String, MutableList<Assertion>> {
        for (a in this@KnowledgeGraph.assertions) {
            getOrPut(a.from) { mutableListOf() }.add(a)
            if (a.to != a.from) getOrPut(a.to) { mutableListOf() }.add(a)
        }
    }

    fun node(id: String): GraphNode? = nodes[id]

    fun label(id: String): String = nodes[id]?.label ?: id.substringAfter(':')

    /**
     * Evidencia verificable: cita al menos una obra del grafo y ninguna es
     * material privado. La semilla del catálogo no cita nada: no lo es.
     */
    fun isVerifiable(a: Assertion): Boolean = verifiable[a.id] ?: computeVerifiable(a)

    private fun computeVerifiable(a: Assertion): Boolean = a.evidence.isNotEmpty() && a.evidence.all { ev ->
        val work = nodes[ev.workId]
        work != null && work.rights != "privado"
    }

    // Se calcula una vez: los filtros lo consultan por cada afirmación y cada pantalla.
    private val verifiable: Map<String, Boolean> = this.assertions.associate { it.id to computeVerifiable(it) }

    fun passes(a: Assertion, filter: GraphFilter): Boolean {
        if (!filter.includeSeed && !isVerifiable(a)) return false
        val traditions = filter.traditions ?: return true
        return a.tradition == null || a.tradition in traditions
    }

    /** Afirmaciones que tocan un nodo, bajo el filtro. */
    fun relationsOf(nodeId: String, filter: GraphFilter = GraphFilter.DEFAULT): List<Assertion> =
        byNode[nodeId].orEmpty().filter { passes(it, filter) }

    /**
     * Grado: cuántas relaciones tiene el nodo con los filtros actuales.
     * Depende de los datos cargados; no mide importancia.
     */
    fun degree(nodeId: String, filter: GraphFilter = GraphFilter.DEFAULT): Int = degrees(filter)[nodeId] ?: 0

    /** Grado de todos los nodos con un filtro; se calcula una vez por filtro. */
    fun degrees(filter: GraphFilter = GraphFilter.DEFAULT): Map<String, Int> =
        degreeCache.getOrPut(filter) {
            buildMap { for ((id, list) in byNode) put(id, list.count { passes(it, filter) }) }
        }

    private val degreeCache = java.util.concurrent.ConcurrentHashMap<GraphFilter, Map<String, Int>>()

    /** Tradiciones presentes en el grafo, para los filtros. */
    val traditions: List<String> = this.assertions.mapNotNull { it.tradition }.distinct().sorted()

    /** Búsqueda por etiqueta, sin acentos ni mayúsculas. */
    fun search(query: String, types: Set<NodeType>? = null, limit: Int = 200): List<GraphNode> {
        val q = ArcanaNameNormalizer.fold(query)
        return searchIndex.asSequence()
            .filter { (node, folded) -> (types == null || node.type in types) && (q.isEmpty() || q in folded) }
            .map { it.first }
            .take(limit)
            .toList()
    }

    // Etiquetas normalizadas y orden de la lista, una sola vez y no en cada tecla.
    private val searchIndex: List<Pair<GraphNode, String>> = this.nodes.values
        .map { it to ArcanaNameNormalizer.fold(it.label) }
        .sortedWith(compareBy({ it.first.type.ordinal }, { it.second }))

    /**
     * Caminos más cortos entre dos nodos (búsqueda en anchura sobre la vista no
     * dirigida). Límites: `maxDepth` pasos y `limit` caminos. Las cartas solo
     * pueden ser extremos, nunca intermedias: un camino «A – letra – C – signo – B»
     * diría más de C que de A y B. `avoid` excluye otros tipos como intermedios.
     * Los ciclos no se recorren porque ningún camino repite nodo.
     */
    fun shortestPaths(
        from: String,
        to: String,
        filter: GraphFilter = GraphFilter.DEFAULT,
        maxDepth: Int = 4,
        limit: Int = 5,
        avoid: Set<NodeType> = emptySet()
    ): List<GraphPath> {
        if (from == to || from !in nodes || to !in nodes) return emptyList()
        var frontier: List<List<PathStep>> = listOf(emptyList())
        val found = mutableListOf<GraphPath>()
        val settled = mutableSetOf(from)
        for (depth in 1..maxDepth) {
            val next = mutableListOf<List<PathStep>>()
            val reachedNow = mutableSetOf<String>()
            for (partial in frontier) {
                val at = partial.lastOrNull()?.toNode ?: from
                val onPath = partial.map { it.fromNode }.toSet() + at
                for (a in relationsOf(at, filter)) {
                    val other = a.other(at)
                    if (other in onPath) continue
                    val step = PathStep(a, at, other)
                    if (other == to) {
                        found += GraphPath(partial + step)
                        if (found.size >= limit) return found
                        continue
                    }
                    val type = NodeType.ofNode(other)
                    if (other in settled || type == NodeType.CARD || type in avoid) continue
                    reachedNow += other
                    next += partial + step
                }
            }
            if (found.isNotEmpty()) return found
            settled += reachedNow
            frontier = next
            if (frontier.isEmpty()) break
        }
        return found
    }

    /**
     * Vecinos comunes de varias cartas: nodos a los que TODAS llegan con una
     * sola afirmación. Es lo más legible de una conexión («ambas se sitúan en
     * Nétsaj»); se devuelven con las afirmaciones que lo justifican.
     */
    fun sharedNeighbors(
        cards: List<String>,
        filter: GraphFilter = GraphFilter.DEFAULT
    ): Map<String, List<Assertion>> {
        if (cards.size < 2) return emptyMap()
        val perCard = cards.map { c -> relationsOf(c, filter).groupBy { it.other(c) } }
        val common = perCard.map { it.keys }.reduce { acc, keys -> acc intersect keys }
            .filter { NodeType.ofNode(it) != NodeType.CARD }
        return common.associateWith { n -> perCard.flatMap { it[n].orEmpty() } }
    }

    /** Afirmaciones que unen dos cartas directamente. */
    fun directRelations(a: String, b: String, filter: GraphFilter = GraphFilter.DEFAULT): List<Assertion> =
        relationsOf(a, filter).filter { it.other(a) == b }

    /** «Según la Golden Dawn, la Torre lleva la letra hebrea Pe.» */
    fun sentence(a: Assertion, readFrom: String = a.from): String {
        val subject = label(readFrom)
        val verb = if (readFrom == a.from || !a.directed) a.type.forward else a.type.backward
        val obj = midSentence(label(a.other(readFrom)))
        val core = contract("$subject $verb $obj")
        return Traditions.accordingTo(a.tradition)?.let { "$it, ${midSentence(core)}." } ?: "$core."
    }

    /** Artículo inicial en minúscula dentro de la frase: «La Torre» -> «la Torre». */
    private fun midSentence(s: String): String {
        val first = s.substringBefore(' ')
        return if (first in setOf("El", "La", "Los", "Las")) s.replaceFirstChar { it.lowercaseChar() } else s
    }

    /** «de el» -> «del», «a el» -> «al». */
    private fun contract(s: String): String = s.replace(" de el ", " del ").replace(" a el ", " al ")
}
