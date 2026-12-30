package com.tarotcultural.domain.graph

/**
 * Grafo de conocimiento: nodos tipados con identificador estable
 * («tipo:slug», p. ej. `card:the_tower`, `letter:pe`) y AFIRMACIONES tipadas
 * entre ellos, cada una con su tradición, su evidencia, su estado editorial y
 * su origen. Dos afirmaciones distintas sobre los mismos nodos (la Golden Dawn
 * y Lévi dan letras distintas al Loco) conviven sin fusionarse.
 *
 * Una carta abstracta (`card:the_tower`) no es su dibujo en un mazo: los mazos
 * son nodos aparte (`deck:…`) y una afirmación puede limitarse a un mazo con
 * [Assertion.deck].
 */
enum class NodeType(val id: String, val label: String, val plural: String) {
    CARD("card", "Carta", "Cartas"),
    CONCEPT("concept", "Eje temático", "Ejes temáticos"),
    SYMBOL("symbol", "Símbolo", "Símbolos"),
    TRADITION("tradition", "Tradición", "Tradiciones"),
    DECK("deck", "Mazo", "Mazos"),
    AUTHOR("author", "Autor", "Autores"),
    WORK("work", "Obra", "Obras"),
    FRAGMENT("fragment", "Fragmento", "Fragmentos"),
    LETTER("letter", "Letra hebrea", "Letras hebreas"),
    PATH("path", "Sendero", "Senderos"),
    SEFIRA("sefira", "Séfira", "Séfiras"),
    PLANET("planet", "Astro", "Astros"),
    SIGN("sign", "Signo", "Signos"),
    ELEMENT("element", "Elemento", "Elementos"),
    SUIT("suit", "Palo", "Palos"),
    DECAN("decan", "Decanato", "Decanatos"),
    PILLAR("pillar", "Pilar del Árbol", "Pilares del Árbol"),
    ARCHETYPE("archetype", "Arquetipo", "Arquetipos"),
    DEITY("deity", "Dios de Egipto", "Dioses de Egipto");

    companion object {
        fun of(id: String): NodeType? = entries.firstOrNull { it.id == id }
        fun ofNode(nodeId: String): NodeType? = of(nodeId.substringBefore(':'))
    }
}

data class GraphNode(
    val id: String,
    val type: NodeType,
    val label: String,
    val description: String? = null,
    /** Solo obras: cita completa, enlace (si es de acceso libre) y derechos. */
    val citation: String? = null,
    val url: String? = null,
    val rights: String? = null
)

enum class Status(val id: String, val label: String) {
    PROPOSED("propuesta", "Propuesta"),
    REVIEWED("revisada", "Revisada"),
    REJECTED("rechazada", "Rechazada");

    companion object {
        fun of(id: String): Status? = entries.firstOrNull { it.id == id }
    }
}

enum class Origin(val id: String, val label: String, val explanation: String) {
    SOURCE("fuente", "Fuente citada", "La relación la formula la obra citada."),
    CURATION(
        "curaduria", "Curaduría del proyecto",
        "La estableció el equipo editorial de ArcanApp."
    ),
    INFERENCE(
        "inferencia", "Inferencia",
        "Se dedujo de los datos; ninguna fuente la formula tal cual."
    );

    /** Explicación ajustada a si hay o no obra que respalde la afirmación. */
    fun explain(hasEvidence: Boolean): String = when {
        this == CURATION && hasEvidence -> "$explanation La obra citada la respalda."
        this == CURATION -> "$explanation No se atribuye a ninguna obra."
        else -> explanation
    }

    companion object {
        fun of(id: String): Origin? = entries.firstOrNull { it.id == id }
    }
}

/** Una prueba: la obra (o fragmento) que respalda la afirmación y dónde. */
data class Evidence(val workId: String, val locator: String?)

/** Tradición interpretativa con nombre legible. */
object Traditions {
    const val GOLDEN_DAWN = "golden_dawn"
    const val LEVI = "levi"

