package com.tarotcultural.ui.legal

import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.legal.LegalBlock
import com.tarotcultural.domain.legal.LegalDoc
import com.tarotcultural.domain.legal.LegalSpan
import com.tarotcultural.domain.legal.LegalText
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.PlexMono
import com.tarotcultural.ui.theme.TopBar
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun readLegal(context: Context, doc: LegalDoc): List<LegalBlock> = try {
    LegalText.parse(context.assets.open(doc.asset).bufferedReader().use { it.readText() })
} catch (e: IOException) {
    Log.w("LegalScreen", "sin ${doc.asset}", e)
    emptyList()
}

/** Política de privacidad o condiciones del servicio, leídas de assets/legal. */
@Composable
fun LegalScreen(doc: LegalDoc, onBack: () -> Unit) {
    val context = LocalContext.current
    var blocks by remember(doc) { mutableStateOf<List<LegalBlock>?>(null) }
    LaunchedEffect(doc) {
        blocks = withContext(Dispatchers.IO) { readLegal(context, doc) }
    }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp + bottom)
    ) {
        item { TopBar(onBack = onBack, title = "ArcanApp") }
        val shown = blocks ?: return@LazyColumn
        if (shown.isEmpty()) {
            item {
                Text(
                    "No se pudo abrir «${doc.label}». También está en la ficha de ArcanApp en Google Play.",
                    style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(24.dp)
                )
            }
        }
        items(shown) { LegalBlockView(it) }
    }
}

@Composable
private fun LegalBlockView(block: LegalBlock) {
    val side = Modifier.padding(horizontal = 24.dp)
    when (block) {
        is LegalBlock.Title -> Text(
            block.text, style = MaterialTheme.typography.headlineLarge,
            modifier = side.padding(top = 4.dp, bottom = 12.dp).semantics { heading() }
        )
        is LegalBlock.Heading -> Text(
            block.text, style = MaterialTheme.typography.headlineSmall,
            modifier = side.padding(top = 24.dp, bottom = 6.dp).semantics { heading() }
        )
        is LegalBlock.Paragraph -> Text(
            annotated(block.spans), style = MaterialTheme.typography.bodyLarge, modifier = side.padding(vertical = 6.dp)
        )
        is LegalBlock.Bullet -> Row(side.padding(vertical = 4.dp)) {
            Text("•", style = MaterialTheme.typography.bodyLarge, color = Arcan.Vermilion, modifier = Modifier.padding(end = 10.dp))
            Text(annotated(block.spans), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun annotated(spans: List<LegalSpan>): AnnotatedString {
    val uri = LocalUriHandler.current
    return remember(spans, uri) {
        val linkStyle = TextLinkStyles(SpanStyle(color = Arcan.Blue, textDecoration = TextDecoration.Underline))
        buildAnnotatedString {
            spans.forEach { s ->
                val link = s.link
                when {
                    // Sin navegador o sin app de correo, el enlace no debe cerrar ArcanApp.
                    link != null -> withLink(LinkAnnotation.Url(link, linkStyle) { runCatching { uri.openUri(link) } }) { append(s.text) }
                    s.bold -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(s.text) }
                    s.code -> withStyle(SpanStyle(fontFamily = PlexMono)) { append(s.text) }
                    else -> append(s.text)
                }
            }
        }
    }
}
