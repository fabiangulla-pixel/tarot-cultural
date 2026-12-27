package com.tarotcultural.ui.literatura

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.literatura.Appearance
import com.tarotcultural.domain.literatura.LiteraturaLayer
import com.tarotcultural.ui.theme.Arcan

val LocalLiteratura = staticCompositionLocalOf<LiteraturaLayer?> { null }

/**
 * Una obra por bloque: título y autor, la escena, y qué hace la obra con esta carta.
 * Debajo, si las hay, las menciones breves de la ficha («También se ha dicho»).
 */
@Composable
fun AppearancesContent(appearances: List<Appearance>, mentions: List<String> = emptyList()) {
    Column(Modifier.padding(bottom = 18.dp)) {
        appearances.forEachIndexed { i, a ->
            if (i > 0) {
                Spacer(Modifier.height(18.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Arcan.Rule))
                Spacer(Modifier.height(18.dp))
            }
            val w = a.work
            Text("${w.kind.uppercase()} · ${w.year}", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
            Spacer(Modifier.height(6.dp))
            Text(w.title, style = MaterialTheme.typography.titleLarge, color = Arcan.Ink, fontStyle = FontStyle.Italic)
            Text(w.author, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
            Spacer(Modifier.height(12.dp))
            Text("LA ESCENA", style = MaterialTheme.typography.labelSmall, color = Arcan.InkMuted)
            Spacer(Modifier.height(4.dp))
            Text(w.scene, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Text("LA CARTA EN LA OBRA", style = MaterialTheme.typography.labelSmall, color = Arcan.InkMuted)
            Spacer(Modifier.height(4.dp))
            Text(a.role, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(10.dp))
            Text("Fuente: ${w.source}", style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
        }
        if (mentions.isNotEmpty()) {
            if (appearances.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Text("TAMBIÉN SE HA DICHO", style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
                Spacer(Modifier.height(10.dp))
            }
            mentions.forEach { item ->
                Row(modifier = Modifier.padding(bottom = 12.dp)) {
                    Box(
                        Modifier.padding(top = 10.dp, end = 12.dp).size(5.dp)
                            .background(Arcan.Vermilion, RoundedCornerShape(1.dp))
                    )
                    // Las menciones antiguas traen cursivas de markdown (*título*): sin asteriscos.
                    Text(item.replace("*", ""), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
