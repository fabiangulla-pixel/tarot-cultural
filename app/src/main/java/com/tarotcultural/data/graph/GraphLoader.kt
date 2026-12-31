package com.tarotcultural.data.graph

import android.content.Context
import android.util.Log
import com.tarotcultural.domain.graph.Assertion
import com.tarotcultural.domain.graph.Evidence
import com.tarotcultural.domain.graph.GraphNode
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.domain.graph.NodeType
import com.tarotcultural.domain.graph.Origin
import com.tarotcultural.domain.graph.RelationType
import com.tarotcultural.domain.graph.Status
import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.domain.model.MinorArcana
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.domain.storytelling.ThemeLexicon
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Arma el [KnowledgeGraph] con dos capas:
 *
 * 1. `graph_seed.json` (generado por `corpus_pipeline/grafo/construir.py`):
 *    correspondencias y bibliografía con su evidencia.
 * 2. La semilla del catálogo de la app: carta → eje temático, oposiciones entre
 *    ejes y símbolos. Es curaduría del proyecto sin cita por relación, así que
 *    entra con `evidence` vacía y la interfaz la rotula aparte.
 *
 * No toca la base de datos: el grafo es de solo lectura, se reconstruye igual
 * en cada arranque (importación idempotente) y no hay datos del usuario que
 * migrar. Un asset con versión de esquema desconocida se descarta entero (se
 * queda la semilla del catálogo) en lugar de leerse a medias.
 */
object GraphLoader {
    const val ASSET = "graph_seed.json"
    const val SCHEMA_VERSION = 1
    private const val TAG = "GraphLoader"

    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): KnowledgeGraph {
        val text = try {
            context.assets.open(ASSET).bufferedReader().use { it.readText() }
        } catch (e: java.io.IOException) {
            Log.w(TAG, "Sin $ASSET: solo la semilla del catálogo", e)
            null
        }
        return build(text) { Log.w(TAG, it) }
    }

    /** Puro y testeable: texto del asset (o null) -> grafo. */
    fun build(assetText: String?, warn: (String) -> Unit = {}): KnowledgeGraph {
        val file = assetText?.let { parse(it, warn) }
        val nodes = catalogNodes() + file?.nodes.orEmpty().mapNotNull { it.toDomain() }
        val assertions = catalogAssertions() + file?.assertions.orEmpty().mapNotNull { it.toDomain() }
        return KnowledgeGraph(nodes.distinctBy { it.id }, assertions)
    }

    internal fun parse(text: String, warn: (String) -> Unit = {}): GraphFile? {
        val file = try {
            json.decodeFromString<GraphFile>(text)
        } catch (e: IllegalArgumentException) {
            warn("Grafo ilegible: ${e.message}")
            return null
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("Esquema ${file.schemaVersion} no soportado (se esperaba $SCHEMA_VERSION)")
            return null
        }
        return file
    }

    // --- Semilla del catálogo ---------------------------------------------

    fun conceptId(theme: String) = "concept:$theme"
    fun symbolId(symbol: String) = "symbol:" + com.tarotcultural.domain.normalization
        .ArcanaNameNormalizer.fold(symbol).replace(' ', '_')

    private fun catalogNodes(): List<GraphNode> = buildList {
        for (card in TarotCatalog.cards) {
            add(GraphNode("card:${card.cardId}", NodeType.CARD, card.canonicalName, TarotCatalog.subtitle(card.cardId)))
        }
        for (theme in ThemeLexicon.readableNames.keys) {
            add(GraphNode(conceptId(theme), NodeType.CONCEPT, ThemeLexicon.readable(theme).replaceFirstChar { it.uppercaseChar() }))
        }
        val symbols = CanonicalArcana.cards.flatMap { it.coreSymbols } +
            MinorArcana.Suit.entries.flatMap { it.symbols }
        for (s in symbols.distinct()) add(GraphNode(symbolId(s), NodeType.SYMBOL, s))
    }

    private fun seed(type: RelationType, from: String, to: String, directed: Boolean = true) = Assertion(
        id = "seed:${type.id}:$from->$to",
        type = type, from = from, to = to, directed = directed,
        tradition = null, deck = null, evidence = emptyList(),
        status = Status.REVIEWED, origin = Origin.CURATION, version = 1
    )

    private fun catalogAssertions(): List<Assertion> = buildList {
        for (card in TarotCatalog.cards) {
            for (theme in card.culturalThemes.distinct()) {
                add(seed(RelationType.HAS_THEME, "card:${card.cardId}", conceptId(theme)))
            }
        }
        for ((a, b) in ThemeLexicon.oppositions) {
            add(seed(RelationType.OPPOSED, conceptId(a), conceptId(b), directed = false))
        }
        for (card in CanonicalArcana.cards) {
            for (s in card.coreSymbols.distinct()) {
                add(seed(RelationType.HAS_SYMBOL, "card:${card.cardId}", symbolId(s)))
            }
        }
        for (suit in MinorArcana.Suit.entries) {
            for (s in suit.symbols) add(seed(RelationType.SUIT_SYMBOL, "suit:${suit.id}", symbolId(s)))
        }
    }

    // --- Formato del asset ----------------------------------------------

    @Serializable
    internal data class GraphFile(
        val schemaVersion: Int,
        val nodes: List<NodeDto> = emptyList(),
        val assertions: List<AssertionDto> = emptyList()
    )

    @Serializable
    internal data class NodeDto(
        val id: String,
        val type: String,
        val label: String,
        val description: String? = null,
        val citation: String? = null,
        val url: String? = null,
        val rights: String? = null
    ) {
        fun toDomain(): GraphNode? {
            val t = NodeType.of(type) ?: return null
            if (t == NodeType.CARD) return null // las cartas salen del catálogo
            return GraphNode(id, t, label, description, citation, url, rights)
        }
    }

    @Serializable
    internal data class EvidenceDto(val work: String, val locator: String? = null)

    @Serializable
    internal data class AssertionDto(
        val id: String,
        val type: String,
        val from: String,
        val to: String,
        val directed: Boolean = true,
        val tradition: String? = null,
        val deck: String? = null,
        val evidence: List<EvidenceDto> = emptyList(),
        val status: String,
        val origin: String,
        val version: Int = 1,
        val note: String? = null
    ) {
        fun toDomain(): Assertion? {
            val relation = RelationType.of(type) ?: return null
            val st = Status.of(status) ?: return null
            val or = Origin.of(origin) ?: return null
            return Assertion(
                id = id, type = relation, from = from, to = to, directed = directed,
                tradition = tradition, deck = deck,
                evidence = evidence.map { Evidence(it.work, it.locator) },
                status = st, origin = or, version = version, note = note
            )
        }
    }
}
