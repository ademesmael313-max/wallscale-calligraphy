package com.wallscale.calligraphy.util

import com.wallscale.calligraphy.model.LengthUnit
import com.wallscale.calligraphy.model.PageOrientation
import com.wallscale.calligraphy.model.PaperPreset
import com.wallscale.calligraphy.model.RectD
import com.wallscale.calligraphy.model.ScaleMode
import com.wallscale.calligraphy.model.Tile
import com.wallscale.calligraphy.model.TilingResult
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure, side-effect-free scaling/tiling math.
 *
 * Coordinate system:
 *  - The wall is a rectangle of [TilingResult.wallWidthCm] x
 *    [TilingResult.wallHeightCm] and everything is printed at 1:1 (one cm of
 *    artwork equals one cm on paper), which is what makes screen tracing and wall
 *    transfer accurate. Any width and height is valid, including values that are
 *    not a whole number of sheets.
 *  - Sheets are laid out from the top-left in row-major order to cover the wall.
 *    Adjacent sheets overlap by [TilingResult.overlapCm]; the right/bottom strip
 *    of a sheet slides under its neighbour so tape never covers the strokes.
 *  - Because the sheet grid is quantized, the outer sheets usually finish
 *    partway across the wall. The renderers mark that boundary with a "wall
 *    edge" line, and the grid is anchored to the wall's top-left corner so its
 *    labels are real wall coordinates.
 *  - The wall, together with the artwork centred on it, is centred inside the
 *    quantized paper area, so the outer sheets have symmetric blank margins
 *    instead of one awkwardly narrow edge.
 */
object TilingMath {

    /** Returns the physical sheet size in cm, honouring orientation for presets. */
    fun paperSizeCm(
        preset: PaperPreset,
        orientation: PageOrientation,
        customWidth: Double,
        customHeight: Double,
        customUnit: LengthUnit
    ): Pair<Double, Double> {
        if (preset == PaperPreset.CUSTOM) {
            val w = customUnit.toCm(customWidth).coerceAtLeast(1.0)
            val h = customUnit.toCm(customHeight).coerceAtLeast(1.0)
            return w to h
        }
        var w = preset.widthMm / 10.0
        var h = preset.heightMm / 10.0
        val wantsLandscape = orientation == PageOrientation.LANDSCAPE
        if ((wantsLandscape && w < h) || (!wantsLandscape && w > h)) {
            val tmp = w
            w = h
            h = tmp
        }
        return w to h
    }

    /**
     * @param imageAspect cropped image width / height, or null when no image is loaded.
     * @param croppedSourcePixelWidth width of the cropped source in pixels, for DPI warnings.
     */
    fun compute(
        wallWidthCm: Double,
        wallHeightCm: Double,
        imageAspect: Double?,
        mode: ScaleMode,
        sheetWidthCm: Double,
        sheetHeightCm: Double,
        overlapCm: Double,
        croppedSourcePixelWidth: Int? = null
    ): TilingResult {
        val wallW = wallWidthCm.coerceAtLeast(1.0)
        val wallH = wallHeightCm.coerceAtLeast(1.0)
        val sheetW = sheetWidthCm.coerceAtLeast(1.0)
        val sheetH = sheetHeightCm.coerceAtLeast(1.0)
        // An overlap larger than half a sheet would make the step zero/negative.
        val overlap = overlapCm.coerceIn(0.0, min(sheetW, sheetH) * 0.45)

        // 1. Work out the real-world design size.
        val designW: Double
        val designH: Double
        if (mode == ScaleMode.EXACT_WALL || imageAspect == null || imageAspect <= 0.0) {
            designW = wallW
            designH = wallH
        } else {
            // Contain the image inside the wall without cropping or distorting it.
            val wallAspect = wallW / wallH
            if (imageAspect > wallAspect) {
                designW = wallW
                designH = wallW / imageAspect
            } else {
                designH = wallH
                designW = wallH * imageAspect
            }
        }

        // 2. Quantize the WALL into sheets. A sheet covers [sheetW] cm but the
        //    next sheet starts [sheetW - overlap] cm later, so N sheets cover
        //    N*sheetW - (N-1)*overlap. Any wall size works: when it is not a
        //    whole number of sheets, the outer sheets finish partway across the
        //    wall instead of the wall being nudged to fit the paper.
        val stepX = sheetW - overlap
        val stepY = sheetH - overlap
        val cols = max(1, ceil((wallW - overlap) / stepX - 1e-9).toInt())
        val rows = max(1, ceil((wallH - overlap) / stepY - 1e-9).toInt())

        val totalW = cols * sheetW - (cols - 1) * overlap
        val totalH = rows * sheetH - (rows - 1) * overlap
        val wallLeft = (totalW - wallW) / 2.0
        val wallTop = (totalH - wallH) / 2.0
        val wallRect = RectD(wallLeft, wallTop, wallLeft + wallW, wallTop + wallH)
        // The artwork is centred on the wall so its position is predictable.
        val offsetX = wallLeft + (wallW - designW) / 2.0
        val offsetY = wallTop + (wallH - designH) / 2.0
        val designRect = RectD(offsetX, offsetY, offsetX + designW, offsetY + designH)

        // 3. Build the row-major tile list. Rows are letters (A, B, ...), columns
        //    are numbers (1, 2, ...), so the first sheet is always A1.
        val tiles = ArrayList<Tile>(rows * cols)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val rect = RectD(
                    left = c * stepX,
                    top = r * stepY,
                    right = c * stepX + sheetW,
                    bottom = r * stepY + sheetH
                )
                tiles += Tile(
                    row = r,
                    col = c,
                    label = tileLabel(r, c),
                    rectCm = rect,
                    designIntersectionCm = rect.intersect(designRect)
                )
            }
        }

        val dpi = if (croppedSourcePixelWidth != null && croppedSourcePixelWidth > 0) {
            (croppedSourcePixelWidth / (designW / 2.54)).roundToInt()
        } else {
            null
        }

        return TilingResult(
            wallWidthCm = wallW,
            wallHeightCm = wallH,
            designWidthCm = designW,
            designHeightCm = designH,
            sheetWidthCm = sheetW,
            sheetHeightCm = sheetH,
            overlapCm = overlap,
            rows = rows,
            cols = cols,
            totalTiledWidthCm = totalW,
            totalTiledHeightCm = totalH,
            wallRectCm = wallRect,
            offsetX = offsetX,
            offsetY = offsetY,
            tiles = tiles,
            effectiveDpi = dpi
        )
    }

    /** A, B, ... Z, AA, AB ... */
    fun rowLabel(row: Int): String {
        var n = row + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append('A' + rem)
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    fun tileLabel(row: Int, col: Int): String = rowLabel(row) + (col + 1)

    /** Grid lines are expressed relative to the wall's top-left corner. */
    fun firstGridIndex(startCm: Double, originCm: Double, cellCm: Double): Int =
        floor((startCm - originCm) / cellCm).toInt() - 1

    fun lastGridIndex(endCm: Double, originCm: Double, cellCm: Double): Int =
        ceil((endCm - originCm) / cellCm).toInt() + 1
}