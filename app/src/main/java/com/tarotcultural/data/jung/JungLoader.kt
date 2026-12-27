package com.tarotcultural.data.jung

import android.content.Context
import com.tarotcultural.domain.jung.Archetype
import com.tarotcultural.domain.jung.JungLayer
import com.tarotcultural.domain.jung.JungReading
import com.tarotcultural.domain.jung.SuitFunction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Lee assets/jung.json. Si falta o no se entiende, la ficha simplemente no muestra el capítulo. */
object JungLoader {
    const val FILE = "jung.json"
    private const val SCHEMA_VERSION = 1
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
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("capa junguiana con esquema ${file.schemaVersion}: se ignora")
            return JungLayer.EMPTY
        }
        val archetypes = file.archetypes.mapValues { (id, a) -> Archetype(id, a.name, a.definition, a.source) }
        val cards = file.cards.mapValues { (cardId, c) ->
            JungReading(
                c.archetypes.mapNotNull { id ->
                    archetypes[id] ?: run { warn("$cardId: arquetipo «$id» desconocido"); null }
                },
                c.text
            )
        }
        val suits = file.suits.mapValues { (_, s) -> SuitFunction(s.function, s.text, s.note) }
        return JungLayer(file.intro, file.references, archetypes, cards, suits)
    }

    @Serializable
    internal data class FileDto(
        val schemaVersion: Int,
        val intro: List<String>,
        val references: List<String>,
        val archetypes: Map<String, ArchetypeDto>,
        val cards: Map<String, CardDto>,
        val suits: Map<String, SuitDto>
    )

    @Serializable
    internal data class ArchetypeDto(val name: String, val definition: String, val source: String)

    @Serializable
    internal data class CardDto(val archetypes: List<String>, val text: String)

    @Serializable
    internal data class SuitDto(val function: String, val text: String, val note: String)
}
