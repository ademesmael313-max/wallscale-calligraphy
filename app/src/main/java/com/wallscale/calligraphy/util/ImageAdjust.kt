package com.wallscale.calligraphy.util

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter

/**
 * Brightness/contrast are view adjustments for tracing on a bright screen. They
 * are also baked into exported PDFs so the printed sheet matches the preview.
 *
 * brightness: -100..100 (added to every channel)
 * contrast:   -100..100 (-100 = flat grey, 0 = original, +100 = 2x contrast)
 */
object ImageAdjust {

    fun colorMatrix(brightness: Float, contrast: Float): ColorMatrix {
        val b = brightness.coerceIn(-100f, 100f)
        val c = contrast.coerceIn(-100f, 100f)
        val factor = (100f + c) / 100f
        val translate = b + 128f * (1f - factor)
        return ColorMatrix(
            floatArrayOf(
                factor, 0f, 0f, 0f, translate,
                0f, factor, 0f, 0f, translate,
                0f, 0f, factor, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    fun colorFilter(brightness: Float, contrast: Float): ColorMatrixColorFilter =
        ColorMatrixColorFilter(colorMatrix(brightness, contrast))

    /** Trace mode can optionally push contrast a little further. */
    fun traceMatrix(brightness: Float, contrast: Float, highContrast: Boolean): ColorMatrix =
        if (highContrast) colorMatrix(brightness + 8f, contrast + 35f)
        else colorMatrix(brightness, contrast)
}