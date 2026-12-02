package com.wallscale.calligraphy.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import com.wallscale.calligraphy.model.CropRect
import com.wallscale.calligraphy.model.SourceImage
import java.io.File
import kotlin.math.ceil
import kotlin.math.max

/**
 * Memory-safe image access.
 *
 * The original file is never decoded at full resolution for the UI. The preview
 * uses a sampled decode (long edge <= ~2K), while PDF/trace tiles use
 * [BitmapRegionDecoder] so a single A2 sheet only allocates the pixels it needs.
 *
 * All public coordinates are in the EXIF-oriented image space, which is also the
 * space used by the crop UI. Region decoding maps an oriented rectangle back to
 * the raw sensor rectangle, decodes it, then rotates the small region into the
 * oriented space.
 */
class BitmapLoader {

    fun readSource(file: File): SourceImage {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unsupported or corrupt image" }

        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val swapsAxes = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE

        return SourceImage(
            path = file.absolutePath,
            width = if (swapsAxes) bounds.outHeight else bounds.outWidth,
            height = if (swapsAxes) bounds.outWidth else bounds.outHeight,
            exifOrientation = orientation
        )
    }

    /** Full oriented image, downsampled for the crop editor. */
    fun decodeFullForCrop(source: SourceImage, maxDimension: Int = 1800): Bitmap {
        val raw = decodeSampled(source.path, maxDimension)
        return orient(raw, source.exifOrientation)
    }

    /** Cropped, flipped preview used by the live grid and the PDF overview. */
    fun decodePreview(
        source: SourceImage,
        crop: CropRect?,
        flipHorizontal: Boolean,
        maxDimension: Int = 1800
    ): Bitmap {
        val raw = decodeSampled(source.path, maxDimension)
        val oriented = orient(raw, source.exifOrientation)

        val cropped = if (crop != null && crop.isValid()) {
            val x = (crop.left * oriented.width).toInt().coerceIn(0, oriented.width - 1)
            val y = (crop.top * oriented.height).toInt().coerceIn(0, oriented.height - 1)
            val right = (crop.right * oriented.width).toInt().coerceIn(x + 1, oriented.width)
            val bottom = (crop.bottom * oriented.height).toInt().coerceIn(y + 1, oriented.height)
            Bitmap.createBitmap(oriented, x, y, right - x, bottom - y)
        } else {
            oriented
        }
        if (cropped !== oriented && oriented !== raw) oriented.recycle()

        return if (flipHorizontal) flip(cropped) else cropped
    }

    /**
     * Decodes [orientedRect] (pixels in oriented space) at roughly
     * [targetMaxDimension] pixels on its long edge, returning an oriented bitmap.
     */
    fun decodeRegion(
        source: SourceImage,
        orientedRect: Rect,
        targetMaxDimension: Int
    ): Bitmap {
        val clamped = Rect(
            orientedRect.left.coerceIn(0, source.width - 1),
            orientedRect.top.coerceIn(0, source.height - 1),
            orientedRect.right.coerceIn(1, source.width),
            orientedRect.bottom.coerceIn(1, source.height)
        )
        if (clamped.right <= clamped.left || clamped.bottom <= clamped.top) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }

        val rawW = if (swapsAxes(source.exifOrientation)) source.height else source.width
        val rawH = if (swapsAxes(source.exifOrientation)) source.width else source.height
        val rawRect = inverseOrientationRect(clamped, source.exifOrientation, rawW, rawH)

        var sample = 1
        while (
            ceil(rawRect.width().toDouble() / sample) > targetMaxDimension ||
            ceil(rawRect.height().toDouble() / sample) > targetMaxDimension
        ) {
            sample *= 2
        }

