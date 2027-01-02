package com.tarotcultural.ui.carddetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.domain.graph.GraphFilter
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.domain.iconography.Iconography
import com.tarotcultural.ui.cabala.CabalaContent
import com.tarotcultural.ui.cabala.LocalCabala
import com.tarotcultural.ui.egipto.EgiptoContent
import com.tarotcultural.ui.egipto.LocalEgipto
import com.tarotcultural.ui.jung.JungContent
import com.tarotcultural.ui.jung.LocalJung
import com.tarotcultural.ui.literatura.AppearancesContent
import com.tarotcultural.ui.literatura.LocalLiteratura
import com.tarotcultural.ui.jung.hasContent
import com.tarotcultural.ui.iconography.TimelineItem
import com.tarotcultural.ui.iconography.CenturiesBand
import com.tarotcultural.ui.iconography.PlateHero
import com.tarotcultural.ui.iconography.SymbolLensOverlay
import com.tarotcultural.ui.iconography.TimelineSheet
import com.tarotcultural.ui.graph.EvidenceSheet
import com.tarotcultural.ui.graph.FilterBar
import com.tarotcultural.ui.graph.KindredCards
import com.tarotcultural.ui.graph.NetworkPanel
import com.tarotcultural.ui.graph.RelationsList
import com.tarotcultural.ui.graph.Viewed
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.ReadingViewModel
import com.tarotcultural.domain.store.PremiumFeature
import com.tarotcultural.domain.store.TimelineSample
import com.tarotcultural.ui.store.LocalStoreState
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.ArcanMotion
import com.tarotcultural.ui.theme.CardEmblem
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar
import com.tarotcultural.ui.theme.cardFlipIn
import com.tarotcultural.ui.theme.reveal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Ficha cultural de una carta, compuesta como una página de catálogo:
 * emblema, nombre, descripción y secciones plegables por dimensión.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun CardDetailScreen(
    cardId: String,
    viewModel: ReadingViewModel,
    onBack: () -> Unit,
    graph: KnowledgeGraph? = null,
    iconography: Iconography? = null,
    onExplore: (String) -> Unit = {},
    onOpenJung: () -> Unit = {},
    onOpenTree: (String) -> Unit = {},
    onOpenGod: (String?) -> Unit = {},
    onUnlock: (PremiumFeature) -> Unit = {}
) {
    LaunchedEffect(cardId) { viewModel.loadCardDetail(cardId) }
    var evidence by remember { mutableStateOf<Viewed?>(null) }
    var version by remember { mutableStateOf<TimelineItem?>(null) }
    var lensOpen by rememberSaveable(cardId) { mutableStateOf(false) }
    val lensVersion = remember(iconography, cardId) { iconography?.lensVersion(cardId) }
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
                    color = Arcan.InkSoft
                )
                return@Column
            }

            val timeline = remember(iconography, cardId) { iconography?.timeline(cardId).orEmpty() }
            var plate by rememberSaveable(cardId, timeline.size) {
                mutableIntStateOf(Iconography.preferredIndex(timeline).coerceAtLeast(0))
            }

            val unlocked = LocalStoreState.current.unlocked
            val isOpen: (Int) -> Boolean = remember(unlocked, timeline, cardId) {
                val sample = TimelineSample.openStops(cardId, timeline.size, Iconography.preferredIndex(timeline));
                { i -> unlocked || i in sample }
            }

            // Cabecera: la carta real si hay imágenes; si no, el emblema.
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (timeline.any { it.second.image != null }) {
                    Box(Modifier.cardFlipIn(cardId)) {
                        PlateHero(
                            cardId, knowledge.canonicalName, timeline, plate, onSelect = { plate = it },
                            onOpenLens = lensVersion?.let { { lensOpen = true } },
                            lensDeckName = lensVersion?.first?.name,
                            isOpen = isOpen
                        )
                    }
                } else {
                    Box(Modifier.cardFlipIn(cardId)) { CardEmblem(cardId, width = 84.dp) }
                }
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
                        color = Arcan.InkSoft,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (timeline.size >= 2) {
                Spacer(Modifier.height(24.dp))
                CenturiesBand(
                    timeline, plate, onSelect = { plate = it }, onOpenDetails = { version = it },
                    modifier = Modifier.reveal(3, cardId),
                    isOpen = isOpen, onUnlock = { onUnlock(PremiumFeature.TIMELINE) }
                )
                Spacer(Modifier.height(24.dp))
            } else {
                Box(Modifier.reveal(3, cardId)) { Ornament() }
            }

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


            // Capítulos: un índice que abre y lleva a cada sección, en vez de
            // una pared de títulos plegados que obliga a adivinar dónde está qué.
            val jung = LocalJung.current
            val cabala = LocalCabala.current
            val egipto = LocalEgipto.current
            val letters = LocalLiteratura.current?.letters(cardId).orEmpty()
            val popular = LocalLiteratura.current?.popular(cardId).orEmpty()
            val chapters = buildList {
                add("Historia cultural" to knowledge.historicalContexts)
                add("Tradición pictórica" to knowledge.pictorialContexts)
                add(LETRAS to knowledge.literaryContexts)
                if (popular.isNotEmpty()) add(POP to emptyList())
                add("Contexto social" to knowledge.socialContexts)
                if (knowledge.mythologicalContexts.isNotEmpty()) add("Mitología" to knowledge.mythologicalContexts)
                if (knowledge.esotericContexts.isNotEmpty()) add("Tradición esotérica" to knowledge.esotericContexts)
                if (cabala?.reading(cardId) != null) add(CABALA to emptyList())
                if (egipto?.reading(cardId) != null) add(EGIPTO to emptyList())
                if (knowledge.classNotes.isNotEmpty()) add("Según la academia" to knowledge.classNotes)
                if (jung?.hasContent(cardId) == true) add(JUNG to emptyList())
                if (knowledge.academicSummary.isNotBlank()) add("En síntesis" to listOf(knowledge.academicSummary))
            }
            val open = remember(cardId) { mutableStateMapOf("Historia cultural" to true) }
            val requesters = remember(cardId) { chapters.associate { it.first to BringIntoViewRequester() } }
            val scope = rememberCoroutineScope()

            Spacer(Modifier.height(28.dp))
            Eyebrow("Capítulos")
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (graph != null) {
                    ChapterChip("La red · ${graph.degree("card:$cardId")}", selected = false) {
                        onExplore("card:$cardId")
                    }
                }
                chapters.forEach { (title, _) ->
                    ChapterChip(title, selected = open[title] == true) {
                        open[title] = true
                        scope.launch {
                            delay(60) // que la sección alcance a abrirse antes de llevarla a la vista
                            requesters[title]?.bringIntoView()
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Column(Modifier.reveal(6, cardId)) {
                chapters.forEach { (title, items) ->
                    Section(
                        title, items,
                        expanded = open[title] == true,
                        onToggle = { open[title] = open[title] != true },
                        bullets = title != "Según la academia" && title != "En síntesis",
                        modifier = Modifier.bringIntoViewRequester(requesters.getValue(title)),
                        content = when {
                            title == CABALA && cabala != null -> {
                                { CabalaContent(cabala, cardId, onOpenTree, onExplore) }
                            }
                            title == EGIPTO && egipto != null -> {
                                { EgiptoContent(egipto, cardId, onOpenGod) }
                            }
                            title == JUNG && jung != null -> {
                                { JungContent(jung, cardId, onOpenJung) }
                            }
                            title == LETRAS && letters.isNotEmpty() -> {
                                { AppearancesContent(letters, items) }
                            }
                            title == POP -> {
                                { AppearancesContent(popular) }
                            }
                            else -> null
                        }
                    )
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
    if (lensOpen && lensVersion != null && iconography != null) {
        Box(Modifier.fillMaxSize()) {
            SymbolLensOverlay(cardId, lensVersion.first.id, iconography, onDismiss = { lensOpen = false })
        }
    }
    version?.let { v ->
        val conLupa = lensVersion != null && v.first.id == lensVersion.first.id
        TimelineSheet(
            knowledge?.canonicalName ?: catalog?.canonicalName.orEmpty(), v, onDismiss = { version = null }, cardId = cardId,
            onOpenLens = if (conLupa) ({ version = null; lensOpen = true }) else null
        )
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
    val unlocked = LocalStoreState.current.unlocked
    var expanded by rememberSaveable(nodeId) { mutableStateOf(false) }
    var filter by remember { mutableStateOf(GraphFilter.DEFAULT) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, ArcanMotion.enter(360), label = "flecha")
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Arcan.Rule))
        Row(
            modifier = Modifier.fillMaxWidth().clickable { if (unlocked) expanded = !expanded else onExplore(nodeId) }.padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Relaciones en la red", style = MaterialTheme.typography.titleLarge)
                val documented = graph.degree(nodeId)
                val unsourced = graph.degree(nodeId, GraphFilter.WITH_SEED) - documented
                Text(
                    (if (documented == 1) "1 relación con fuente" else "$documented relaciones con fuente") +
                        (if (unsourced > 0) " · $unsourced sin fuente" else "") +
                        (if (unlocked) "" else " · en ArcanApp completa"),
                    style = MaterialTheme.typography.bodySmall,
                    color = Arcan.InkMuted
                )
            }
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Plegar" else "Desplegar",
                tint = Arcan.Vermilion,
                modifier = Modifier.rotate(arrow)
            )
        }
        AnimatedVisibility(visible = expanded && unlocked, enter = ArcanMotion.expand, exit = ArcanMotion.collapse) {
            Column(modifier = Modifier.padding(bottom = 18.dp)) {
                FilterBar(graph, filter) { filter = it }
                Spacer(Modifier.height(8.dp))
                NetworkPanel(graph, nodeId, filter, onShowEvidence, onExplore)
                KindredCards(graph, nodeId, filter, onExplore)
                RelationsList(graph, nodeId, filter, onShowEvidence, onExplore)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Explorar la red de esta carta ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = Arcan.Vermilion,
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
        color = Arcan.Ink,
        modifier = Modifier
            .background(Arcan.Card, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    )
}

@Composable
private fun ChapterChip(title: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        title,
        style = MaterialTheme.typography.bodyMedium,
        color = if (selected) Arcan.Card else Arcan.Ink,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Arcan.Ink else Arcan.Paper, shape)
            .border(1.dp, if (selected) Arcan.Ink else Arcan.RuleStrong, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

@Composable
private fun Section(
    title: String,
    items: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    bullets: Boolean = true,
    content: (@Composable () -> Unit)? = null
) {
    val arrow by animateFloatAsState(
        if (expanded) 180f else 0f, ArcanMotion.enter(360), label = "flecha"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Arcan.Rule))
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle)
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Plegar" else "Desplegar",
                tint = Arcan.Vermilion,
                modifier = Modifier.rotate(arrow)
            )
        }
        AnimatedVisibility(
            visible = expanded, enter = ArcanMotion.expand, exit = ArcanMotion.collapse
        ) {
            if (content != null) {
                content()
                return@AnimatedVisibility
            }
            Column(modifier = Modifier.padding(bottom = 18.dp)) {
                if (items.isEmpty()) {
                    Text(
                        "Aún sin contenido para esta sección.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Arcan.InkMuted
                    )
                }
                items.forEach { item ->
                    Row(modifier = Modifier.padding(bottom = 12.dp)) {
                        if (bullets) {
                            Box(
                                Modifier.padding(top = 10.dp, end = 12.dp).size(5.dp)
                                    .background(Arcan.Vermilion, RoundedCornerShape(1.dp))
                            )
                        }
                        Text(item, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}


private const val JUNG = "Lectura junguiana"
private const val CABALA = "Cábala"
private const val EGIPTO = "Egipto y el mazo Thoth"
private const val LETRAS = "Ecos literarios y filosóficos"
private const val POP = "Cultura popular"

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
        Box(Modifier.fillMaxWidth().height(1.dp).background(Arcan.Rule))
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
                tint = Arcan.Vermilion,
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
                                color = Arcan.Vermilion
                            )
                        }
                    }
                }
            }
        }
    }
}
