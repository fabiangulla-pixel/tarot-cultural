package com.tarotcultural.domain.taller

/** Clase de pieza: decide su sitio y qué queda detrás de qué. El orden es el de las capas. */
enum class PieceKind(val id: String, val label: String) {
    LANDSCAPE("paisaje", "Paisajes"),
    SKY("cielo", "Cielo"),
    FIGURE("figura", "Figuras"),
    OBJECT("objeto", "Objetos y animales")
}

/** Un recorte de un grabado antiguo. [motifs]: nodos de la red que comparte con otras cartas. */
data class Piece(
    val id: String,
    val name: String,
    val kind: PieceKind,
    val cardId: String,
    val motifs: List<String>,
    val scale: Float,
    val width: Int,
    val height: Int
) {
    /** Alto por ancho. */
    val ratio: Float get() = height.toFloat() / width
}

data class PieceCatalog(val source: String, val pieces: List<Piece>) {
    private val byId = pieces.associateBy { it.id }
    operator fun get(id: String): Piece? = byId[id]
}

/** Medidas de la carta, las del original de Dodal. Todo lo demás va en fracciones. */
object CardFrame {
    const val WIDTH = 840f
    const val HEIGHT = 1533f
    const val SIDE = 28f / WIDTH
    const val TOP = 108f / HEIGHT
    const val BOTTOM = 1433f / HEIGHT
}

/**
 * Una pieza en la carta. [cx], [cy] y [width] son fracciones del ancho y el alto de
 * la carta. [placedByHand]: la movió la persona, así que el taller ya no la recoloca.
 */
data class PlacedPiece(
    val pieceId: String,
    val cx: Float = 0.5f,
    val cy: Float = 0.5f,
    val width: Float = 0.5f,
    val rotation: Float = 0f,
    val flipped: Boolean = false,
    val placedByHand: Boolean = false
)

/** Una carta inventada. Las piezas van de atrás hacia delante. */
data class CardDesign(
    val id: String,
    val number: Int? = null,
    val title: String = "",
    val pieces: List<PlacedPiece> = emptyList()
) {
    val isBlank: Boolean get() = pieces.isEmpty() && title.isBlank() && number == null
}

/**
 * Las reglas del taller, sin nada de Android. Al sumar una pieza la carta se
 * recompone sola: el paisaje al fondo, el cielo arriba, las figuras de pie sobre
 * el suelo y los objetos a los lados. Lo que la persona movió se respeta.
 */
class Workshop(private val catalog: PieceCatalog) {

    fun add(design: CardDesign, pieceId: String): CardDesign {
        val piece = catalog[pieceId] ?: return design
        if (design.pieces.size >= MAX_PIECES) return design
        // Dos paisajes no caben en una carta: el nuevo reemplaza al anterior.
        val kept = if (piece.kind == PieceKind.LANDSCAPE) design.pieces.filter { kindOf(it) != PieceKind.LANDSCAPE } else design.pieces
        // Entra encima de las de su clase y debajo de las clases siguientes.
        val at = kept.indexOfLast { kindOf(it) <= piece.kind } + 1
        return arrange(design.copy(pieces = kept.take(at) + PlacedPiece(pieceId) + kept.drop(at)))
    }

    fun remove(design: CardDesign, index: Int): CardDesign =
        if (index !in design.pieces.indices) design
        else arrange(design.copy(pieces = design.pieces.filterIndexed { i, _ -> i != index }))

    /** Mueve, agranda o gira una pieza, sin dejar que se pierda fuera de la carta. */
    fun transform(design: CardDesign, index: Int, dx: Float = 0f, dy: Float = 0f, zoom: Float = 1f, turn: Float = 0f): CardDesign =
        update(design, index) {
            it.copy(
                cx = (it.cx + dx).coerceIn(0f, 1f),
                cy = (it.cy + dy).coerceIn(0f, 1f),
                width = (it.width * zoom).coerceIn(MIN_WIDTH, MAX_WIDTH),
                rotation = (it.rotation + turn) % 360f,
                placedByHand = true
            )
        }

    fun flip(design: CardDesign, index: Int): CardDesign = update(design, index) { it.copy(flipped = !it.flipped) }

    /** Sube o baja una capa. Devuelve la carta y el nuevo lugar de la pieza. */
    fun shift(design: CardDesign, index: Int, up: Boolean): Pair<CardDesign, Int> {
        val to = if (up) index + 1 else index - 1
        if (index !in design.pieces.indices || to !in design.pieces.indices) return design to index
        val list = design.pieces.toMutableList()
        list[index] = design.pieces[to]
        list[to] = design.pieces[index]
        return design.copy(pieces = list) to to
    }

    /** Vuelve a la composición automática. */
    fun tidy(design: CardDesign): CardDesign =
        arrange(design.copy(pieces = design.pieces.map { it.copy(placedByHand = false, rotation = 0f) }))

    /** Cartas que muestran los mismos motivos: motivo -> piezas de la carta que lo traen. */
    fun motifs(design: CardDesign): Map<String, List<Piece>> =
        design.pieces.mapNotNull { catalog[it.pieceId] }.distinct()
            .flatMap { p -> p.motifs.map { it to p } }
            .groupBy({ it.first }, { it.second })

