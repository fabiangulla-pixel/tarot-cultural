package com.tarotcultural.data.iconography

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.tarotcultural.domain.iconography.CardLens
import com.tarotcultural.domain.iconography.CardScheme
import com.tarotcultural.domain.iconography.DeckInfo
import com.tarotcultural.domain.iconography.Glyph
import com.tarotcultural.domain.iconography.Iconography
import com.tarotcultural.domain.iconography.IconographyEntry
import com.tarotcultural.domain.iconography.LensCompare
import com.tarotcultural.domain.iconography.LensKind
import com.tarotcultural.domain.iconography.LensNote
import com.tarotcultural.domain.iconography.LensSpot
import com.tarotcultural.domain.iconography.SchemeElement
import com.tarotcultural.domain.iconography.Zone
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Lee assets/iconografia/indice.json (generado por
 * corpus_pipeline/vision/linea_tiempo.py). Las miniaturas no están en el
 * repositorio: si faltan, la línea de tiempo se muestra solo con texto.
 */
object IconographyLoader {
    const val DIR = "iconografia"
    private const val SCHEMA_VERSION = 1
    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context, warn: (String) -> Unit = {}): Iconography {
        val base = try {
            val text = context.assets.open("$DIR/indice.json").bufferedReader().use { it.readText() }
            build(text, warn)
        } catch (e: java.io.IOException) {
            warn("sin índice iconográfico: ${e.message}")
            return Iconography.EMPTY
        }
        val withSchemes = try {
            val text = context.assets.open("$DIR/$SCHEMES").bufferedReader().use { it.readText() }
            buildSchemes(text, warn)?.let { (deck, byCard) -> base.withSchemes(deck, byCard) } ?: base
        } catch (e: java.io.IOException) {
            warn("sin láminas esquemáticas: ${e.message}")
            base
        }
        return try {
            val text = context.assets.open("$DIR/$LENSES").bufferedReader().use { it.readText() }
            buildLensFile(text, warn)?.let { withSchemes.withLenses(it.deckId, it.cards, it.motifs) } ?: withSchemes
        } catch (e: java.io.IOException) {
            warn("sin lupa de símbolos: ${e.message}")
            withSchemes
        }
    }

    const val LENSES = "lupa_rws.json"

    /**
     * Lupa de símbolos de un mazo: (deckId, cardId → lupa), generada por
     * corpus_pipeline/simbolos/construir_lupa.py. Un símbolo fuera de la carta
     * se salta con aviso; una carta sin símbolos no entra.
     */
    fun buildLenses(text: String, warn: (String) -> Unit = {}): Pair<String, Map<String, CardLens>>? =
        buildLensFile(text, warn)?.let { it.deckId to it.cards }

    /** La lupa de un mazo con los nombres de sus motivos. */
    data class LensSet(val deckId: String, val cards: Map<String, CardLens>, val motifs: Map<String, String>)

    fun buildLensFile(text: String, warn: (String) -> Unit = {}): LensSet? {
        val file = try {
            json.decodeFromString<LensFile>(text)
        } catch (e: kotlinx.serialization.SerializationException) {
            warn("lupa de símbolos ilegible: ${e.message}")
            return null
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("lupa con esquema ${file.schemaVersion}: se ignora")
            return null
        }
        val byCard = file.cards.mapNotNull { (cardId, dto) ->
            val spots = dto.spots.mapNotNull { s ->
                if (s.x !in 0f..1f || s.y !in 0f..1f) {
                    warn("$cardId: «${s.title}» fuera de la carta")
                    null
                } else {
                    LensSpot(
                        s.x, s.y, s.title, s.text, s.quote, s.source,
                        kind = if (s.kind == null) {
                            if (s.quote.isBlank()) LensKind.SEEN else LensKind.SOURCE
                        } else {
                            LensKind.parse(s.kind)
                        },
                        motif = s.motif?.takeIf { it in file.motifs }
                    )
                }
            }
            if (spots.isEmpty()) {
                null
            } else {
                cardId to CardLens(
                    dto.overall?.let { LensNote(it.text, it.quote, it.source) },
                    spots,
                    goldenDawn = dto.goldenDawn?.let { LensNote(it.text, it.quote, it.source) },
                    compare = dto.compare?.let { LensCompare(it.deckId, it.note) }
                )
            }
        }.toMap()
        return LensSet(file.deckId, byCard, file.motifs)
    }

    const val SCHEMES = "esquemas_rws.json"

    /**
     * Láminas esquemáticas de un mazo: (deckId, cardId → lámina). Un pictograma o
     * una zona desconocidos se saltan con aviso; el resto de la lámina queda.
     */
    fun buildSchemes(text: String, warn: (String) -> Unit = {}): Pair<String, Map<String, CardScheme>>? {
        val file = try {
            json.decodeFromString<SchemeFile>(text)
        } catch (e: kotlinx.serialization.SerializationException) {
            warn("láminas esquemáticas ilegibles: ${e.message}")
            return null
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("láminas con esquema ${file.schemaVersion}: se ignoran")
            return null
        }
        val byCard = file.cards.mapValues { (cardId, dto) ->
            CardScheme(
                dto.note,
                dto.elements.mapNotNull { e ->
                    val glyph = Glyph.entries.firstOrNull { it.name == e.glyph }
                    val zone = Zone.entries.firstOrNull { it.name == e.zone }
                    if (glyph == null || zone == null) {
                        warn("$cardId: elemento «${e.label}» con ${e.glyph}/${e.zone} desconocido")
                        null
                    } else {
                        SchemeElement(glyph, e.label, zone)
                    }
                },
                dto.numeral
            )
        }
        return file.deckId to byCard
    }

    fun build(text: String, warn: (String) -> Unit = {}): Iconography {
        val file = try {
            json.decodeFromString<IndexFile>(text)
        } catch (e: kotlinx.serialization.SerializationException) {
            warn("índice iconográfico ilegible: ${e.message}")
            return Iconography.EMPTY
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("índice iconográfico con esquema ${file.schemaVersion}: se ignora")
            return Iconography.EMPTY
        }
        val decks = file.decks.associate {
            it.id to DeckInfo(
                it.id, it.name, it.date, it.sortYear, it.place,
                it.maker, it.holding, it.tradition, it.note
            )
        }
        val cards = file.cards.mapValues { (_, list) ->
            list.filter { it.deckId in decks }.map {
                IconographyEntry(it.deckId, it.image, it.variant, it.license, it.sourceUrl)
            }
        }
        return Iconography(decks, cards)
    }

    // Miniaturas de hasta 400 px (~1 MB cada una): un octavo del heap de la app,
    // con un mínimo de 16 MB, guarda las de una ficha y una lectura sin recargar.
    private val cache = object : LruCache<String, Bitmap>(
        maxOf(16 * 1024 * 1024, (Runtime.getRuntime().maxMemory() / 8).toInt())
    ) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** Miniatura desde assets; null si no está empaquetada. Llamar fuera del hilo principal. */
    fun image(context: Context, path: String): Bitmap? {
        cache.get(path)?.let { return it }
        return try {
            context.assets.open("$DIR/$path").use { BitmapFactory.decodeStream(it) }
                ?.also { cache.put(path, it) }
        } catch (_: java.io.IOException) {
            null
        }
    }

    @Serializable
    internal data class SchemeFile(
        val schemaVersion: Int,
        val deckId: String,
        val cards: Map<String, SchemeDto>
    )

    @Serializable
    internal data class SchemeDto(val note: String, val elements: List<SchemeElementDto>, val numeral: String? = null)

    @Serializable
    internal data class SchemeElementDto(val glyph: String, val label: String, val zone: String)

    @Serializable
    internal data class LensFile(
        val schemaVersion: Int,
        val deckId: String,
        val cards: Map<String, LensDto>,
        val motifs: Map<String, String> = emptyMap()
    )

    @Serializable
    internal data class LensDto(
        val overall: LensNoteDto? = null,
        val spots: List<LensSpotDto>,
        val goldenDawn: LensNoteDto? = null,
        val compare: LensCompareDto? = null
    )

    @Serializable
    internal data class LensCompareDto(val deckId: String, val note: String)

    @Serializable
    internal data class LensNoteDto(val text: String, val quote: String, val source: String)

    @Serializable
    internal data class LensSpotDto(
        val x: Float,
        val y: Float,
        val title: String,
        val text: String,
        val quote: String = "",
        val source: String,
        val kind: String? = null,
        val motif: String? = null
    )

    @Serializable
    internal data class IndexFile(
        val schemaVersion: Int,
        val decks: List<DeckDto>,
        val cards: Map<String, List<EntryDto>>
    )

    @Serializable
    internal data class DeckDto(
        val id: String,
        val name: String,
        val date: String,
        val sortYear: Int,
        val place: String,
        val maker: String,
        val holding: String,
        val tradition: String,
        val note: String
    )

    @Serializable
    internal data class EntryDto(
        val deckId: String,
        val image: String? = null,
        val variant: String? = null,
        val license: String,
        val sourceUrl: String? = null
    )
}
