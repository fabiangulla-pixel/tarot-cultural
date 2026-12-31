package com.tarotcultural.data.recognition

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.tarotcultural.domain.recognition.CardRegion
import com.tarotcultural.domain.vision.PilBicubic
import com.tarotcultural.domain.vision.VisionDecoder
import com.tarotcultural.domain.vision.VisionGuess
import com.tarotcultural.domain.vision.VisualPreprocessor
import java.io.File
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.nio.channels.FileChannel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Modelo de visión local (ONNX Runtime, sin red). Reconoce la carta del marco
 * entre las 78, también en mazos sin rótulo.
 *
 * El modelo (96 MB) no está en el repositorio: se copia a
 * `assets/vision/arcanapp_vision.onnx` antes de compilar (ver
 * scripts/instalar_modelo_vision.py). Si falta, [create] devuelve null y la app
 * sigue leyendo solo el rótulo.
 *
 * Ruta idéntica a la evaluación de Codex: recorte de la carta → 360 × 620 con
 * bicúbico de Pillow → recorte de franjas y promedio de área a 224 → modelo,
 * derecha y girada 180°.
 */
class OnnxCardClassifier private constructor(
    private val context: Context,
    private val spec: Spec
) {
    @Serializable
    data class Spec(
        val esquema: Int,
        val modelo: String,
        val sha256: String,
        val entrada: String,
        val tam: Int,
        val media: List<Float>,
        val desv: List<Float>,
        val intermedio: List<Int>,
        val clases: List<String>,
        val origen: String = ""
    )

    private val env = OrtEnvironment.getEnvironment()
    private val mutex = Mutex()
    private var session: OrtSession? = null

    /** Abre la sesión. Seguro de llamar varias veces. */
    suspend fun warmUp() {
        mutex.withLock { sessionLocked() }
    }

    private fun sessionLocked(): OrtSession {
        session?.let { return it }
        // Hasta la 0.13.0 el modelo se copiaba aquí: 96 MB repetidos en el teléfono.
        File(context.filesDir, "vision").deleteRecursively()
        val options = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(4)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        return env.createSession(mapModel(), options).also { session = it }
    }

    /**
     * El modelo, leído del propio APK sin copiarlo. Exige que vaya sin comprimir
     * (`noCompress` en build.gradle.kts); si no, `openFd` lanza una excepción.
     */
    private fun mapModel(): ByteBuffer =
        context.assets.openFd("vision/${spec.modelo}").use { fd ->
            fd.createInputStream().use {
                it.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            }
        }

    suspend fun classify(image: Bitmap, region: CardRegion?): VisionGuess = mutex.withLock {
        val s = sessionLocked()
        val card = cropTo(image, region)
        val w = card.width
        val h = card.height
        val pixels = IntArray(w * h)
        card.getPixels(pixels, 0, w, 0, 0, w, h)
        if (card !== image) card.recycle()
        val (iw, ih) = spec.intermedio
        val resized = PilBicubic.resize(pixels, w, h, iw, ih)
        val mean = spec.media.toFloatArray()
        val std = spec.desv.toFloatArray()
        val outputs = listOf(resized, VisionDecoder.rotate180(resized)).map { px ->
            val input = VisualPreprocessor.prepare(px, iw, ih, spec.tam, mean, std)
            val shape = longArrayOf(1, 3, spec.tam.toLong(), spec.tam.toLong())
            OnnxTensor.createTensor(env, FloatBuffer.wrap(input), shape).use { tensor ->
                s.run(mapOf(spec.entrada to tensor)).use { result ->
                    @Suppress("UNCHECKED_CAST")
                    ((result[0].value as Array<FloatArray>)[0]).copyOf()
                }
            }
        }
        VisionDecoder.decode(outputs[0], outputs[1], spec.clases)
    }

    private fun cropTo(image: Bitmap, region: CardRegion?): Bitmap {
        if (region == null) return image
        val x0 = (region.left * image.width).toInt().coerceIn(0, image.width - 1)
        val y0 = (region.top * image.height).toInt().coerceIn(0, image.height - 1)
        val x1 = (region.right * image.width).toInt().coerceIn(x0 + 1, image.width)
        val y1 = (region.bottom * image.height).toInt().coerceIn(y0 + 1, image.height)
        return Bitmap.createBitmap(image, x0, y0, x1 - x0, y1 - y0)
    }

    companion object {
        private const val SPEC = "vision/clases.json"
        private val json = Json { ignoreUnknownKeys = true }

        /** null si el APK no trae el modelo (compilaciones de CI, por ejemplo). */
        fun create(context: Context): OnnxCardClassifier? = try {
            val app = context.applicationContext
            val spec = app.assets.open(SPEC).use { json.decodeFromString(Spec.serializer(), it.reader().readText()) }
            val present = app.assets.list("vision").orEmpty().contains(spec.modelo)
            if (present && spec.clases.size == VisionDecoder.CLASSES) OnnxCardClassifier(app, spec) else null
        } catch (e: Exception) {
            Log.w("ArcanApp", "Modelo de visión no disponible", e)
            null
        }
    }
}
