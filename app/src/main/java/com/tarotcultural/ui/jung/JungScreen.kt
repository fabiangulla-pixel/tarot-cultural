package com.tarotcultural.ui.jung

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.jung.Archetype
import com.tarotcultural.domain.jung.JungEssay
import com.tarotcultural.domain.jung.JungLayer
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.iconography.CardPlate
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar

/**
 * «Jung y el tarot»: qué dijo Jung, el viaje del Loco con las estampas de cada
 * etapa, la alquimia y la sincronicidad, las funciones y los palos, la crítica
 * de los historiadores, el glosario y la bibliografía comentada.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JungScreen(layer: JungLayer?, onOpenCard: (String) -> Unit, onBack: () -> Unit) {
    var shown by remember { mutableStateOf<Archetype?>(null) }
    var open by remember { mutableStateOf(setOf("viaje")) }
    fun toggle(id: String) { open = if (id in open) open - id else open + id }

    LazyColumn(
        Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
    ) {
        item { TopBar(onBack = onBack, title = "Psicología analítica") }
        item {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text("Jung y el tarot", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(4.dp))
                Eyebrow("Una relectura del siglo XX")
                layer?.intro?.forEach {
                    Spacer(Modifier.height(12.dp))
                    Text(it, style = MaterialTheme.typography.bodyLarge)
                }
                Ornament()
            }
        }
        if (layer == null) return@LazyColumn
        val order = listOf("viaje", "jung", "alquimia", "tipos", "critica")
        val essays = order.mapNotNull { layer.essay(it) } + layer.essays.filter { it.id !in order }
        essays.forEach { essay ->
            item(key = essay.id) {
                EssayBlock(essay, expanded = essay.id in open, onToggle = { toggle(essay.id) }, onOpenCard = onOpenCard)
            }
        }
        item(key = "glosario") {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                ChapterHeader("Glosario", "${layer.archetypeCount} conceptos con su obra de Jung", expanded = "glosario" in open) { toggle("glosario") }
                AnimatedVisibility("glosario" in open) {
                    FlowRow(
                        Modifier.padding(top = 12.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        layer.glossary.forEach { a -> ArchetypeChip(a.name) { shown = a } }
                    }
                }
            }
        }
        item(key = "biblio") {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp).navigationBarsPadding()) {
                ChapterHeader("Para seguir leyendo", "Bibliografía comentada", expanded = "biblio" in open) { toggle("biblio") }
                AnimatedVisibility("biblio" in open) {
                    Column(Modifier.padding(top = 8.dp)) {
                        layer.bibliography.forEach { r ->
                            Spacer(Modifier.height(12.dp))
                            Text(r.reference, style = MaterialTheme.typography.bodyLarge, color = Arcan.Ink)
                            Spacer(Modifier.height(4.dp))
                            Text(r.note, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
                        }
                    }
                }
            }
        }
    }
    shown?.let { a -> ArchetypeSheet(a) { shown = null } }
}

@Composable
private fun EssayBlock(essay: JungEssay, expanded: Boolean, onToggle: () -> Unit, onOpenCard: (String) -> Unit) {
    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        ChapterHeader(essay.title, essay.sections.joinToString(" · ") { it.title }, expanded, onToggle)
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(top = 8.dp, bottom = 12.dp)) {
                essay.lead.forEach {
                    Spacer(Modifier.height(10.dp))
                    Text(it, style = MaterialTheme.typography.bodyLarge)
                }
                essay.sections.forEach { s ->
                    Spacer(Modifier.height(20.dp))
                    Text(s.title, style = MaterialTheme.typography.titleLarge)
                    if (s.cards.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            s.cards.forEach { id -> JourneyCard(id) { onOpenCard(id) } }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(s.text, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun JourneyCard(cardId: String, onClick: () -> Unit) {
    Column(
        Modifier.width(76.dp).clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CardPlate(cardId, width = 64.dp)
        Spacer(Modifier.height(4.dp))
        Text(
            TarotCatalog.byId(cardId)?.canonicalName.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.InkSoft,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun ChapterHeader(title: String, subtitle: String, expanded: Boolean, onToggle: () -> Unit) {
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
}
