package com.tarotcultural.ui.tiradas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.tiradas.Spread
import com.tarotcultural.domain.tiradas.TiradasLayer
import com.tarotcultural.ui.cabala.Chapter
import com.tarotcultural.ui.cabala.SectionText
import com.tarotcultural.ui.home.Hall
import com.tarotcultural.ui.home.HallBanner
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar

/** Capítulo de las tiradas; null mientras carga. */
val LocalTiradas = staticCompositionLocalOf<TiradasLayer?> { null }

/**
 * «Las tiradas»: cuatro esquemas históricos que se recorren lugar por lugar, con una
 * historia conocida de ejemplo. Enseña cómo se ordena un relato; no saca cartas.
 */
@Composable
fun TiradasScreen(layer: TiradasLayer?, onOpenCard: (String) -> Unit, onBack: () -> Unit) {
    var chosen by rememberSaveable { mutableStateOf("tres") }
    var position by rememberSaveable { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(emptySet<String>()) }
    fun toggle(id: String) { open = if (id in open) open - id else open + id }

    LazyColumn(
        Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Column {
                TopBar(onBack = onBack)
                Spacer(Modifier.height(4.dp))
                HallBanner(Hall.SWORDS, "Las tiradas")
            }
        }
        item {
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 20.dp)) {
                layer?.intro?.forEach {
                    Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 12.dp))
                }
            }
        }
        if (layer == null) return@LazyColumn
        layer.spread(chosen)?.let { spread ->
            item(key = "elegir") {
                SpreadPicker(layer.spreads, chosen) { chosen = it; position = 0 }
            }
            item(key = "tirada") {
                SpreadView(spread, position.coerceIn(spread.positions.indices)) { position = it }
            }
        }
        item { Ornament(Modifier.padding(horizontal = 24.dp)) }
        layer.essays.forEach { e ->
            item(key = e.id) {
                Chapter(e.title, e.sections.joinToString(" · ") { it.title }, e.id in open, { toggle(e.id) }) {
                    e.sections.forEach { SectionText(it, onOpenCard) }
                }
            }
        }
        item(key = "biblio") {
            Chapter("Fuentes", "Los cinco textos de esta sala", "biblio" in open, { toggle("biblio") }, Modifier.navigationBarsPadding()) {
                layer.bibliography.forEach { (reference, note) ->
                    Spacer(Modifier.height(12.dp))
                    Text(reference, style = MaterialTheme.typography.bodyLarge)
                    Text(note, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpreadPicker(spreads: List<Spread>, chosen: String, onPick: (String) -> Unit) {
    val shape = RoundedCornerShape(4.dp)
    FlowRow(
        Modifier.padding(horizontal = 24.dp).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 2
    ) {
        spreads.forEach { s ->
            val on = s.id == chosen
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(shape).background(if (on) Arcan.Ink else Arcan.Card)
                    .border(1.dp, if (on) Arcan.Ink else Arcan.RuleStrong, shape)
                    .selectable(on, role = Role.Tab) { onPick(s.id) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(s.short, style = MaterialTheme.typography.labelLarge, color = if (on) Arcan.OnDark else Arcan.Ink)
            }
        }
    }
}

@Composable
private fun SpreadView(spread: Spread, index: Int, onPick: (Int) -> Unit) {
    val place = spread.positions[index]
    Column(Modifier.padding(horizontal = 24.dp).padding(top = 22.dp)) {
        Text(spread.name, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Text(spread.source, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft, modifier = Modifier.padding(top = 2.dp))
        spread.text.forEach {
            Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp))
        }
        Text(
            "Toca cada carta para ver qué papel cumple.",
            style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        SpreadDrawing(spread, index, onPick)
        Row(Modifier.padding(top = 16.dp).heightIn(min = 190.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(
                "${index + 1}", style = MaterialTheme.typography.displaySmall, color = Arcan.Vermilion,
                modifier = Modifier.widthIn(min = 44.dp).padding(end = 12.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(place.name, style = MaterialTheme.typography.headlineSmall)
                Text(place.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().background(Arcan.PaperHigh).padding(14.dp)) {
                    Eyebrow("En una historia", color = Arcan.InkSoft)
                    Text(spread.story, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = Arcan.InkSoft)
                    Text(place.example, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            StepLink("‹ Anterior", index > 0) { onPick(index - 1) }
            StepLink("Siguiente ›", index < spread.positions.lastIndex) { onPick(index + 1) }
        }
    }
}

@Composable
private fun StepLink(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (enabled) Arcan.Vermilion else Arcan.RuleStrong)
    }
}

/** El dibujo: cartas sin figura, con el número del orden en que se ponen. */
@Composable
private fun SpreadDrawing(spread: Spread, index: Int, onPick: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().background(Arcan.PaperHigh).border(1.dp, Arcan.RuleStrong).padding(8.dp), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
            val w = maxWidth
            val h = w * spread.height
            val card = w * CARD_WIDTH
            val tall = card * CARD_RATIO
            Box(Modifier.size(w, h)) {
                spread.positions.forEachIndexed { i, p ->
                    // La carta atravesada es más ancha que alta; debajo asoma la primera.
                    val cw = if (p.crossing) tall else card
                    val ch = if (p.crossing) card else tall
                    val covered = spread.positions.getOrNull(i + 1)?.crossing == true
                    Card(
                        number = i + 1, name = p.name, selected = i == index, numberAtTop = covered,
                        letter = card * (if (covered) 0.28f else 0.44f),
                        modifier = Modifier.offset(w * p.x - cw / 2, h * p.y - ch / 2).size(cw, ch)
                    ) { onPick(i) }
                }
            }
        }
    }
}

@Composable
private fun Card(
    number: Int,
    name: String,
    selected: Boolean,
    numberAtTop: Boolean,
    letter: Dp,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    // El número va con el dibujo, no con la letra del sistema: el texto legible está debajo.
    val size = with(LocalDensity.current) { letter.toSp() }
    Box(
        modifier.shadow(2.dp, shape).background(if (selected) Arcan.Vermilion else Arcan.Card, shape)
            .border(1.5.dp, Arcan.Ink, shape).clip(shape)
            .selectable(selected, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Lugar $number: $name" },
        contentAlignment = if (numberAtTop) Alignment.TopCenter else Alignment.Center
    ) {
        Text(
            "$number",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = size, lineHeight = size),
            color = if (selected) Arcan.Card else Arcan.Ink,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

/** Ancho de una carta respecto del dibujo, y su alto respecto del ancho. */
internal const val CARD_WIDTH = 0.14f
internal const val CARD_RATIO = 1.7f
