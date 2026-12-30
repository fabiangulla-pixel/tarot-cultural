package com.tarotcultural.data.egipto

import android.content.Context
import android.util.Log
import com.tarotcultural.domain.cabala.CabalaEssay
import com.tarotcultural.domain.cabala.CabalaSection
import com.tarotcultural.domain.egipto.EgiptoLayer
import com.tarotcultural.domain.egipto.EgyptReading
import com.tarotcultural.domain.egipto.God
import com.tarotcultural.domain.egipto.ThothCard
import com.tarotcultural.domain.egipto.Voice
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Lee assets/egipto.json, generado por corpus_pipeline/egipto/construir.py. Si falta
 * o no se entiende, la ficha no muestra el capítulo.
 */
object EgiptoLoader {
    const val FILE = "egipto.json"
    private const val SCHEMA_VERSION = 1
    private const val TAG = "EgiptoLoader"
    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): EgiptoLayer = try {
        build(context.assets.open(FILE).bufferedReader().use { it.readText() }) { Log.w(TAG, it) }
    } catch (e: java.io.IOException) {
        Log.w(TAG, "sin $FILE", e)
        EgiptoLayer.EMPTY
    }

    fun build(text: String, warn: (String) -> Unit = {}): EgiptoLayer {
        // SerializationException es una IllegalArgumentException.
        val file = try {
            json.decodeFromString<FileDto>(text)
        } catch (e: IllegalArgumentException) {
            warn("capítulo de Egipto ilegible: ${e.message}")
            return EgiptoLayer.EMPTY
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("Egipto con esquema ${file.schemaVersion}: se ignora")
            return EgiptoLayer.EMPTY
        }
        return EgiptoLayer(
            intro = file.intro,
            gods = file.gods.map {
                God(it.id, it.name, it.also, it.role, it.piece, it.text, it.recognizeTitle, it.recognize, it.source, it.cards)
            },
            cards = file.cards.mapValues { (_, c) ->
                EgyptReading(
                    c.thoth?.let { ThothCard(it.name, it.text, it.gods) },
                    c.voices.map { Voice(it.title, it.text, it.source, it.gods) }
                )
            },
            essays = file.essays.map { it.toDomain() },
            thoth = file.thoth.map { it.toDomain() },
            bibliography = file.bibliography.map { it.reference to it.note }
        )
    }

    private fun EssayDto.toDomain() = CabalaEssay(id, title, sections.map { CabalaSection(it.title, it.text, it.cards) })

    @Serializable
    internal data class FileDto(
        val schemaVersion: Int,
        val intro: List<String> = emptyList(),
        val gods: List<GodDto> = emptyList(),
        val cards: Map<String, CardDto> = emptyMap(),
        val essays: List<EssayDto> = emptyList(),
        val thoth: List<EssayDto> = emptyList(),
        val bibliography: List<ReferenceDto> = emptyList()
    )

    @Serializable
    internal data class GodDto(
        val id: String, val name: String, val also: String? = null, val role: String, val piece: String? = null,
        val text: String, val recognizeTitle: String, val recognize: String, val source: String, val cards: List<String>
    )

    @Serializable
    internal data class CardDto(val thoth: ThothDto? = null, val voices: List<VoiceDto> = emptyList())

    @Serializable
    internal data class ThothDto(val name: String, val text: String, val gods: List<String>)

    @Serializable
    internal data class VoiceDto(val title: String, val text: String, val source: String, val gods: List<String>)

    @Serializable
    internal data class SectionDto(val title: String, val text: String, val cards: List<String> = emptyList())

    @Serializable
    internal data class EssayDto(val id: String, val title: String, val sections: List<SectionDto>)

    @Serializable
    internal data class ReferenceDto(val reference: String, val note: String)
}
