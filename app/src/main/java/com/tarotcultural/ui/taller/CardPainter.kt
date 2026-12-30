package com.tarotcultural.ui.taller

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.tarotcultural.R
import com.tarotcultural.data.taller.PieceImages
import com.tarotcultural.data.taller.PieceLoader
import com.tarotcultural.domain.taller.Backdrop
import com.tarotcultural.domain.taller.CardDesign
import com.tarotcultural.domain.taller.CardFrame
import com.tarotcultural.domain.taller.PlacedPiece
import com.tarotcultural.domain.taller.engraverNumeral

/**
 * Pinta la carta. Lo usan la pantalla, las miniaturas y la imagen que se comparte:
 * lo que se ve es exactamente lo que sale.
 */
class CardPainter(context: Context, private val images: PieceImages) {
    private val typeface: Typeface? = ResourcesCompat.getFont(context, R.font.cormorant_garamond)
    private val piecePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val paperPaint = Paint().apply {
        images.full(PieceLoader.PAPER)?.let { shader = BitmapShader(it, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
            ?: run { color = PAPER }
    }
    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 4f }
    // El color se posa sobre el papel sin taparle el grano, como una aguada.
    private val washPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY) }
    // La sombra corta de un papel pegado sobre otro.
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = PorterDuffColorFilter(SHADOW, PorterDuff.Mode.SRC_IN)
    }
    private val border: Path = dashedBorder()
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK; style = Paint.Style.STROKE; strokeWidth = 4.5f; strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.08f
        this.typeface = this@CardPainter.typeface
        // Negrita de la fuente variable (Typeface.create con peso pide Android 9).
        fontVariationSettings = "'wght' 700"
    }

    /** [grow]: tamaño de cada pieza al aparecer (1 = completa). */
    fun draw(canvas: Canvas, width: Float, design: CardDesign, grow: (Int) -> Float = { 1f }) {
        val w = CardFrame.WIDTH
        val h = CardFrame.HEIGHT
        val left = CardFrame.SIDE * w
        val top = CardFrame.TOP * h
        val bottom = CardFrame.BOTTOM * h
        canvas.save()
        canvas.scale(width / w, width / w)
        canvas.drawRect(0f, 0f, w, h, paperPaint)
        // Como en el grabado, el marco corta las figuras.
        canvas.save()
        canvas.clipRect(left, top, w - left, bottom)
        wash(design.backdrop)?.let { canvas.drawRect(left, top, w - left, bottom, washPaint.apply { color = it }) }
        design.pieces.forEachIndexed { i, p ->
            val image = images.full(p.pieceId) ?: return@forEachIndexed
            val m = matrix(p, image, grow(i))
            canvas.save()
            canvas.translate(4f, 6f)
            canvas.drawBitmap(image, m, shadowPaint)
            canvas.restore()
            canvas.drawBitmap(image, m, piecePaint)
        }
        canvas.restore()
        canvas.drawPath(border, borderPaint)
        canvas.drawRect(left, left, w - left, h - left, inkPaint)
        canvas.drawLine(left, top, w - left, top, inkPaint)
        canvas.drawLine(left, bottom, w - left, bottom, inkPaint)
        design.number?.let { label(canvas, engraverNumeral(it), (left + top) / 2, 58f) }
        if (design.title.isNotBlank()) label(canvas, design.title.uppercase(), (bottom + h - left) / 2, 56f)
        canvas.restore()
    }

    /** Deja las imágenes en memoria antes de pintar. Fuera del hilo principal. */
    fun preload(design: CardDesign) = design.pieces.forEach { images.full(it.pieceId) }
    fun preloadThumb(pieceId: String) { images.thumb(pieceId) }

    /** Una pieza sola, centrada y entera, para la bandeja. */
    fun drawPiece(canvas: Canvas, pieceId: String, w: Float, h: Float) {
        val image = images.thumb(pieceId) ?: return
        val s = minOf(w / image.width, h / image.height)
        val m = Matrix().apply {
            postScale(s, s)
            postTranslate((w - image.width * s) / 2, (h - image.height * s) / 2)
        }
        canvas.drawBitmap(image, m, piecePaint)
    }

    fun bitmap(design: CardDesign, width: Int): Bitmap {
        val out = Bitmap.createBitmap(width, (width * CardFrame.HEIGHT / CardFrame.WIDTH).toInt(), Bitmap.Config.ARGB_8888)
        draw(Canvas(out), width.toFloat(), design)
        return out
    }

    /** Pieza bajo el dedo, de delante hacia atrás; lo transparente no cuenta. x, y en fracciones. */
    fun hit(design: CardDesign, x: Float, y: Float): Int? {
        for (i in design.pieces.indices.reversed()) {
            val image = images.full(design.pieces[i].pieceId) ?: continue
            val inverse = Matrix()
            if (!matrix(design.pieces[i], image, 1f).invert(inverse)) continue
            val pt = floatArrayOf(x * CardFrame.WIDTH, y * CardFrame.HEIGHT)
            inverse.mapPoints(pt)
            val px = pt[0].toInt()
            val py = pt[1].toInt()
            if (px in 0 until image.width && py in 0 until image.height && image.getPixel(px, py) ushr 24 > 60) return i
        }
        return null
    }

    /** Las cuatro esquinas de la pieza, en fracciones de la carta. */
    fun corners(p: PlacedPiece): FloatArray? {
        val image = images.full(p.pieceId) ?: return null
        val w = image.width.toFloat()
        val h = image.height.toFloat()
        val pts = floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h)
        matrix(p, image, 1f).mapPoints(pts)
        for (i in pts.indices) pts[i] /= if (i % 2 == 0) CardFrame.WIDTH else CardFrame.HEIGHT
        return pts
    }

    private fun matrix(p: PlacedPiece, image: Bitmap, grow: Float): Matrix = Matrix().apply {
        val s = p.width * CardFrame.WIDTH / image.width * grow
        postTranslate(-image.width / 2f, -image.height / 2f)
        postScale(if (p.flipped) -s else s, s)
        postRotate(p.rotation)
        postTranslate(p.cx * CardFrame.WIDTH, p.cy * CardFrame.HEIGHT)
    }

    private fun label(canvas: Canvas, text: String, centerY: Float, size: Float) {
        textPaint.textSize = size
        val room = CardFrame.WIDTH * (1 - 2 * CardFrame.SIDE) - 40f
        val wide = textPaint.measureText(text)
        if (wide > room) textPaint.textSize = size * room / wide
        val m = textPaint.fontMetrics
        canvas.drawText(text, CardFrame.WIDTH / 2, centerY - (m.ascent + m.descent) / 2 - m.descent * 0.15f, textPaint)
    }

    /** La orla del minchiate de Florencia: tres hileras de trazos inclinados. */
    private fun dashedBorder() = Path().apply {
        val w = CardFrame.WIDTH
        val h = CardFrame.HEIGHT
        for (row in 0 until 3) {
            val d = 17f + row * 14f
            val shift = row * 5f
            var x = d + shift
            while (x < w - d - 8f) {
                moveTo(x, d); lineTo(x + 8f, d + 4f)
                moveTo(x, h - d); lineTo(x + 8f, h - d - 4f)
                x += 17f
            }
            var y = d + shift
            while (y < h - d - 8f) {
                moveTo(d, y); lineTo(d + 4f, y + 8f)
                moveTo(w - d, y); lineTo(w - d - 4f, y + 8f)
                y += 17f
            }
        }
    }

    companion object {
        private const val SHADOW = 0x4A1A120C
        private const val INK = 0xFF26221E.toInt()
        const val PAPER = 0xFFF8F3E9.toInt()

        /** El tinte del fondo; null: el papel tal cual. */
        fun wash(backdrop: Backdrop): Int? = when (backdrop) {
            Backdrop.PAPER -> null
            Backdrop.CRIMSON -> 0xFFB4392E.toInt()
            Backdrop.SKY -> 0xFFA9CBD0.toInt()
            Backdrop.SAND -> 0xFFDDB36A.toInt()
            Backdrop.NIGHT -> 0xFF2F3F63.toInt()
        }
    }
}
