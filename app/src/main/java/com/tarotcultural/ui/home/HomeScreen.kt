package com.tarotcultural.ui.home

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.legal.LegalDoc
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.iconography.CardImage
import com.tarotcultural.ui.iconography.LocalIconography
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import java.time.LocalDate

/** Destinos de la portada. */
class HomeActions(
    val onScan: () -> Unit,
    val onOpenCard: (String) -> Unit,
    val onCards: () -> Unit,
    val onDecks: () -> Unit,
    val onGraph: () -> Unit,
    val onCabala: () -> Unit,
    val onEgypt: () -> Unit,
    val onJung: () -> Unit,
    val onNotes: () -> Unit,
    val onWorkshop: () -> Unit,
    val onLegal: (LegalDoc) -> Unit
)

/**
 * Portada de gabinete: la estampa del día (una carta histórica distinta cada
 * día), el escáner como acción principal y las entradas para explorar.
 */
@Composable
fun HomeScreen(actions: HomeActions) {
    Column(
        // Las barras del sistema van fuera del desplazamiento: si no, el texto pasa
        // por debajo de la hora y la batería.
        Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding().padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(28.dp))
        Text("ArcanApp", style = MaterialTheme.typography.displaySmall)
        Eyebrow("Historia de las cartas")
        Spacer(Modifier.height(24.dp))
        DailyPrintCard(actions.onOpenCard)
        Spacer(Modifier.height(20.dp))
        ScanButton(actions.onScan)
        Ornament()
        val decks = LocalIconography.current?.decksByDate.orEmpty()
        val span = if (decks.size >= 2) "${decks.size} mazos, de ${decks.first().date} a ${decks.last().date}" else "La misma carta a lo largo de los siglos"
        Entry("I", "Las 78 cartas", "Mayores y menores, cada una con su estampa y su ficha", actions.onCards)
        Entry("II", "Los mazos", span, actions.onDecks)
        Entry("III", "La red", "Cartas, símbolos y tradiciones, unidos por sus fuentes", actions.onGraph)
        Entry("IV", "La cábala y el tarot", "El Árbol de la Vida, las letras y cómo llegaron a las cartas", actions.onCabala)
        Entry("V", "Egipto y el mazo Thoth", "Isis, Anubis y compañía: el mito egipcio y la baraja de Crowley y Harris", actions.onEgypt)
        Entry("VI", "Jung y el tarot", "Arquetipos, el viaje del Loco y lo que discuten los historiadores", actions.onJung)
        Entry("VII", "Notas de clase", "Importa transcripciones y consulta su estado", actions.onNotes)
        Entry("VIII", "Crea tu propia carta", "Compón un arcano con más de cien recortes de grabados antiguos", actions.onWorkshop)
        Spacer(Modifier.height(24.dp))
        Text(
            "ArcanApp no lee la suerte: cuenta la historia de las cartas.",
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = Arcan.InkMuted
        )
        Spacer(Modifier.height(16.dp))
        // Atribuciones del reconocimiento por imagen: tres de los doce mazos del
        // entrenamiento no son de dominio público (licencias en catalogo_base_v2.csv
        // y commons/catalogo_commons.csv de C:\dev\arcanapp_vision).
        Text(
            "El reconocimiento por imagen funciona sin conexión, en el teléfono. Usa " +
                "SigLIP 2 (Google, Apache 2.0) y ONNX Runtime (MIT), afinado con mazos de " +
                "dominio público y con «CBD Tarot de Marseille» de Yoav Ben-Dov " +
                "(cbdtarot.com, CC BY 3.0), fotografías del Tarot de Nicolas Conver (1760) " +
                "de Tarot World Project (Wikimedia Commons, CC BY-SA 4.0) y «Soimoi Tarot» " +
                "de Mike Koz (koz.tv, CC BY 4.0).",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.InkMuted
        )
        Spacer(Modifier.height(12.dp))
        LegalLinks(actions.onLegal)
        Spacer(Modifier.height(16.dp))
    }
}

/** Google Play pide que la política de privacidad también se pueda leer dentro de la app. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegalLinks(onLegal: (LegalDoc) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        LegalDoc.entries.forEach { doc ->
            Box(
                Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { onLegal(doc) },
                contentAlignment = Alignment.CenterStart
            ) {
                Text(doc.label, style = MaterialTheme.typography.labelLarge, color = Arcan.Vermilion)
            }
        }
    }
}

@Composable
private fun DailyPrintCard(onOpenCard: (String) -> Unit) {
    val iconography = LocalIconography.current
    val print = remember(iconography) { iconography?.dailyPrint(LocalDate.now().toEpochDay()) }
    val shape = RoundedCornerShape(4.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Arcan.Card).border(1.dp, Arcan.Rule, shape)
            .clickable(enabled = print != null, role = Role.Button) { print?.let { onOpenCard(it.cardId) } }
            .padding(18.dp)
    ) {
        Eyebrow("Estampa del día")
        Spacer(Modifier.height(12.dp))
        if (print == null) {
            Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                Text("…", style = MaterialTheme.typography.headlineMedium, color = Arcan.InkMuted)
            }
            return@Column
        }
        val card = TarotCatalog.byId(print.cardId)
        // Con letra grande la estampa cede ancho al texto, que si no se parte palabra a palabra.
        val plateWidth = (132f / LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
        Row(verticalAlignment = Alignment.CenterVertically) {
            CardImage(print.entry, print.deck, Modifier.width(plateWidth), cardId = print.cardId, cardName = card?.canonicalName.orEmpty())
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                TarotCatalog.subtitle(print.cardId)?.let {
                    Text(noOrphanNumber(it.uppercase()), style = MaterialTheme.typography.labelSmall, color = Arcan.InkMuted)
                }
                Text(card?.canonicalName.orEmpty(), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(10.dp))
                Text(breakAfterHyphens(print.deck.name), style = MaterialTheme.typography.bodyLarge, color = Arcan.Ink)
                Text("${print.deck.place} · ${print.deck.date}", style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
                print.entry.variant?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = Arcan.InkMuted)
                }
                Spacer(Modifier.height(12.dp))
                Text("Abrir la ficha ›", style = MaterialTheme.typography.labelLarge, color = Arcan.Vermilion)
            }
        }
    }
}

@Composable
private fun ScanButton(onScan: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Arcan.Ink).clickable(role = Role.Button, onClick = onScan)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = Arcan.Ochre, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Escanear una carta", style = MaterialTheme.typography.labelLarge, color = Arcan.OnDark)
            Text("o elegir una foto de la galería", style = MaterialTheme.typography.bodySmall, color = Arcan.OnDarkMuted)
        }
    }
}

@Composable
private fun Entry(numeral: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // La columna del número crece con la letra del sistema: «III» no debe tocar el título.
        val numeralWidth = (36f * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)).dp
        Text(numeral, style = MaterialTheme.typography.labelMedium, color = Arcan.Vermilion, modifier = Modifier.width(numeralWidth).padding(top = 9.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = Arcan.Vermilion, modifier = Modifier.align(Alignment.CenterVertically).padding(start = 12.dp))
    }
}

/**
 * Permite cortar la línea tras cada guion: «Rider-Waite-Smith» se partía letra a
 * letra («Smit / h») con letra grande, porque Android no corta ahí por su cuenta.
 */
internal fun breakAfterHyphens(s: String): String = s.replace("-", "-\u200B")

/** «ARCANO MAYOR 19»: el número no se queda solo en otra línea. */
internal fun noOrphanNumber(s: String): String = s.replace(Regex(" (\\S{1,4})$"), "\u00A0$1")
