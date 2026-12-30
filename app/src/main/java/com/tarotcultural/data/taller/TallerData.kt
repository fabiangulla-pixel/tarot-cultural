package com.tarotcultural.data.taller

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.tarotcultural.domain.taller.CardDesign
import com.tarotcultural.domain.taller.Piece
import com.tarotcultural.domain.taller.PieceCatalog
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
    private const val SCHEMA_VERSION = 1

    fun load(context: Context): PieceCatalog = try {
        build(context.assets.open("$DIR/piezas.json").bufferedReader().use { it.readText() }) { Log.w(TAG, it) }
    } catch (e: IOException) {
        Log.w(TAG, "sin piezas", e)
        PieceCatalog("", emptyList())
    }

    fun build(text: String, warn: (String) -> Unit = {}): PieceCatalog {
        val file = try {
            json.decodeFromString<FileDto>(text)
        } catch (e: IllegalArgumentException) {
            warn("piezas ilegibles: ${e.message}")
            return PieceCatalog("", emptyList())
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("piezas con esquema ${file.schemaVersion}: se ignoran")
            return PieceCatalog("", emptyList())
        }
        return PieceCatalog(
            file.source,
            file.pieces.mapNotNull { p ->
                val kind = PieceKind.entries.firstOrNull { it.id == p.kind }
                if (kind == null) { warn("pieza ${p.id}: clase ${p.kind} desconocida"); return@mapNotNull null }
                Piece(p.id, p.name, kind, p.card, p.motifs, p.scale, p.width, p.height)
            }
        )
    }

    /** Todas las imágenes (unos 25 MB en memoria): se cargan solo al abrir el taller. */
    fun images(context: Context, catalog: PieceCatalog): Map<String, Bitmap> =
        (catalog.pieces.map { it.id } + PAPER).mapNotNull { id ->
            try {
                context.assets.open("$DIR/$id.webp").use { BitmapFactory.decodeStream(it) }?.let { id to it }
            } catch (e: IOException) {
                Log.w(TAG, "falta la imagen de $id", e)
                null
            }
        }.toMap()

    @Serializable
    internal data class FileDto(val schemaVersion: Int, val source: String, val pieces: List<PieceDto>)

    @Serializable
    internal data class PieceDto(
        val id: String, val name: String, val kind: String, val card: String,
        val motifs: List<String>, val scale: Float, val width: Int, val height: Int
    )
}

/** Las cartas de la persona: un archivo por carta, solo en el teléfono. */
class DesignStore(private val dir: File) {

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
    fun save(design: CardDesign): Boolean = try {
        dir.mkdirs()
        val temp = File(dir, "${design.id}.tmp")
        temp.writeText(encode(design))
        val target = File(dir, "${design.id}.json")
        temp.renameTo(target) || (target.delete() && temp.renameTo(target))
    } catch (e: IOException) {
        Log.w(TAG, "no se pudo guardar", e)
        false
    }

    fun delete(id: String) { File(dir, "$id.json").delete() }

    companion object {
        fun encode(d: CardDesign): String = json.encodeToString(
            DesignDto(d.id, d.number, d.title, d.pieces.map { PlacedDto(it.pieceId, it.cx, it.cy, it.width, it.rotation, it.flipped, it.placedByHand) })
        )

        fun decode(text: String): CardDesign = json.decodeFromString<DesignDto>(text).let { d ->
            CardDesign(d.id, d.number, d.title, d.pieces.map { PlacedPiece(it.piece, it.cx, it.cy, it.width, it.rotation, it.flipped, it.byHand) })
        }
    }

    @Serializable
    private data class DesignDto(val id: String, val number: Int? = null, val title: String = "", val pieces: List<PlacedDto> = emptyList())

    @Serializable
    private data class PlacedDto(
        val piece: String, val cx: Float, val cy: Float, val width: Float,
        val rotation: Float = 0f, val flipped: Boolean = false, val byHand: Boolean = false
    )
}
