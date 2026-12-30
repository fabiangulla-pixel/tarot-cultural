package com.tarotcultural.ui.taller

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.tarotcultural.R
import com.tarotcultural.data.taller.PieceLoader
import com.tarotcultural.domain.taller.CardDesign
import com.tarotcultural.domain.taller.CardFrame
import com.tarotcultural.domain.taller.PlacedPiece
import com.tarotcultural.domain.taller.engraverNumeral

/**
 * Pinta la carta. Lo usan la pantalla, las miniaturas y la imagen que se comparte:
 * lo que se ve es exactamente lo que sale.
 */
class CardPainter(context: Context, private val images: Map<String, Bitmap>) {
    private val typeface: Typeface? = ResourcesCompat.getFont(context, R.font.cormorant_garamond)
    private val piecePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val paperPaint = Paint().apply {
        images[PieceLoader.PAPER]?.let { shader = BitmapShader(it, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
            ?: run { color = PAPER }
    }
    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 5f }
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
        design.pieces.forEachIndexed { i, p ->
            images[p.pieceId]?.let { canvas.drawBitmap(it, matrix(p, it, grow(i)), piecePaint) }
        }
        canvas.restore()
        canvas.drawRect(left, 40f, w - left, h - 33f, inkPaint)
        canvas.drawLine(left, top, w - left, top, inkPaint)
        canvas.drawLine(left, bottom, w - left, bottom, inkPaint)
        design.number?.let { label(canvas, engraverNumeral(it), (40f + top) / 2, 56f) }
        if (design.title.isNotBlank()) label(canvas, design.title.uppercase(), (bottom + h - 33f) / 2, 54f)
        canvas.restore()
    }

    /** Una pieza sola, centrada y entera, para la bandeja. */
    fun drawPiece(canvas: Canvas, pieceId: String, w: Float, h: Float) {
        val image = images[pieceId] ?: return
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
            val image = images[design.pieces[i].pieceId] ?: continue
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
        val image = images[p.pieceId] ?: return null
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

    private companion object {
        const val INK = 0xFF26221E.toInt()
        const val PAPER = 0xFFF8F3E9.toInt()
    }
}