    private fun kindOf(p: PlacedPiece): PieceKind = catalog[p.pieceId]?.kind ?: PieceKind.OBJECT

    private fun update(design: CardDesign, index: Int, change: (PlacedPiece) -> PlacedPiece): CardDesign =
        if (index !in design.pieces.indices) design
        else design.copy(pieces = design.pieces.mapIndexed { i, p -> if (i == index) change(p) else p })

    internal fun arrange(design: CardDesign): CardDesign {
        val auto = design.pieces.filter { !it.placedByHand }
        val count = design.pieces.groupingBy { kindOf(it) }.eachCount()
        val turn = mutableMapOf<PieceKind, Int>()
        val hasSky = PieceKind.SKY in count
        val hasFigure = PieceKind.FIGURE in count
        val hasLandscape = PieceKind.LANDSCAPE in count
        val placed = design.pieces.map { p ->
            val piece = catalog[p.pieceId] ?: return@map p
            // Las movidas a mano también ocupan turno: las demás no saltan de sitio.
            val i = turn.getOrDefault(piece.kind, 0).also { turn[piece.kind] = it + 1 }
            if (auto.none { it === p }) return@map p
            val n = count.getValue(piece.kind)
            when (piece.kind) {
                PieceKind.LANDSCAPE -> fit(p, piece, 0.5f, CardFrame.BOTTOM, 1f - 2 * CardFrame.SIDE, 1f, standing = true)
                PieceKind.SKY -> sky(p, piece, i, n, hasFigure || hasLandscape || PieceKind.OBJECT in count)
                PieceKind.FIGURE -> fit(
                    p, piece, (2 * i + 1) / (2f * n), CardFrame.BOTTOM - 0.012f,
                    if (n == 1) 0.8f else 0.92f / n,
                    (if (hasSky) 0.56f else 0.8f) * piece.scale.coerceAtMost(1f) * (if (n > 2) 0.8f else 1f), standing = true
                )
                PieceKind.OBJECT -> objects(p, piece, i, n, alone = !hasFigure && !hasLandscape, hasSky)
            }
        }
        return design.copy(pieces = placed)
    }

    private fun sky(p: PlacedPiece, piece: Piece, i: Int, n: Int, below: Boolean): PlacedPiece {
        // Sin nada debajo, el cielo es toda la carta.
        if (n == 1) return if (below) fit(p, piece, 0.5f, 0.225f, 0.62f * piece.scale, 0.27f) else fit(p, piece, 0.5f, 0.42f, 0.86f * piece.scale, 0.6f)
        val (x, y) = SKY_SPOTS[i % SKY_SPOTS.size]
        return fit(p, piece, x, y, 0.4f * piece.scale.coerceAtLeast(0.45f), 0.2f)
    }

    private fun objects(p: PlacedPiece, piece: Piece, i: Int, n: Int, alone: Boolean, hasSky: Boolean): PlacedPiece {
        // Un objeto solo se comporta como un as: grande y en el centro.
        if (alone && n == 1) return fit(p, piece, 0.5f, if (hasSky) 0.65f else 0.5f, 0.72f, if (hasSky) 0.5f else 0.78f)
        val (x, y) = OBJECT_SPOTS[i % OBJECT_SPOTS.size]
        return fit(p, piece, x, y, 0.27f * piece.scale, 0.24f * piece.scale)
    }

    /** Ajusta la pieza a una caja; [standing]: `y` es el suelo que pisa, no su centro. */
    private fun fit(p: PlacedPiece, piece: Piece, x: Float, y: Float, maxWidth: Float, maxHeight: Float, standing: Boolean = false): PlacedPiece {
        val heightPerWidth = piece.ratio * CardFrame.WIDTH / CardFrame.HEIGHT
        val w = minOf(maxWidth, maxHeight / heightPerWidth)
        val half = w * heightPerWidth / 2
        // Nada automático pisa el rótulo de abajo ni el del número.
        val cy = if (standing) y - half else y.coerceIn(CardFrame.TOP + half, maxOf(CardFrame.TOP + half, CardFrame.BOTTOM - 0.01f - half))
        return p.copy(cx = x, cy = cy, width = w)
    }

    companion object {
        const val MAX_PIECES = 14
        const val MIN_WIDTH = 0.08f
        const val MAX_WIDTH = 1.6f
        private val SKY_SPOTS = listOf(
            0.27f to 0.18f, 0.73f to 0.18f, 0.5f to 0.3f, 0.17f to 0.36f, 0.83f to 0.36f, 0.5f to 0.12f
        )
        private val OBJECT_SPOTS = listOf(
            0.18f to 0.8f, 0.82f to 0.8f, 0.18f to 0.52f, 0.82f to 0.52f, 0.5f to 0.82f, 0.5f to 0.5f
        )
    }
}

/** Número a la manera de los grabadores antiguos: IIII y VIIII, no IV ni IX. */
fun engraverNumeral(n: Int): String {
    var rest = n
    return buildString {
        for ((value, symbol) in listOf(50 to 'L', 10 to 'X', 5 to 'V', 1 to 'I')) {
            while (rest >= value) { append(symbol); rest -= value }
        }
    }
}
