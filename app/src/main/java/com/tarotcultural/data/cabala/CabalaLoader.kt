package com.tarotcultural.data.cabala

import android.content.Context
import android.util.Log
import com.tarotcultural.domain.cabala.CabalaEssay
import com.tarotcultural.domain.cabala.CabalaFact
import com.tarotcultural.domain.cabala.CabalaLayer
import com.tarotcultural.domain.cabala.CabalaReading
import com.tarotcultural.domain.cabala.CabalaSection
import com.tarotcultural.domain.cabala.HebrewLetter
import com.tarotcultural.domain.cabala.Sefira
import com.tarotcultural.domain.cabala.TreePath
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Lee assets/cabala.json, generado por corpus_pipeline/cabala/construir.py. Si falta
 * o no se entiende, la ficha no muestra el capítulo.
 */
object CabalaLoader {
    const val FILE = "cabala.json"
    private const val SCHEMA_VERSION = 1
    private const val TAG = "CabalaLoader"
    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): CabalaLayer = try {
        build(context.assets.open(FILE).bufferedReader().use { it.readText() }) { Log.w(TAG, it) }
    } catch (e: java.io.IOException) {
        Log.w(TAG, "sin $FILE", e)
        CabalaLayer.EMPTY
    }

    fun build(text: String, warn: (String) -> Unit = {}): CabalaLayer {
        // SerializationException es una IllegalArgumentException.
        val file = try {
            json.decodeFromString<FileDto>(text)
        } catch (e: IllegalArgumentException) {
            warn("capítulo de cábala ilegible: ${e.message}")
            return CabalaLayer.EMPTY
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("cábala con esquema ${file.schemaVersion}: se ignora")
            return CabalaLayer.EMPTY
        }
        return CabalaLayer(
            intro = file.intro,
            sefirot = file.sefirot.map { s ->
                Sefira(
                    s.id, s.number, s.name, s.hebrew, s.meaning, s.pillar, s.column, s.planet,
                    s.sections.map { it.toDomain() }, s.cards
                )
            },
            letters = file.letters.map {
                HebrewLetter(
                    it.id, it.name, it.hebrew, it.value, it.meaning, it.kind, it.yetzira, it.text, it.leviGloss,
                    it.leviPage, it.leviCard, it.goldenDawnCard, it.goldenDawnAstro, it.path
                )
            },
            paths = file.paths.map { TreePath(it.number, it.from, it.to, it.letter, it.card, it.intelligence) },
            cards = file.cards.mapValues { (_, c) ->
                CabalaReading(c.focus, c.facts.map { CabalaFact(it.label, it.value, it.node) }, c.sections.map { it.toDomain() })
            },
            essays = file.essays.map { e -> CabalaEssay(e.id, e.title, e.sections.map { it.toDomain() }) },
            bibliography = file.bibliography.map { it.reference to it.note }
        )
    }

    private fun SectionDto.toDomain() = CabalaSection(title, text, cards)

    @Serializable
    internal data class FileDto(
        val schemaVersion: Int,
        val intro: List<String>,
        val sefirot: List<SefiraDto>,
        val letters: List<LetterDto>,
        val paths: List<PathDto>,
        val cards: Map<String, CardDto>,
        val essays: List<EssayDto>,
        val bibliography: List<ReferenceDto>
    )

    @Serializable
    internal data class SefiraDto(
        val id: String, val number: Int, val name: String, val hebrew: String, val meaning: String,
        val pillar: String, val column: Int, val planet: String? = null,
        val sections: List<SectionDto>, val cards: List<String>
    )

    @Serializable
    internal data class LetterDto(
        val id: String, val name: String, val hebrew: String, val value: Int, val meaning: String,
        val kind: String, val yetzira: String, val text: String, val leviGloss: String, val leviPage: Int,
        val leviCard: String, val goldenDawnCard: String, val goldenDawnAstro: String, val path: Int
    )

    @Serializable
    internal data class PathDto(
        val number: Int, val from: String, val to: String, val letter: String, val card: String,
        val intelligence: String? = null
    )

    @Serializable
    internal data class CardDto(val focus: String, val facts: List<FactDto>, val sections: List<SectionDto>)

    @Serializable
    internal data class FactDto(val label: String, val value: String, val node: String)

    @Serializable
    internal data class SectionDto(val title: String, val text: String, val cards: List<String> = emptyList())

    @Serializable
    internal data class EssayDto(val id: String, val title: String, val sections: List<SectionDto>)

    @Serializable
    internal data class ReferenceDto(val reference: String, val note: String)
}
