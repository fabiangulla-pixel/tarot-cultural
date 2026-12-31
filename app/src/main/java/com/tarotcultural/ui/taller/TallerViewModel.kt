package com.tarotcultural.ui.taller

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tarotcultural.data.taller.PieceImages
import com.tarotcultural.di.AppContainer
import com.tarotcultural.domain.taller.Backdrop
import com.tarotcultural.domain.taller.CardDesign
import com.tarotcultural.domain.taller.PieceCatalog
import com.tarotcultural.domain.taller.Workshop
import java.io.File
import java.io.IOException
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TallerState(
    val catalog: PieceCatalog? = null,
    val painter: CardPainter? = null,
    val saved: List<CardDesign> = emptyList(),
    /** La carta abierta; null en la galería. */
    val design: CardDesign? = null,
    val selected: Int? = null,
    /** Cambia con cada pieza sumada: dispara su aparición. */
    val added: Int = 0,
    val canUndo: Boolean = false,
    val message: String? = null,
    val closing: Boolean = false
)

/** Taller «Crea tu propia carta». Guarda solo, poco después de cada cambio. */
class TallerViewModel(app: Application, private val container: AppContainer) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(TallerState())
    val state: StateFlow<TallerState> = _state.asStateFlow()

    private lateinit var workshop: Workshop
    private val undo = ArrayDeque<CardDesign>()
    private var saving: Job? = null
    private var opened: CardDesign? = null
    private var stored = false

    init {
        viewModelScope.launch {
            val (catalog, painter) = withContext(Dispatchers.Default) {
                val c = container.pieces
                c to CardPainter(app, PieceImages(app.assets))
            }
            val saved = withContext(Dispatchers.IO) { container.designs.all().map(catalog::current) }
            workshop = Workshop(catalog)
            _state.update { it.copy(catalog = catalog, painter = painter, saved = saved) }
            if (saved.isEmpty()) newDesign()
        }
    }

    fun newDesign() = open(CardDesign(id = System.currentTimeMillis().toString()))

    fun open(design: CardDesign) {
        undo.clear()
        viewModelScope.launch {
            preload(design)
            saving = null
            opened = design
            stored = _state.value.saved.any { it.id == design.id }
            _state.update { it.copy(design = design, selected = null, canUndo = false, message = null) }
        }
    }

    /** Vuelve a la galería. Solo se descarta un borrador nuevo que sigue vacío. */
    fun close() {
        val design = _state.value.design ?: return
        if (_state.value.closing) return
        _state.update { it.copy(closing = true) }
        val pending = saving
        pending?.cancel()
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO + NonCancellable) {
                pending?.join()
                // Abrir y volver nunca reescribe una carta ni elimina piezas antiguas.
                val changed = design != opened || pending != null
                if (changed && (!design.isBlank || stored) && !container.designs.save(design)) null
                else saved()
            }
            _state.update {
                if (saved == null) it.copy(closing = false, message = "No se pudo guardar. Libera espacio y vuelve a intentarlo.")
                else it.copy(design = null, selected = null, saved = saved, closing = false, message = null)
            }
        }
    }

    fun delete(design: CardDesign) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { if (container.designs.delete(design.id)) saved() else null }
            _state.update {
                if (saved == null) it.copy(message = "No se pudo borrar la carta.")
                else it.copy(saved = saved, message = null)
            }
        }
    }

    fun add(pieceId: String) {
        val before = _state.value.design ?: return
        val after = workshop.add(before, pieceId)
        if (after === before) {
            _state.update { it.copy(message = "Caben ${Workshop.MAX_PIECES} piezas. Quita una para sumar otra.") }
            return
        }
        viewModelScope.launch {
            preload(after)
            // Mientras cargaba la imagen pudo llegar otro cambio: se parte de lo último.
            if (_state.value.design?.id == before.id && !_state.value.closing) put(pieceId)
        }
    }

    private fun put(pieceId: String) {
        val after = workshop.add(_state.value.design ?: return, pieceId)
        change { after }
        // La recién llegada queda elegida: es la última de esa pieza que puso el taller.
        val index = after.pieces.indexOfLast { it.pieceId == pieceId && !it.placedByHand }
        _state.update { it.copy(selected = index, added = it.added + 1) }
    }

    fun select(index: Int?) = _state.update { it.copy(selected = index) }

    /** Al empezar un gesto: deshacer vuelve a como estaba antes, no a cada milímetro. */
    fun beginGesture() { _state.value.design?.let(::remember) }

    fun transform(dx: Float = 0f, dy: Float = 0f, zoom: Float = 1f, turn: Float = 0f) {
        val i = _state.value.selected ?: return
        set { workshop.transform(it, i, dx, dy, zoom, turn) }
    }

    fun nudge(zoom: Float = 1f, turn: Float = 0f) { beginGesture(); transform(zoom = zoom, turn = turn) }

    fun flip() { val i = _state.value.selected ?: return; change { workshop.flip(it, i) } }

    fun shift(up: Boolean) {
        val i = _state.value.selected ?: return
        val design = _state.value.design ?: return
        val (next, to) = workshop.shift(design, i, up)
        change { next }
        _state.update { it.copy(selected = to) }
    }

    fun remove() {
        val i = _state.value.selected ?: return
        change { workshop.remove(it, i) }
        _state.update { it.copy(selected = null) }
    }

    /** Una carta al azar en lugar de la que hay; deshacer la devuelve. */
    fun surprise() {
        val before = _state.value.design ?: return
        viewModelScope.launch {
            val next = workshop.surprise(before, Random.Default)
            preload(next)
            if (_state.value.design != before || _state.value.closing) return@launch
            change { next }
            _state.update { it.copy(selected = null) }
        }
    }

    fun setBackdrop(backdrop: Backdrop) = change { it.copy(backdrop = backdrop) }
    fun tidy() = change { workshop.tidy(it) }
    fun setTitle(title: String) = set { it.copy(title = title.take(MAX_TITLE)) }
    fun setNumber(text: String) = set { d -> d.copy(number = text.filter { it.isDigit() }.take(2).toIntOrNull()?.takeIf { it > 0 }) }

    fun undo() {
        val last = undo.removeLastOrNull() ?: return
        _state.update { it.copy(design = last, selected = null, canUndo = undo.isNotEmpty()) }
        saveSoon()
    }

    fun nodes(design: CardDesign) = workshop.nodes(design)
    fun messageShown() = _state.update { it.copy(message = null) }

    /** Prepara la imagen para compartir; null si no se pudo escribir. */
    suspend fun exportImage(context: Context): Uri? {
        val s = _state.value
        val design = s.design ?: return null
        val painter = s.painter ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "cartas").apply { deleteRecursively(); mkdirs() }
                val file = File(dir, "carta-${System.currentTimeMillis()}.png")
                val image = painter.bitmap(design, EXPORT_WIDTH)
                file.outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                image.recycle()
                FileProvider.getUriForFile(context, "${context.packageName}.compartir", file)
            } catch (e: IOException) {
                Log.w("Taller", "no se pudo exportar", e)
                _state.update { it.copy(message = "No se pudo preparar la imagen.") }
                null
            }
        }
    }

    private suspend fun preload(design: CardDesign) = withContext(Dispatchers.IO) { _state.value.painter?.preload(design) }

    private fun saved(): List<CardDesign> {
        val designs = container.designs.all()
        return _state.value.catalog?.let { designs.map(it::current) } ?: designs
    }

    private fun remember(design: CardDesign) {
        if (undo.lastOrNull() == design) return
        undo.addLast(design)
        while (undo.size > MAX_UNDO) undo.removeFirst()
        _state.update { it.copy(canUndo = true) }
    }

    private fun change(edit: (CardDesign) -> CardDesign) {
        _state.value.design?.let(::remember)
        set(edit)
    }

    private fun set(edit: (CardDesign) -> CardDesign) {
        _state.update { s -> s.copy(design = s.design?.let(edit)) }
        saveSoon()
    }

    private fun saveSoon() {
        val pending = saving
        pending?.cancel()
        saving = viewModelScope.launch {
            pending?.join()
            delay(SAVE_DELAY_MS)
            val design = _state.value.design ?: return@launch
            if (design.isBlank && !stored) return@launch
            val ok = withContext(Dispatchers.IO + NonCancellable) { container.designs.save(design) }
            if (ok) stored = true
            else {
                _state.update { it.copy(message = "No se pudo guardar. Comprueba el espacio disponible.") }
            }
        }
    }

    companion object {
        const val MAX_TITLE = 24
        private const val MAX_UNDO = 40
        private const val SAVE_DELAY_MS = 600L
        private const val EXPORT_WIDTH = 1080

        fun factory(app: Application, container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = TallerViewModel(app, container) as T
        }
    }
}
