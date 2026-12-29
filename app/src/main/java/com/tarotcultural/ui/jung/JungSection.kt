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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.tarotcultural.ui.theme.sheetMaxHeight

/** Capa junguiana; null mientras carga o si no hay. */
val LocalJung = staticCompositionLocalOf<JungLayer?> { null }

/** ¿Tiene esta carta algo que mostrar en «Lectura junguiana»? */
fun JungLayer.hasContent(cardId: String): Boolean = reading(cardId) != null || suitFunction(cardId) != null

/**
 * Contenido del capítulo «Lectura junguiana» de una ficha: el tipo (corte), el
 * texto, los arquetipos como fichas que abren su definición y su fuente, el
 * ensayo por apartados (mayores) y un enlace a «Jung y el tarot».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JungContent(layer: JungLayer, cardId: String, onOpenJung: () -> Unit) {
    var shown by remember(cardId) { mutableStateOf<Archetype?>(null) }
    val reading = layer.reading(cardId)
    val suit = layer.suitFunction(cardId)

    Column(Modifier.padding(bottom = 18.dp)) {
        if (reading != null) {
            reading.type?.let {
                Text("TIPO PSICOLÓGICO · ${it.uppercase()}", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
                Spacer(Modifier.height(8.dp))
            }
            Text(reading.text, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(14.dp))
            Text("ARQUETIPOS", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reading.archetypes.forEach { a -> ArchetypeChip(a.name) { shown = a } }
            }
            reading.sections.forEach { section ->
                Spacer(Modifier.height(20.dp))
                Text(section.title, style = MaterialTheme.typography.titleLarge, color = Arcan.Ink)
                Spacer(Modifier.height(6.dp))
                Text(section.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (suit != null) {
            Spacer(Modifier.height(16.dp))
            Text("LA FUNCIÓN DEL PALO", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
            Spacer(Modifier.height(6.dp))
            Text(suit.text, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            Text(suit.note, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
        }
        Text(
            "Jung y el tarot: el viaje del Loco, la alquimia y lo que se discute ›",
            style = MaterialTheme.typography.labelLarge,
            color = Arcan.Vermilion,
            modifier = Modifier.padding(top = 14.dp).clickable(role = Role.Button, onClick = onOpenJung).padding(vertical = 8.dp)
        )
    }

    shown?.let { a -> ArchetypeSheet(a) { shown = null } }
}

/** Hoja con la definición de un concepto y su obra de Jung. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArchetypeSheet(a: Archetype, onDismiss: () -> Unit) {
    // Un solo «Atrás» la cierra: sin estado intermedio a media altura.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Arcan.Card
    ) {
        Column(
            Modifier.sheetMaxHeight().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 32.dp).navigationBarsPadding()
        ) {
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

@Composable
internal fun ArchetypeChip(name: String, onClick: () -> Unit) {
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
