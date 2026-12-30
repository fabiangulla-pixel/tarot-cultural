package com.tarotcultural.ui.cabala

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarotcultural.domain.cabala.CabalaLayer
import com.tarotcultural.domain.cabala.CabalaSection
import com.tarotcultural.domain.cabala.HebrewLetter
import com.tarotcultural.domain.cabala.Sefira
import com.tarotcultural.domain.cabala.TreeFocus
import com.tarotcultural.domain.cabala.TreePath
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.graph.ToggleChip
import com.tarotcultural.ui.iconography.CardPlate
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar
import kotlinx.coroutines.launch

/** Capítulo de cábala; null mientras carga. */
val LocalCabala = staticCompositionLocalOf<CabalaLayer?> { null }

/** Lugar del Árbol en la lista: tras la barra y la presentación. */
private const val TREE_ITEM = 2

/**
 * «La cábala y el tarot»: el Árbol que se toca, los ensayos, la tabla de las
 * letras (Lévi frente a la Golden Dawn) y la bibliografía comentada.
 */
@Composable
fun CabalaScreen(
    layer: CabalaLayer?,
    startNode: String?,
    onOpenCard: (String) -> Unit,
    onExplore: (String) -> Unit,
    onBack: () -> Unit
) {
    // Se guarda el identificador, no el objeto: sobrevive a girar el teléfono.
    var node by rememberSaveable { mutableStateOf(startNode ?: "sefira:tiferet") }
    var labels by rememberSaveable { mutableStateOf(PathLabel.LETTER) }
    var open by remember { mutableStateOf(emptySet<String>()) }
    fun toggle(id: String) { open = if (id in open) open - id else open + id }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(layer != null) {
        if (layer != null && startNode != null) list.scrollToItem(TREE_ITEM)
    }
    fun show(id: String) {
        node = id
        scope.launch { list.animateScrollToItem(TREE_ITEM) }
    }

    // El Árbol llena la pantalla: mientras el texto de lo elegido no se vea, una barra
    // abajo dice qué se tocó y lleva a él.
    val showBar by remember {
        derivedStateOf {
            val visible = list.layoutInfo.visibleItemsInfo
            val text = visible.firstOrNull { it.key == "elegido" }
            visible.any { it.key == "arbol" } &&
                (text == null || text.offset > list.layoutInfo.viewportEndOffset * 3 / 4)
        }
    }
    val chosen = layer?.focus(node)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding(),
            state = list,
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item { TopBar(onBack = onBack, title = "Letras, séfiras y cartas") }
            item {
                Column(Modifier.padding(horizontal = 24.dp)) {
                    Text("La cábala y el tarot", style = MaterialTheme.typography.displaySmall)
                    layer?.intro?.forEach {
                        Spacer(Modifier.height(12.dp))
                        Text(it, style = MaterialTheme.typography.bodyLarge)
                    }
                    Ornament()
                }
            }
            if (layer == null) return@LazyColumn
            val focus = layer.focus(node)
            item(key = "arbol") {
                Column(Modifier.padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        Eyebrow("El Árbol de la Vida")
                        Text(
                            "Toca una séfira o la marca de un sendero. Los senderos siguen el reparto de la Golden Dawn.",
                            style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft,
                            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PathLabel.entries.forEach { l -> ToggleChip(l.label, labels == l) { labels = l } }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    TreeOfLife(
                        layer, focus, labels,
                        onFocus = { f ->
                            node = when (f) {
                                is TreeFocus.OnSefira -> "sefira:${f.sefira.id}"
                                is TreeFocus.OnPath -> "path:p${f.path.number}"
                            }
                        },
                        // En tableta o apaisado, el Árbol no debe ocupar varias pantallas de alto.
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                    PillarLegend()
                }
            }
            item(key = "elegido") {
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth()
                        .background(Arcan.Card, RoundedCornerShape(12.dp)).padding(18.dp)
                ) {
                    when (focus) {
                        is TreeFocus.OnSefira -> SefiraCard(focus.sefira, onOpenCard, onExplore)
                        is TreeFocus.OnPath -> PathCard(layer, focus.path, onOpenCard, onExplore)
                        null -> Text("Elige un punto del Árbol.", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            layer.essays.forEach { e ->
                item(key = e.id) {
                    Chapter(e.title, e.sections.joinToString(" · ") { it.title }, e.id in open, { toggle(e.id) }) {
                        e.sections.forEach { SectionText(it, onOpenCard) }
                    }
                }
            }
            item(key = "letras") {
                Chapter("Las veintidós letras", "Lévi frente a la Golden Dawn, letra por letra", "letras" in open, { toggle("letras") }) {
                    layer.letters.forEach { LetterRow(it, onOpenCard) { show("letter:${it.id}") } }
                }
            }
            item(key = "biblio") {
                Chapter("Para seguir leyendo", "Bibliografía comentada", "biblio" in open, { toggle("biblio") }, Modifier.navigationBarsPadding()) {
                    layer.bibliography.forEach { (reference, note) ->
                        Spacer(Modifier.height(12.dp))
                        Text(reference, style = MaterialTheme.typography.bodyLarge)
                        Text(note, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        if (layer != null && chosen != null && showBar) {
            ChosenBar(layer, chosen, Modifier.align(Alignment.BottomCenter)) {
                scope.launch { list.animateScrollToItem(TREE_ITEM + 1) }
            }
        }
    }
}

@Composable
private fun ChosenBar(layer: CabalaLayer, focus: TreeFocus, modifier: Modifier, onRead: () -> Unit) {
    val (over, name) = when (focus) {
        is TreeFocus.OnSefira -> "Séfira ${focus.sefira.number}" to "${focus.sefira.name} · ${focus.sefira.meaning}"
        is TreeFocus.OnPath -> "Sendero ${focus.path.number}" to
            "${layer.letter(focus.path.letter)?.name} · ${TarotCatalog.byId(focus.path.card)?.canonicalName}"
    }
    Row(
        modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(Arcan.Ink).clickable(role = Role.Button, onClick = onRead)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(over, style = MaterialTheme.typography.bodySmall, color = Arcan.Card)
            Text(name, style = MaterialTheme.typography.titleMedium, color = Arcan.Card)
        }
        Text("Leer ›", style = MaterialTheme.typography.labelLarge, color = Arcan.Ochre)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillarLegend() {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        listOf("Rigor" to Arcan.Vermilion, "Equilibrio" to Arcan.Ochre, "Misericordia" to Arcan.Blue).forEach { (name, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(10.dp).height(10.dp).border(2.5.dp, color, RoundedCornerShape(50)))
                Text(name, style = MaterialTheme.typography.bodySmall, color = Arcan.InkSoft, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun SefiraCard(s: Sefira, onOpenCard: (String) -> Unit, onExplore: (String) -> Unit) {
    Eyebrow("Séfira ${s.number}")
    HebrewTitle(s.name, s.hebrew)
    Text(
        listOfNotNull(s.meaning.replaceFirstChar { it.uppercaseChar() }, s.pillar, s.planet).joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft
    )
    s.sections.forEach {
        Spacer(Modifier.height(14.dp))
        Text(it.title, style = MaterialTheme.typography.titleLarge)
        Text(it.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
    }
    CardStrip(s.cards, onOpenCard)
    ActionLink("Ver sus relaciones en la red ›") { onExplore("sefira:${s.id}") }
}

@Composable
private fun PathCard(layer: CabalaLayer, p: TreePath, onOpenCard: (String) -> Unit, onExplore: (String) -> Unit) {
    val letter = layer.letter(p.letter) ?: return
    Eyebrow("Sendero ${p.number}")
    HebrewTitle(letter.name, letter.hebrew)
    Text(
        "De ${layer.sefira(p.from)?.name} a ${layer.sefira(p.to)?.name} · letra ${letter.kind} · ${letter.value} · «${letter.meaning}»",
        style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft
    )
    p.intelligence?.let {
        Text(
            "En los «Treinta y dos senderos de la sabiduría»: $it.",
            style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft
        )
    }
    Text(letter.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp))
    TwoReadings(letter, onOpenCard)
    ActionLink("Ver sus relaciones en la red ›") { onExplore("letter:${letter.id}") }
}

/** La misma letra en los dos sistemas, con sus dos cartas lado a lado. */
@Composable
private fun TwoReadings(letter: HebrewLetter, onOpenCard: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        listOf(
            Triple("Golden Dawn, 1888", letter.goldenDawnCard, letter.goldenDawnAstro),
            Triple("Lévi, 1856", letter.leviCard, "«${letter.leviGloss.trimEnd('.')}»")
        ).forEach { (system, card, detail) ->
            Column(Modifier.weight(1f).clickable(role = Role.Button) { onOpenCard(card) }) {
                Text(system.uppercase(), style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
                Spacer(Modifier.height(8.dp))
                CardPlate(card, width = 84.dp)
                Text(TarotCatalog.byId(card)?.canonicalName.orEmpty(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
            }
        }
    }
}

@Composable
private fun HebrewTitle(name: String, hebrew: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
        // La tipografía del sistema: ni Cormorant ni Source Serif traen alfabeto hebreo.
        Text(hebrew, fontFamily = FontFamily.Serif, fontSize = 34.sp, lineHeight = 44.sp, color = Arcan.Vermilion)
    }
}

@Composable
private fun LetterRow(letter: HebrewLetter, onOpenCard: (String) -> Unit, onShow: () -> Unit) {
    val glyphWidth = (44f * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)).dp
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(
            letter.hebrew, fontFamily = FontFamily.Serif, fontSize = 30.sp, color = Arcan.Vermilion, textAlign = TextAlign.Center,
            modifier = Modifier.width(glyphWidth).clickable(role = Role.Button, onClickLabel = "Ver en el Árbol", onClick = onShow)
        )
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(letter.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.clickable(role = Role.Button, onClick = onShow))
            Text("${letter.kind.replaceFirstChar { it.uppercaseChar() }} · ${letter.value} · «${letter.meaning}»", style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
            SystemLine("Lévi", letter.leviCard, onOpenCard)
            SystemLine("Golden Dawn", letter.goldenDawnCard, onOpenCard)
        }
    }
}

@Composable
private fun SystemLine(system: String, card: String, onOpenCard: (String) -> Unit) {
    Text(
        "$system: ${TarotCatalog.byId(card)?.canonicalName.orEmpty()} ›",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpenCard(card) }.padding(vertical = 6.dp)
    )
}

@Composable
internal fun SectionText(s: CabalaSection, onOpenCard: (String) -> Unit) {
    Spacer(Modifier.height(18.dp))
    Text(s.title, style = MaterialTheme.typography.titleLarge)
    if (s.cards.isNotEmpty()) CardStrip(s.cards, onOpenCard)
    Text(s.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
}

@Composable
internal fun CardStrip(cards: List<String>, onOpenCard: (String) -> Unit) {
    Row(
        Modifier.padding(top = 12.dp, bottom = 4.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        cards.forEach { id ->
            Column(
                Modifier.width(78.dp).clickable(role = Role.Button) { onOpenCard(id) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CardPlate(id, width = 64.dp)
                Text(
                    TarotCatalog.byId(id)?.canonicalName.orEmpty(), style = MaterialTheme.typography.bodySmall,
                    color = Arcan.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun ActionLink(text: String, onClick: () -> Unit) {
    Text(
        text, style = MaterialTheme.typography.labelLarge, color = Arcan.Vermilion,
        modifier = Modifier.padding(top = 8.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp)
    )
}

@Composable
internal fun Chapter(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(if (expanded) "–" else "+", style = MaterialTheme.typography.headlineSmall, color = Arcan.Vermilion, modifier = Modifier.padding(start = 12.dp))
        }
        AnimatedVisibility(expanded) { Column(Modifier.padding(bottom = 12.dp)) { content() } }
    }
}

/** Capítulo «Cábala» de una ficha: los datos (que llevan a la red), el texto y la puerta al Árbol. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CabalaContent(layer: CabalaLayer, cardId: String, onOpenTree: (String) -> Unit, onExplore: (String) -> Unit) {
    val reading = layer.reading(cardId) ?: return
    Column(Modifier.padding(bottom = 18.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            reading.facts.forEach { f ->
                val shape = RoundedCornerShape(10.dp)
                Column(
                    Modifier.clip(shape).border(1.dp, Arcan.Rule, shape)
                        .clickable(role = Role.Button, onClickLabel = "Ver en la red") { onExplore(f.node) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(f.label, style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
                    Text(f.value, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        reading.sections.forEach {
            Spacer(Modifier.height(18.dp))
            Text(it.title, style = MaterialTheme.typography.titleLarge)
            Text(it.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
        }
        ActionLink("Ver su lugar en el Árbol de la Vida ›") { onOpenTree(reading.focus) }
    }
}