    private val labels = mapOf(
        GOLDEN_DAWN to "Golden Dawn",
        LEVI to "Sistema francés (Lévi)",
        "waite" to "Waite",
        "yetzira" to "Séfer Yetzirá (Westcott)",
        "mathers" to "Cábala de Mathers",
        "mellet" to "Mellet (1781)",
        "crowley" to "Crowley",
        "gebelin" to "Court de Gébelin (1781)",
        "papus" to "Papus",
        "falconnier" to "Falconnier (1896)",
        "posjunguiana" to "Lectura posjunguiana"
    )

    fun label(id: String?): String? = id?.let { labels[it] ?: it.replace('_', ' ') }

    /** «Según la Golden Dawn», para encabezar una explicación. */
    fun accordingTo(id: String?): String? = when (id) {
        null -> null
        GOLDEN_DAWN -> "Según la Golden Dawn"
        LEVI -> "Según el sistema francés de Lévi"
        "waite" -> "Según Waite"
        "yetzira" -> "Según el Séfer Yetzirá de Westcott"
        "mathers" -> "Según la cábala que resume Mathers"
        "mellet" -> "Según el conde de Mellet"
        "crowley" -> "Según Crowley"
        "gebelin" -> "Según Court de Gébelin"
        "papus" -> "Según Papus"
        "falconnier" -> "Según Falconnier"
        "posjunguiana" -> "En la lectura posjunguiana"
        else -> "Según la tradición ${label(id)}"
    }
}

data class Assertion(
    val id: String,
    val type: RelationType,
    val from: String,
    val to: String,
    val directed: Boolean,
    val tradition: String?,
    val deck: String?,
    val evidence: List<Evidence>,
    val status: Status,
    val origin: Origin,
    val version: Int,
    val note: String? = null
) {
    fun other(nodeId: String): String = if (from == nodeId) to else from
    fun touches(nodeId: String): Boolean = from == nodeId || to == nodeId
}

/**
 * Tipos de relación, con la frase en ambos sentidos para leer una afirmación
 * desde cualquiera de sus extremos («La Torre lleva la letra Pe» / «Pe es la
 * letra de la Torre»).
 */
