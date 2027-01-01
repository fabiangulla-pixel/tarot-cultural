package com.tarotcultural.data.tiradas

import android.content.Context
import android.util.Log
import com.tarotcultural.domain.cabala.CabalaEssay
import com.tarotcultural.domain.cabala.CabalaSection
import com.tarotcultural.domain.tiradas.Spread
import com.tarotcultural.domain.tiradas.SpreadPosition
import com.tarotcultural.domain.tiradas.TiradasLayer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Lee assets/tiradas.json, generado por corpus_pipeline/tiradas/construir.py. */
object TiradasLoader {
    const val FILE = "tiradas.json"
    private const val SCHEMA_VERSION = 1
    private const val TAG = "TiradasLoader"
    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): TiradasLayer = try {
        build(context.assets.open(FILE).bufferedReader().use { it.readText() }) { Log.w(TAG, it) }
    } catch (e: java.io.IOException) {
        Log.w(TAG, "sin $FILE", e)
        TiradasLayer.EMPTY
    }

    fun build(text: String, warn: (String) -> Unit = {}): TiradasLayer {
        // SerializationException es una IllegalArgumentException.
        val file = try {
            json.decodeFromString<FileDto>(text)
        } catch (e: IllegalArgumentException) {
            warn("tiradas ilegibles: ${e.message}")
            return TiradasLayer.EMPTY
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("tiradas con esquema ${file.schemaVersion}: se ignoran")
            return TiradasLayer.EMPTY
        }
        return TiradasLayer(
            intro = file.intro,
            spreads = file.spreads.map { s ->
                Spread(
                    s.id, s.name, s.short, s.source, s.text, s.story, s.height,
                    s.positions.map { SpreadPosition(it.name, it.text, it.example, it.x, it.y, it.crossing) }
                )
            },
            essays = file.essays.map { e -> CabalaEssay(e.id, e.title, e.sections.map { CabalaSection(it.title, it.text, it.cards) }) },
            bibliography = file.bibliography.map { it.reference to it.note }
        )
    }

    @Serializable
    internal data class FileDto(
        val schemaVersion: Int,
        val intro: List<String> = emptyList(),
        val spreads: List<SpreadDto> = emptyList(),
        val essays: List<EssayDto> = emptyList(),
        val bibliography: List<ReferenceDto> = emptyList()
    )

    @Serializable
    internal data class SpreadDto(
        val id: String, val name: String, val short: String, val source: String, val text: List<String>,
        val story: String, val height: Float, val positions: List<PositionDto>
    )

    @Serializable
    internal data class PositionDto(
        val name: String, val text: String, val example: String, val x: Float, val y: Float, val crossing: Boolean = false
    )

    @Serializable
    internal data class SectionDto(val title: String, val text: String, val cards: List<String> = emptyList())

    @Serializable
    internal data class EssayDto(val id: String, val title: String, val sections: List<SectionDto>)

    @Serializable
    internal data class ReferenceDto(val reference: String, val note: String)
}
