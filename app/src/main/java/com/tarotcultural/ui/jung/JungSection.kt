package com.tarotcultural.ui.jung

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.jung.Archetype
import com.tarotcultural.domain.jung.JungLayer
import com.tarotcultural.ui.theme.Arcan

/** Capa junguiana; null mientras carga o si no hay. */
val LocalJung = staticCompositionLocalOf<JungLayer?> { null }

/** ¿Tiene esta carta algo que mostrar en «Lectura junguiana»? */
fun JungLayer.hasContent(cardId: String): Boolean = reading(cardId) != null || suitFunction(cardId) != null

/**
 * Contenido del capítulo «Lectura junguiana» de una ficha: el texto, los
 * arquetipos como fichas que abren su definición y su fuente, y un enlace a
 * «Jung y el tarot», que explica que es una relectura del siglo XX.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun JungContent(layer: JungLayer, cardId: String) {
    var shown by remember(cardId) { mutableStateOf<Archetype?>(null) }
    var about by remember(cardId) { mutableStateOf(false) }
    val reading = layer.reading(cardId)
    val suit = layer.suitFunction(cardId)

    Column(Modifier.padding(bottom = 18.dp)) {
        if (reading != null) {
            Text(reading.text, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(14.dp))
            Text("ARQUETIPOS", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reading.archetypes.forEach { a -> ArchetypeChip(a.name) { shown = a } }
            }
        }
        if (suit != null) {
            Text(suit.text, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            Text(suit.note, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
            layer.archetype("funciones")?.let { f ->
                Spacer(Modifier.height(10.dp))
                ArchetypeChip(f.name) { shown = f }
            }
        }
        Text(
            "Jung y el tarot: de dónde sale esta lectura ›",
            style = MaterialTheme.typography.labelLarge,
            color = Arcan.Vermilion,
            modifier = Modifier.padding(top = 14.dp).clickable(role = Role.Button) { about = true }.padding(vertical = 8.dp)
        )
    }

    shown?.let { a ->
        ModalBottomSheet(onDismissRequest = { shown = null }, containerColor = Arcan.Card) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
                Text("CONCEPTO DE LA PSICOLOGÍA ANALÍTICA", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
                Spacer(Modifier.height(6.dp))
                Text(a.name, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                Text(a.definition, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Text(a.source, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = Arcan.InkSoft)
            }
        }
    }
    if (about) {
        ModalBottomSheet(onDismissRequest = { about = false }, containerColor = Arcan.Card) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState())) {
                Text("UNA RELECTURA DEL SIGLO XX", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
                Spacer(Modifier.height(6.dp))
                Text("Jung y el tarot", style = MaterialTheme.typography.headlineSmall)
                layer.intro.forEach {
                    Spacer(Modifier.height(10.dp))
                    Text(it, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(16.dp))
                Text("PARA SEGUIR LEYENDO", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
                layer.references.forEach {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
                }
            }
        }
    }
}

@Composable
private fun ArchetypeChip(name: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        name,
        style = MaterialTheme.typography.bodyMedium,
        color = Arcan.Ink,
        modifier = Modifier.clip(shape).border(1.dp, Arcan.Vermilion, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}