enum class RelationType(
    val id: String,
    val forward: String,
    val backward: String,
    val group: RelationGroup
) {
    HAS_THEME("tiene_tema", "se asocia con el eje", "eje de", RelationGroup.CONCEPTS),
    OPPOSED("opuesto_a", "está en tensión con", "está en tensión con", RelationGroup.CONCEPTS),
    HAS_SYMBOL("tiene_simbolo", "lleva el símbolo", "aparece en", RelationGroup.SYMBOLS),
    SUIT_SYMBOL("simbolo_del_palo", "lleva el símbolo", "símbolo del palo", RelationGroup.SYMBOLS),
    HEBREW_LETTER("letra_hebrea", "lleva la letra hebrea", "es la letra de", RelationGroup.CORRESPONDENCES),
    SUIT_LETTER("letra_del_palo", "lleva la letra hebrea", "es la letra del palo", RelationGroup.CORRESPONDENCES),
    PATH("sendero", "ocupa el", "lo ocupa", RelationGroup.CORRESPONDENCES),
    JOINS("une", "une la séfira", "está unida por el", RelationGroup.CORRESPONDENCES),
    ASTROLOGY("astrologia", "se atribuye a", "está asignado a", RelationGroup.CORRESPONDENCES),
    SEFIRA("sefira", "se sitúa en la séfira", "contiene a", RelationGroup.CORRESPONDENCES),
    DECAN("decanato", "tiene el decanato", "es el decanato de", RelationGroup.CORRESPONDENCES),
    DECAN_PLANET("planeta_del_decanato", "está regido por", "rige el decanato", RelationGroup.CORRESPONDENCES),
    DECAN_SIGN("signo_del_decanato", "cae en el signo", "contiene el decanato", RelationGroup.CORRESPONDENCES),
    SUIT("palo", "pertenece al palo", "incluye a", RelationGroup.CORRESPONDENCES),
    ELEMENT("elemento", "se atribuye al elemento", "es el elemento de", RelationGroup.CORRESPONDENCES),
    STUDIED_IN("estudiada_en", "se estudia en", "estudia", RelationGroup.WORKS),
    WRITTEN_BY("escrita_por", "fue escrita por", "escribió", RelationGroup.WORKS),
    CREATED_BY("creado_por", "fue creado por", "creó", RelationGroup.WORKS),
    FOLLOWS("sigue_sistema", "sigue el sistema de la", "es el sistema que sigue", RelationGroup.WORKS),
    COMMENTED_WITH("comentadas_juntas", "se comentó junto a", "se comentó junto a", RelationGroup.CARDS),
    LETTER_ASTRO("letra_astro", "corresponde a", "corresponde a la letra", RelationGroup.CORRESPONDENCES),
    LETTER_SEFIRA("letra_en_sefira", "está en la séfira", "recibe la letra", RelationGroup.CORRESPONDENCES),
    SEFIRA_ASTRO("sefira_astro", "tiene como astro a", "es el astro de la séfira", RelationGroup.CORRESPONDENCES),
    PILLAR("pilar", "está en el", "sostiene a", RelationGroup.CORRESPONDENCES),
    NAME_FORCE("fuerza_del_nombre", "representa la letra", "está representada por", RelationGroup.CORRESPONDENCES),
    CHILD_OF("hijo_de", "nace de", "engendra a", RelationGroup.CARDS),
    THRONE_OF("trono_de", "es el trono de", "tiene por trono a", RelationGroup.CARDS),
    SWAPPED("intercambio", "cambió su lugar con", "cambió su lugar con", RelationGroup.CARDS),
    SHOWS("muestra", "muestra, en el mazo de Waite y Smith,", "aparece, en el mazo de Waite y Smith, en", RelationGroup.SYMBOLS),
    ARCHETYPE("arquetipo", "se lee como", "se reconoce en", RelationGroup.PSYCHOLOGY),
    APPEARS_IN("aparece_en", "aparece en", "usa la carta", RelationGroup.CULTURE),
    EVOKES("evoca_dios", "se ha unido a", "se ha visto en", RelationGroup.DEITIES),
    DIVINE_CHILD("hijo_divino", "desciende de", "engendra a", RelationGroup.DEITIES),
    DIVINE_CONSORT("pareja_divina", "forma pareja con", "forma pareja con", RelationGroup.DEITIES),
    DIVINE_FUSION("fusion_divina", "se funde con", "se funde con", RelationGroup.DEITIES),
    FORM_OF("forma_de", "es una forma de", "tiene por forma a", RelationGroup.DEITIES),
    ENEMY_OF("enemigo_de", "se enfrenta a", "se enfrenta a", RelationGroup.DEITIES),
    DIVINE_ASTRO("astro_divino", "se identifica con", "es el astro o elemento de", RelationGroup.DEITIES);

    companion object {
        fun of(id: String): RelationType? = entries.firstOrNull { it.id == id }
    }
}

enum class RelationGroup(val label: String) {
    CONCEPTS("Ejes temáticos"),
    SYMBOLS("Símbolos"),
    CORRESPONDENCES("Correspondencias"),
    WORKS("Obras y autores"),
    CARDS("Cartas"),
    CULTURE("Literatura y cultura"),
    PSYCHOLOGY("Arquetipos"),
    DEITIES("Dioses de Egipto")
}

/**
 * Qué se muestra. Por defecto, solo afirmaciones REVISADAS con evidencia
 * verificable; la semilla del catálogo (curaduría sin cita) se incluye solo si
 * se pide y siempre rotulada. Las afirmaciones sin tradición pasan cualquier
 * filtro de tradición.
 */
data class GraphFilter(
    val includeSeed: Boolean = false,
    val traditions: Set<String>? = null
) {
    companion object {
        val DEFAULT = GraphFilter()
        val WITH_SEED = GraphFilter(includeSeed = true)
    }
}

/** Un paso de un camino: la afirmación y el nodo al que lleva. */
data class PathStep(val assertion: Assertion, val fromNode: String, val toNode: String)

/** Camino entre dos nodos; `traditions` delata si mezcla sistemas distintos. */
data class GraphPath(val steps: List<PathStep>) {
    val length: Int get() = steps.size
    val traditions: Set<String> get() = steps.mapNotNull { it.assertion.tradition }.toSet()
    val mixesTraditions: Boolean get() = traditions.size > 1
    val usesSeed: Boolean get() = steps.any { it.assertion.evidence.isEmpty() }
    val intermediate: List<String> get() = steps.dropLast(1).map { it.toNode }
}
