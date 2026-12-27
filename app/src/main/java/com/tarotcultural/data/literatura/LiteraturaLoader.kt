package com.tarotcultural.data.literatura

import android.content.Context
import com.tarotcultural.domain.literatura.Appearance
import com.tarotcultural.domain.literatura.LiteraturaLayer
import com.tarotcultural.domain.literatura.Scope
import com.tarotcultural.domain.literatura.Work
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Lee assets/literatura.json, generado por corpus_pipeline/literatura/construir.py.
 * Si falta o no se entiende, la ficha muestra solo las menciones breves de siempre.
 */
object LiteraturaLoader {
    const val FILE = "literatura.json"
    private const val SCHEMA_VERSION = 1
    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context, warn: (String) -> Unit = {}): LiteraturaLayer = try {
        build(context.assets.open(FILE).bufferedReader().use { it.readText() }, warn)
    } catch (e: java.io.IOException) {
        warn("sin capa literaria: ${e.message}")
        LiteraturaLayer.EMPTY
    }

    fun build(text: String, warn: (String) -> Unit = {}): LiteraturaLayer {
        val file = try {
            json.decodeFromString<FileDto>(text)
        } catch (e: kotlinx.serialization.SerializationException) {
            warn("capa literaria ilegible: ${e.message}")
            return LiteraturaLayer.EMPTY
        } catch (e: IllegalArgumentException) {
            warn("capa literaria ilegible: ${e.message}")
            return LiteraturaLayer.EMPTY
        }
        if (file.schemaVersion != SCHEMA_VERSION) {
            warn("capa literaria con esquema ${file.schemaVersion}: se ignora")
            return LiteraturaLayer.EMPTY
        }
        val works = file.works.mapNotNull { (id, w) ->
            val scope = when (w.scope) {
                "literatura" -> Scope.LITERATURE
                "filosofia" -> Scope.PHILOSOPHY
                "popular" -> Scope.POPULAR
                else -> { warn("$id: ámbito «${w.scope}» desconocido"); return@mapNotNull null }
            }
            id to Work(id, w.title, w.author, w.year, w.kind, scope, w.source, w.scene)
        }.toMap()
        val byCard = file.cards.mapValues { (cardId, list) ->
            list.mapNotNull { a ->
                works[a.work]?.let { Appearance(it, a.role) }
                    ?: run { warn("$cardId: obra «${a.work}» desconocida"); null }
            }
        }
        return LiteraturaLayer(byCard)
    }

    @Serializable
    internal data class FileDto(
        val schemaVersion: Int,
        val works: Map<String, WorkDto>,
        val cards: Map<String, List<AppearanceDto>>
    )

    @Serializable
    internal data class WorkDto(
        val title: String,
        val author: String,
        val year: String,
        val kind: String,
        val scope: String,
        val source: String,
        val scene: String
    )

    @Serializable
    internal data class AppearanceDto(val work: String, val role: String)
}
