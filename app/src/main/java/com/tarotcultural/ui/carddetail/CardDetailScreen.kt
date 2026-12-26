package com.tarotcultural.ui.carddetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.domain.graph.GraphFilter
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.ui.graph.EvidenceSheet
import com.tarotcultural.ui.graph.FilterBar
import com.tarotcultural.ui.graph.RelationsList
import com.tarotcultural.ui.graph.Viewed
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.ReadingViewModel
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.ArcanMotion
import com.tarotcultural.ui.theme.CardEmblem
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar
import com.tarotcultural.ui.theme.cardFlipIn
import com.tarotcultural.ui.theme.reveal

/**
 * Ficha cultural de una carta, compuesta como una página de catálogo:
 * emblema, nombre, descripción y secciones plegables por dimensión.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardDetailScreen(
    cardId: String,
    viewModel: ReadingViewModel,
    onBack: () -> Unit,
    graph: KnowledgeGraph? = null,
    onExplore: (String) -> Unit = {}
) {
    LaunchedEffect(cardId) { viewModel.loadCardDetail(cardId) }
    var evidence by remember { mutableStateOf<Viewed?>(null) }
    val knowledge = viewModel.cardDetail.collectAsStateWithLifecycle().value
    val catalog = TarotCatalog.byId(cardId)

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar(onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 32.dp)
        ) {
            if (knowledge == null || knowledge.cardId != cardId) {
                Text(
                    if (catalog == null) "Carta desconocida." else "Cargando ficha…",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Arcan.Muted
                )
                return@Column
            }

            // Cabecera
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.cardFlipIn(cardId)) { CardEmblem(cardId, width = 84.dp) }
                Spacer(Modifier.height(20.dp))
                TarotCatalog.subtitle(cardId)?.let {
                    Box(Modifier.reveal(1, cardId)) { Eyebrow(it.replace("·", " · ")) }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    knowledge.canonicalName,
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.reveal(2, cardId)
                )
                if (knowledge.alternativeNames.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        knowledge.alternativeNames.joinToString(" · "),
                        fontFamily = Cormorant,
                        fontStyle = FontStyle.Italic,
                        style = MaterialTheme.typography.titleMedium,
                        color = Arcan.Muted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Box(Modifier.reveal(3, cardId)) { Ornament() }

            Text(
                knowledge.longDescription,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.reveal(4, cardId)
            )

            val symbols = (catalog?.coreSymbols.orEmpty() + knowledge.symbolicKeywords).distinct()
            if (symbols.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Eyebrow("Símbolos")
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    symbols.forEachIndexed { i, symbol ->
                        Box(Modifier.reveal(5 + i, cardId)) { SymbolTag(symbol) }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Column(Modifier.reveal(6, cardId)) {
                Section("Historia cultural", knowledge.historicalContexts, initiallyExpanded = true)
                Section("Tradición pictórica", knowledge.pictorialContexts)
                Section("Ecos literarios y filosóficos", knowledge.literaryContexts)
                Section("Contexto social", knowledge.socialContexts)
                if (knowledge.mythologicalContexts.isNotEmpty()) {
                    Section("Mitología", knowledge.mythologicalContexts)
                }
                if (knowledge.esotericContexts.isNotEmpty()) {
                    Section("Tradición esotérica", knowledge.esotericContexts)
                }
                if (knowledge.classNotes.isNotEmpty()) {
                    Section("Según la academia", knowledge.classNotes, bullets = false)
                }
                if (knowledge.academicSummary.isNotBlank()) {
                    Section("En síntesis", listOf(knowledge.academicSummary), bullets = false)
                }
                if (knowledge.furtherReading.isNotEmpty()) {
                    ReadingSection(knowledge.furtherReading)
                }
                if (graph != null) {
                    GraphSection(graph, "card:$cardId", onShowEvidence = { evidence = it }, onExplore = onExplore)
                }
            }
            // sourceSegments no se muestra: es trazabilidad interna del equipo
            // editorial (de qué fragmento salió cada idea), no contenido para el usuario.
        }
    }
    if (graph != null) {
        evidence?.let { v ->
            EvidenceSheet(graph, v, onDismiss = { evidence = null }) { id ->
                evidence = null
                onExplore(id)
            }
        }
    }
}

/** «Relaciones en la red»: conceptos, símbolos, correspondencias y obras, con filtros. */
@Composable
private fun GraphSection(
    graph: KnowledgeGraph,
    nodeId: String,
    onShowEvidence: (Viewed) -> Unit,
    onExplore: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(GraphFilter.DEFAULT) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, ArcanMotion.enter(360), label = "flecha")
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Arcan.Line))
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Relaciones en la red", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${graph.degree(nodeId)} con fuente · ${graph.degree(nodeId, GraphFilter.WITH_SEED)} con la semilla",
                    style = MaterialTheme.typography.bodySmall,
                    color = Arcan.Faint
                )
            }
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Plegar" else "Desplegar",
                tint = Arcan.Gold,
                modifier = Modifier.rotate(arrow)
            )
        }
        AnimatedVisibility(visible = expanded, enter = ArcanMotion.expand, exit = ArcanMotion.collapse) {
            Column(modifier = Modifier.padding(bottom = 18.dp)) {
                FilterBar(graph, filter) { filter = it }
                RelationsList(graph, nodeId, filter, onShowEvidence, onExplore)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Explorar la red de esta carta ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = Arcan.Gold,
                    modifier = Modifier.clickable { onExplore(nodeId) }.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SymbolTag(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = Arcan.Parchment,
        modifier = Modifier
            .background(Arcan.InkRaised, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    )
}

@Composable
private fun Section(
    title: String,
    items: List<String>,
    initiallyExpanded: Boolean = false,
    bullets: Boolean = true
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val arrow by animateFloatAsState(
        if (expanded) 180f else 0f, ArcanMotion.enter(360), label = "flecha"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Arcan.Line))
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Plegar" else "Desplegar",
                tint = Arcan.Gold,
                modifier = Modifier.rotate(arrow)
            )
        }
        AnimatedVisibility(
            visible = expanded, enter = ArcanMotion.expand, exit = ArcanMotion.collapse
        ) {
            Column(modifier = Modifier.padding(bottom = 18.dp)) {
                if (items.isEmpty()) {
                    Text(
                        "Aún sin contenido para esta sección.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Arcan.Faint
                    )
                }
                items.forEach { item ->
                    Row(modifier = Modifier.padding(bottom = 12.dp)) {
                        if (bullets) {
                            Box(
                                Modifier.padding(top = 10.dp, end = 12.dp).size(5.dp)
                                    .background(Arcan.Gold, RoundedCornerShape(1.dp))
                            )
                        }
                        Text(item, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}


/** «cita <https://…>» → (cita, url); sin enlace → (cita, null). */
internal fun splitReference(reference: String): Pair<String, String?> {
    val match = Regex("""^(.*?)\s*<(https://[^>\s]+)>$""").find(reference.trim())
        ?: return reference.trim() to null
    return match.groupValues[1] to match.groupValues[2]
}

/** Dominio legible para la etiqueta del enlace («es.wikipedia.org»). */
internal fun hostOf(url: String): String =
    url.substringAfter("://").substringBefore("/").removePrefix("www.")

@Composable
private fun ReadingSection(references: List<String>) {
    var expanded by remember { mutableStateOf(false) }
    val arrow by animateFloatAsState(
        if (expanded) 180f else 0f, ArcanMotion.enter(360), label = "flecha"
    )
    val uriHandler = LocalUriHandler.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Arcan.Line))
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Para saber más",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Plegar" else "Desplegar",
                tint = Arcan.Gold,
                modifier = Modifier.rotate(arrow)
            )
        }
        AnimatedVisibility(
            visible = expanded, enter = ArcanMotion.expand, exit = ArcanMotion.collapse
        ) {
            Column(modifier = Modifier.padding(bottom = 18.dp)) {
                references.forEach { reference ->
                    val (citation, url) = splitReference(reference)
                    val rowModifier = if (url != null) {
                        Modifier.clickable { runCatching { uriHandler.openUri(url) } }
                    } else {
                        Modifier
                    }
                    Column(modifier = rowModifier.fillMaxWidth().padding(bottom = 14.dp)) {
                        Text(citation, style = MaterialTheme.typography.bodyMedium)
                        if (url != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${hostOf(url)}  ↗",
                                style = MaterialTheme.typography.labelLarge,
                                color = Arcan.Gold
                            )
                        }
                    }
                }
            }
        }
    }
}
