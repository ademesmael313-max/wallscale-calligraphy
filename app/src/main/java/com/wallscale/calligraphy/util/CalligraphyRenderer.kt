package com.wallscale.calligraphy.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.wallscale.calligraphy.model.CalligraphyStyle
import java.io.File
import java.io.FileOutputStream

/**
 * Turns typed Arabic into a high-resolution black-on-white artwork bitmap using
 * one of the bundled calligraphy faces. Android's text stack performs the
 * Arabic shaping and bidi layout, so the output keeps joined letters and
 * diacritics intact before it enters the normal crop/tiling/PDF pipeline.
 */
object CalligraphyRenderer {

    private const val REFERENCE_WIDTH = 3000f
    private const val REFERENCE_TEXT_SIZE = 280f
    /** Body padding as a fraction of the output width. */
    private const val PADDING_FRACTION = 0.06f
    /** How much of the content width a short phrase fills before leaving margins. */
    private const val CONTENT_FILL_FRACTION = 0.92f
    /** Prevents a one-letter phrase from growing past half the output width. */
    private const val MAX_TEXT_SIZE_FRACTION = 0.5f

    /**
     * Renders [rawText] on a white background. [maxWidth] controls the output
     * resolution and scales the type with it, so preview and full-size export
     * share the same composition.
     */
    fun render(
        context: Context,
        rawText: String,
        style: CalligraphyStyle,
        maxWidth: Int = 3000
    ): Bitmap {
        val text = rawText.trim()
        require(text.isNotEmpty()) { "Type Arabic text first" }

        val width = maxWidth.coerceIn(320, 4096)
        val typeface = ResourcesCompat.getFont(context, style.fontRes)
            ?: throw IllegalStateException("Calligraphy font is unavailable")
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.BLACK
            this.typeface = typeface
        }

        // Every dimension below is derived from [width]. That keeps a 1200 px
        // preview and a 3000 px export identical in composition, while letting
        // short phrases grow until they fill the same share of the artwork.
        val padding = (width * PADDING_FRACTION).toInt().coerceAtLeast(8)
        val contentWidth = (width - padding * 2).coerceAtLeast(1)
        val baseTextSize = REFERENCE_TEXT_SIZE * width / REFERENCE_WIDTH
        paint.textSize = baseTextSize
        val widestLine = text.lines()
            .maxOf { paint.measureText(it.ifEmpty { " " }) }
            .coerceAtLeast(1f)
        val fillScale = contentWidth * CONTENT_FILL_FRACTION / widestLine
        val maxScale = (width * MAX_TEXT_SIZE_FRACTION) / baseTextSize
        val scale = fillScale.coerceAtLeast(1f).coerceAtMost(maxScale)
        paint.textSize = baseTextSize * scale

        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(true)
            .setLineSpacing(0f, 1.08f)
            .setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .build()

        val bitmap = Bitmap.createBitmap(
            width,
            layout.height + padding * 2,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        canvas.translate(padding.toFloat(), padding.toFloat())
        layout.draw(canvas)
        return bitmap
    }

    /** Renders [text] and writes it as a PNG at [target]. */
    fun renderToFile(
        context: Context,
        text: String,
        style: CalligraphyStyle,
        target: File,
        maxWidth: Int = 3000
    ): File {
        val bitmap = render(context, text, style, maxWidth)
        try {
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    "Could not write calligraphy artwork"
                }
            }
        } finally {
            bitmap.recycle()
        }
        return target
    }
}
