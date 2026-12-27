package com.tarotcultural.data.jung

import android.content.Context
import com.tarotcultural.domain.jung.Archetype
import com.tarotcultural.domain.jung.JungEssay
import com.tarotcultural.domain.jung.JungLayer
import com.tarotcultural.domain.jung.JungReading
import com.tarotcultural.domain.jung.JungSection
import com.tarotcultural.domain.jung.Reference
import com.tarotcultural.domain.jung.SuitFunction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Lee assets/jung.json, generado por corpus_pipeline/jung/construir.py. Si falta
 * o no se entiende, la ficha simplemente no muestra el capítulo.
 */
object JungLoader {
    const val FILE = "jung.json"
    private const val SCHEMA_VERSION = 2
    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context, warn: (String) -> Unit = {}): JungLayer = try {
        build(context.assets.open(FILE).bufferedReader().use { it.readText() }, warn)
    } catch (e: java.io.IOException) {
        warn("sin capa junguiana: ${e.message}")
        JungLayer.EMPTY
    }

    fun build(text: String, warn: (String) -> Unit = {}): JungLayer {
        val file = try {
            json.decodeFromString<FileDto>(text)
        } catch (e: kotlinx.serialization.SerializationException) {
            warn("capa junguiana ilegible: ${e.message}")
            return JungLayer.EMPTY
        } catch (e: IllegalArgumentException) {
            warn("capa junguiana ilegible: ${e.message}")
            return JungLayer.EMPTY
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("capa junguiana con esquema ${file.schemaVersion}: se ignora")
            return JungLayer.EMPTY
        }
        val archetypes = file.archetypes.mapValues { (id, a) -> Archetype(id, a.name, a.definition, a.source) }
        val cards = file.cards.mapValues { (cardId, c) ->
            JungReading(
                archetypes = c.archetypes.mapNotNull { id ->
                    archetypes[id] ?: run { warn("$cardId: arquetipo «$id» desconocido"); null }
                },
                text = c.text,
                sections = c.sections.map { it.toDomain() },
                type = c.type
            )
        }
        val suits = file.suits.mapValues { (_, s) -> SuitFunction(s.function, s.text, s.note) }
        val essays = file.essays.map { e -> JungEssay(e.id, e.title, e.lead, e.sections.map { it.toDomain() }) }
        return JungLayer(
            intro = file.intro,
            bibliography = file.bibliography.map { Reference(it.reference, it.note) },
            archetypes = archetypes,
            cards = cards,
            suits = suits,
            essays = essays
        )
    }

    private fun SectionDto.toDomain() = JungSection(title, text, cards)

    @Serializable
    internal data class FileDto(
        val schemaVersion: Int,
        val intro: List<String>,
        val bibliography: List<ReferenceDto> = emptyList(),
        val archetypes: Map<String, ArchetypeDto>,
        val cards: Map<String, CardDto>,
        val suits: Map<String, SuitDto>,
        val essays: List<EssayDto> = emptyList()
    )

    @Serializable
    internal data class ArchetypeDto(val name: String, val definition: String, val source: String)

    @Serializable
    internal data class CardDto(
        val archetypes: List<String>,
        val text: String,
        val sections: List<SectionDto> = emptyList(),
        val type: String? = null
    )

    @Serializable
    internal data class SectionDto(val title: String, val text: String, val cards: List<String> = emptyList())

    @Serializable
    internal data class SuitDto(val function: String, val text: String, val note: String)

    @Serializable
    internal data class EssayDto(val id: String, val title: String, val lead: List<String> = emptyList(), val sections: List<SectionDto>)

    @Serializable
    internal data class ReferenceDto(val reference: String, val note: String)
}
