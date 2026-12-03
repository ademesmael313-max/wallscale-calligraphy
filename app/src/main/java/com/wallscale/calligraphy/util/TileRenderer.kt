package com.wallscale.calligraphy.util

import android.graphics.Bitmap
import android.graphics.Rect
import com.wallscale.calligraphy.model.CropRect
import com.wallscale.calligraphy.model.RectD
import com.wallscale.calligraphy.model.SourceImage
import com.wallscale.calligraphy.model.Tile
import com.wallscale.calligraphy.model.TilingResult
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Renders the artwork that belongs on one physical sheet.
 *
 * Design space is measured in centimetres from the design's top-left corner;
 * source space is measured in pixels from the cropped image's top-left corner.
 * The mapping is linear, so a sheet's visible artwork is the intersection of its
 * paper rectangle with the design rectangle, transformed into source pixels.
 */
class TileRenderer(private val loader: BitmapLoader) {

    fun renderTile(
        source: SourceImage,
        crop: CropRect?,
        flipHorizontal: Boolean,
        tiling: TilingResult,
        tile: Tile,
        targetMaxDimension: Int
    ): Bitmap? {
        val intersection = tile.designIntersectionCm ?: return null
        if (tiling.designWidthCm <= 0.0 || tiling.designHeightCm <= 0.0) return null

        val cropRect = cropPixels(crop, source)
        val u0 = ((intersection.left - tiling.offsetX) / tiling.designWidthCm).coerceIn(0.0, 1.0)
        val u1 = ((intersection.right - tiling.offsetX) / tiling.designWidthCm).coerceIn(0.0, 1.0)
        val v0 = ((intersection.top - tiling.offsetY) / tiling.designHeightCm).coerceIn(0.0, 1.0)
        val v1 = ((intersection.bottom - tiling.offsetY) / tiling.designHeightCm).coerceIn(0.0, 1.0)
        if (u1 <= u0 || v1 <= v0) return null

        // Horizontal mirroring is applied around the design centre. For a sheet
        // this means sampling the mirrored source interval and flipping the small
        // decoded region, which avoids a full-size mirrored copy.
        val srcLeft: Double
        val srcRight: Double
        if (flipHorizontal) {
            srcLeft = cropRect.right - u1 * cropRect.width
            srcRight = cropRect.right - u0 * cropRect.width
        } else {
            srcLeft = cropRect.left + u0 * cropRect.width
            srcRight = cropRect.left + u1 * cropRect.width
        }
        val srcTop = cropRect.top + v0 * cropRect.height
        val srcBottom = cropRect.top + v1 * cropRect.height

        val sourceRect = Rect(
            floor(srcLeft).toInt().coerceIn(0, source.width - 1),
            floor(srcTop).toInt().coerceIn(0, source.height - 1),
            ceil(srcRight).toInt().coerceIn(1, source.width),
            ceil(srcBottom).toInt().coerceIn(1, source.height)
        )
        if (sourceRect.right <= sourceRect.left || sourceRect.bottom <= sourceRect.top) return null

        val region = loader.decodeRegion(source, sourceRect, targetMaxDimension)
        return if (flipHorizontal) flip(region) else region
    }

    private fun cropPixels(crop: CropRect?, source: SourceImage): RectD {
        val c = if (crop != null && crop.isValid()) crop else CropRect.FULL
        return RectD(
            left = c.left.toDouble() * source.width,
            top = c.top.toDouble() * source.height,
            right = c.right.toDouble() * source.width,
            bottom = c.bottom.toDouble() * source.height
        )
    }

    private fun flip(source: Bitmap): Bitmap {
        val matrix = android.graphics.Matrix().apply { postScale(-1f, 1f) }
        val result = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (result !== source) source.recycle()
        return result
    }
}