        var decoder: BitmapRegionDecoder? = null
        return try {
            decoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BitmapRegionDecoder.newInstance(File(source.path))
            } else {
                @Suppress("DEPRECATION")
                BitmapRegionDecoder.newInstance(source.path, false)
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawRegion = decoder.decodeRegion(rawRect, options)
                ?: throw IllegalStateException("Region decode returned null")
            orient(rawRegion, source.exifOrientation)
        } catch (_: Exception) {
            // Some formats/devices do not support region decoding. Fall back to a
            // sampled full decode and crop; still bounded, never full-res OOM.
            decodeRegionFallback(source, clamped, targetMaxDimension)
        } finally {
            @Suppress("DEPRECATION")
            decoder?.recycle()
        }
    }

    private fun decodeRegionFallback(
        source: SourceImage,
        orientedRect: Rect,
        targetMaxDimension: Int
    ): Bitmap {
        val regionLong = max(orientedRect.width(), orientedRect.height()).coerceAtLeast(1)
        val fullLong = max(source.width, source.height)
        val desiredFullLong = (targetMaxDimension.toLong() * fullLong / regionLong)
            .toInt().coerceIn(targetMaxDimension, 8192)
        val raw = decodeSampled(source.path, desiredFullLong)
        val oriented = orient(raw, source.exifOrientation)
        val scaleX = oriented.width.toFloat() / source.width
        val scaleY = oriented.height.toFloat() / source.height
        val x = (orientedRect.left * scaleX).toInt().coerceIn(0, oriented.width - 1)
        val y = (orientedRect.top * scaleY).toInt().coerceIn(0, oriented.height - 1)
        val right = (orientedRect.right * scaleX).toInt().coerceIn(x + 1, oriented.width)
        val bottom = (orientedRect.bottom * scaleY).toInt().coerceIn(y + 1, oriented.height)
        return Bitmap.createBitmap(oriented, x, y, right - x, bottom - y)
    }

    private fun decodeSampled(path: String, maxDimension: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, options)
            ?: throw IllegalStateException("Could not decode image")
    }

    /** Rotates/flips a decoded bitmap into EXIF-oriented space. */
    private fun orient(source: Bitmap, orientation: Int): Bitmap {
        if (orientation == ExifInterface.ORIENTATION_NORMAL ||
            orientation == ExifInterface.ORIENTATION_UNDEFINED
        ) {
            return source
        }
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                matrix.postScale(-1f, 1f)
                matrix.postTranslate(w, 0f)
            }
            ExifInterface.ORIENTATION_ROTATE_180 -> {
                matrix.postScale(-1f, -1f)
                matrix.postTranslate(w, h)
            }
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.postScale(1f, -1f)
                matrix.postTranslate(0f, h)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setValues(floatArrayOf(0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f))
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> {
                matrix.setValues(floatArrayOf(0f, -1f, h, 1f, 0f, 0f, 0f, 0f, 1f))
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setValues(floatArrayOf(0f, -1f, h, -1f, 0f, w, 0f, 0f, 1f))
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> {
                matrix.setValues(floatArrayOf(0f, 1f, 0f, -1f, 0f, w, 0f, 0f, 1f))
            }
            else -> return source
        }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (rotated !== source) source.recycle()
        return rotated
    }

    private fun flip(source: Bitmap): Bitmap {
        val matrix = Matrix().apply { postScale(-1f, 1f) }
        val flipped = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (flipped !== source) source.recycle()
        return flipped
    }

    private fun swapsAxes(orientation: Int): Boolean = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90,
        ExifInterface.ORIENTATION_ROTATE_270,
        ExifInterface.ORIENTATION_TRANSPOSE,
        ExifInterface.ORIENTATION_TRANSVERSE -> true
        else -> false
    }

    /**
     * Maps an axis-aligned rectangle from oriented space back to raw sensor space.
     * Rotations are multiples of 90 degrees, so the result stays axis-aligned.
     */
    private fun inverseOrientationRect(rect: Rect, orientation: Int, rawW: Int, rawH: Int): Rect {
        val x0 = rect.left.toDouble()
        val y0 = rect.top.toDouble()
        val x1 = rect.right.toDouble()
        val y1 = rect.bottom.toDouble()
        val w = rawW.toDouble()
        val h = rawH.toDouble()

        val out = when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL ->
                doubleArrayOf(w - x1, y0, w - x0, y1)
            ExifInterface.ORIENTATION_ROTATE_180 ->
                doubleArrayOf(w - x1, h - y1, w - x0, h - y0)
            ExifInterface.ORIENTATION_FLIP_VERTICAL ->
                doubleArrayOf(x0, h - y1, x1, h - y0)
            ExifInterface.ORIENTATION_TRANSPOSE ->
                doubleArrayOf(y0, x0, y1, x1)
            ExifInterface.ORIENTATION_ROTATE_90 ->
                doubleArrayOf(y0, h - x1, y1, h - x0)
            ExifInterface.ORIENTATION_TRANSVERSE ->
                doubleArrayOf(w - y1, h - x1, w - y0, h - x0)
            ExifInterface.ORIENTATION_ROTATE_270 ->
                doubleArrayOf(w - y1, x0, w - y0, x1)
            else -> doubleArrayOf(x0, y0, x1, y1)
        }

        val left = kotlin.math.floor(out[0]).toInt().coerceIn(0, rawW - 1)
        val top = kotlin.math.floor(out[1]).toInt().coerceIn(0, rawH - 1)
        val right = kotlin.math.ceil(out[2]).toInt().coerceIn(left + 1, rawW)
        val bottom = kotlin.math.ceil(out[3]).toInt().coerceIn(top + 1, rawH)
        return Rect(left, top, right, bottom)
    }
}