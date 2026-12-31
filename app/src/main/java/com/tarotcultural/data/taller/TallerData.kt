package com.tarotcultural.data.taller

import java.nio.file.Files
import java.nio.file.StandardCopyOption
import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import com.tarotcultural.domain.taller.Backdrop
import com.tarotcultural.domain.taller.CardDesign
import com.tarotcultural.domain.taller.Piece
import com.tarotcultural.domain.taller.PieceCatalog
import com.tarotcultural.domain.taller.PieceCollection
import com.tarotcultural.domain.taller.PieceKind
import com.tarotcultural.domain.taller.PlacedPiece
import java.io.File
import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val TAG = "Taller"
private val json = Json { ignoreUnknownKeys = true }

/** Piezas del taller: assets/taller, generado por corpus_pipeline/taller/recortar.py. */
object PieceLoader {
    const val DIR = "taller"
    const val PAPER = "papel"
    private val EMPTY = PieceCatalog(emptyList(), emptyList())
    private const val SCHEMA_VERSION = 2

    fun load(context: Context): PieceCatalog = try {
        val main = build(context.assets.open("$DIR/piezas.json").bufferedReader().use { it.readText() }) { Log.w(TAG, it) }
        val legacy = context.assets.open("$DIR/dodal.json").bufferedReader().use { it.readText() }
        withLegacy(main, legacy)
    } catch (e: IOException) {
        Log.w(TAG, "sin piezas", e)
        EMPTY
    }

    /** Los recortes de Dodal siguen disponibles para las cartas antiguas, fuera de la bandeja. */
    fun withLegacy(main: PieceCatalog, text: String): PieceCatalog {
        val old = build(text)
        return main.copy(collections = main.collections + old.collections, legacy = old.pieces)
    }

    fun build(text: String, warn: (String) -> Unit = {}): PieceCatalog {
        val file = try {
            json.decodeFromString<FileDto>(text)
        } catch (e: IllegalArgumentException) {
            warn("piezas ilegibles: ${e.message}")
            return EMPTY
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("piezas con esquema ${file.schemaVersion}: se ignoran")
            return EMPTY
        }
        return PieceCatalog(
            file.collections.map { PieceCollection(it.id, it.name, it.source) },
            file.pieces.mapNotNull { p ->
                val kind = PieceKind.entries.firstOrNull { it.id == p.kind }
                if (kind == null) { warn("pieza ${p.id}: clase ${p.kind} desconocida"); return@mapNotNull null }
                Piece(p.id, p.name, kind, p.collection, p.origin, p.card, p.nodes, p.scale, p.width, p.height)
            }
        )
    }

    @Serializable
    internal data class FileDto(val schemaVersion: Int, val collections: List<CollectionDto> = emptyList(), val pieces: List<PieceDto> = emptyList())

    @Serializable
    internal data class CollectionDto(val id: String, val name: String, val source: String)

    @Serializable
    internal data class PieceDto(
        val id: String, val name: String, val kind: String, val collection: String, val origin: String,
        val card: String? = null, val nodes: List<String>, val scale: Float, val width: Int, val height: Int
    )
}

/**
 * Las imágenes de las piezas, leídas cuando hacen falta. La bandeja usa miniaturas y
 * la carta el tamaño completo; lo que lleva rato sin usarse sale de la memoria.
 */
class PieceImages(private val assets: AssetManager) {
    private val full = cache(FULL_KB)
    private val thumbs = cache(THUMBS_KB)

    fun full(id: String): Bitmap? = read(full, id, 1)
    fun thumb(id: String): Bitmap? = read(thumbs, id, 3)

    private fun read(cache: LruCache<String, Bitmap>, id: String, sample: Int): Bitmap? = cache.get(id) ?: try {
        assets.open("${PieceLoader.DIR}/$id.webp")
            .use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?.also { cache.put(id, it) }
    } catch (e: IOException) {
        Log.w(TAG, "falta la imagen de $id", e)
        null
    }

    private fun cache(maxKb: Int) = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    private companion object {
        const val FULL_KB = 40 * 1024
        const val THUMBS_KB = 10 * 1024
    }
}

/** Las cartas de la persona: un archivo por carta, solo en el teléfono. */
class DesignStore(private val dir: File) {

    @Synchronized
    fun all(): List<CardDesign> =
        dir.listFiles { f -> f.extension == "json" }.orEmpty()
            .sortedByDescending { it.name }
            .mapNotNull { file ->
                try {
                    decode(file.readText())
                } catch (e: IllegalArgumentException) {
                    Log.w(TAG, "carta ilegible: ${file.name}", e)
                    null
                } catch (e: IOException) {
                    Log.w(TAG, "no se pudo leer ${file.name}", e)
                    null
                }
            }

    /** Escribe en un archivo aparte y lo renombra: un corte a la mitad no daña la carta guardada. */
    @Synchronized
    fun save(design: CardDesign): Boolean = try {
        dir.mkdirs()
        val temp = File(dir, "${design.id}.tmp")
        temp.writeText(encode(design))
        val target = File(dir, "${design.id}.json")
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        true
    } catch (e: IOException) {
        Log.w(TAG, "no se pudo guardar", e)
        false
    }

    @Synchronized
    fun delete(id: String): Boolean = File(dir, "$id.json").delete()

    companion object {
        fun encode(d: CardDesign): String = json.encodeToString(
            DesignDto(d.id, d.number, d.title, d.pieces.map { PlacedDto(it.pieceId, it.cx, it.cy, it.width, it.rotation, it.flipped, it.placedByHand) }, d.backdrop.id)
        )

        fun decode(text: String): CardDesign = json.decodeFromString<DesignDto>(text).let { d ->
            CardDesign(d.id, d.number, d.title, d.pieces.map { PlacedPiece(it.piece, it.cx, it.cy, it.width, it.rotation, it.flipped, it.byHand) },
                Backdrop.entries.firstOrNull { it.id == d.backdrop } ?: Backdrop.PAPER)
        }
    }

    @Serializable
    private data class DesignDto(
        val id: String, val number: Int? = null, val title: String = "",
        val pieces: List<PlacedDto> = emptyList(), val backdrop: String = "papel"
    )

    @Serializable
    private data class PlacedDto(
        val piece: String, val cx: Float, val cy: Float, val width: Float,
        val rotation: Float = 0f, val flipped: Boolean = false, val byHand: Boolean = false
    )
}
