package com.wallscale.calligraphy.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.wallscale.calligraphy.model.CropRect
import com.wallscale.calligraphy.model.RectD
import com.wallscale.calligraphy.model.SourceImage
import com.wallscale.calligraphy.model.Tile
import com.wallscale.calligraphy.model.TilingResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ExportRequest(
    val source: SourceImage?,
    val crop: CropRect?,
    val flipHorizontal: Boolean,
    val brightness: Float,
    val contrast: Float,
    val tiling: TilingResult,
    val gridEnabled: Boolean,
    val gridCellCm: Double,
    val paperLabel: String,
    val overviewBitmap: Bitmap?
)

/**
 * Writes a print-ready PDF:
 *   page 1     assembly map / project summary
 *   page 2..N  one page per sheet at the exact selected paper size
 *
 * PDF user space is points (1/72 inch), so all centimetre geometry is converted
 * with [cmToPt]. Because every sheet is drawn at its physical size, printing at
 * "Actual size / 100%" produces a true 1:1 template.
 */
class PdfExporter(
    private val loader: BitmapLoader = BitmapLoader()
) {
    private val tileRenderer = TileRenderer(loader)

    suspend fun export(
        request: ExportRequest,
        outputFile: File,
        onProgress: (page: Int, total: Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val tiling = request.tiling
        val pageW = cmToPt(tiling.sheetWidthCm).roundToInt().coerceAtLeast(1)
        val pageH = cmToPt(tiling.sheetHeightCm).roundToInt().coerceAtLeast(1)
        val totalPages = tiling.tiles.size + 1
        val document = PdfDocument()

        try {
            // Page 1: overview.
            onProgress(1, totalPages)
            var info = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
            var page = document.startPage(info)
            drawOverview(page.canvas, pageW.toFloat(), pageH.toFloat(), request)
            document.finishPage(page)

            // Pages 2..N: individual sheets.
            tiling.tiles.forEachIndexed { index, tile ->
                if (!currentCoroutineContext().isActive) throw CancellationException("Export cancelled")
                onProgress(index + 2, totalPages)
                info = PdfDocument.PageInfo.Builder(pageW, pageH, index + 2).create()
                page = document.startPage(info)
                drawTilePage(
                    canvas = page.canvas,
                    pageW = pageW.toFloat(),
                    pageH = pageH.toFloat(),
                    request = request,
                    tile = tile,
                    sheetNumber = index + 1,
                    sheetCount = tiling.tiles.size
                )
                document.finishPage(page)
            }

            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use { document.writeTo(it) }
            outputFile
        } catch (t: Throwable) {
            outputFile.delete()
            throw t
        } finally {
            document.close()
        }
    }

    // ------------------------------------------------------------------ overview

    private fun drawOverview(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        request: ExportRequest
    ) {
        val tiling = request.tiling
        canvas.drawColor(Color.WHITE)
        val margin = cmToPt(1.2)
        val titlePaint = textPaint(19f, bold = true, color = Color.rgb(0, 77, 64))
        val bodyPaint = textPaint(9.5f, color = Color.DKGRAY)
        val smallPaint = textPaint(8f, color = Color.GRAY)

        var y = margin + 18f
        canvas.drawText("WallScale Calligraphy - Assembly Map", margin, y, titlePaint)
        y += 22f
        canvas.drawText(
            "Wall: ${fmt(tiling.wallWidthCm)} x ${fmt(tiling.wallHeightCm)} cm   "
                + "Design: ${fmt(tiling.designWidthCm)} x ${fmt(tiling.designHeightCm)} cm",
            margin, y, bodyPaint
        )
        y += 14f
        canvas.drawText(
            "Paper: ${request.paperLabel} (${fmt(tiling.sheetWidthCm)} x ${fmt(tiling.sheetHeightCm)} cm)   "
                + "Grid: ${tiling.cols} columns x ${tiling.rows} rows = ${tiling.sheetCount} sheets",
            margin, y, bodyPaint
        )
        y += 14f
        canvas.drawText(
            "Grid cell: ${fmt(request.gridCellCm)} cm   "
                + "Overlap: ${fmt(tiling.overlapCm * 10)} mm   "
                + "Print scale: 1:1 (Actual size)",
            margin, y, bodyPaint
        )
        y += 18f

        val mapArea = RectF(
            margin,
            y,
            pageW - margin,
            pageH - margin - 20f
        )
        if (mapArea.width() <= 0f || mapArea.height() <= 0f) return

        val scale = min(
            mapArea.width() / tiling.totalTiledWidthCm.toFloat(),
            mapArea.height() / tiling.totalTiledHeightCm.toFloat()
        )
        val mapW = tiling.totalTiledWidthCm.toFloat() * scale
        val mapH = tiling.totalTiledHeightCm.toFloat() * scale
        val mapLeft = mapArea.left + (mapArea.width() - mapW) / 2f
        val mapTop = mapArea.top + (mapArea.height() - mapH) / 2f

        fun x(cm: Double) = mapLeft + (cm * scale).toFloat()
        fun y(cm: Double) = mapTop + (cm * scale).toFloat()

        // Paper area.
        val paperPaint = Paint().apply { color = Color.rgb(245, 245, 245); style = Paint.Style.FILL }
        canvas.drawRect(mapLeft, mapTop, mapLeft + mapW, mapTop + mapH, paperPaint)

        // Artwork thumbnail.
        val designRect = RectF(
            x(tiling.offsetX),
            y(tiling.offsetY),
            x(tiling.offsetX + tiling.designWidthCm),
            y(tiling.offsetY + tiling.designHeightCm)
        )
        val imagePaint = imagePaint(request.brightness, request.contrast)
        val overview = request.overviewBitmap
        if (overview != null && !overview.isRecycled) {
            canvas.drawBitmap(overview, null, designRect, imagePaint)
        } else {
            canvas.drawRect(designRect, Paint().apply { color = Color.LTGRAY })
            canvas.drawText("No image", designRect.centerX(), designRect.centerY(), bodyPaint)
        }

        // Design boundary and tile rectangles.
        val designStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            color = Color.rgb(0, 105, 92)
        }
        canvas.drawRect(designRect, designStroke)

        val tileStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            color = Color.rgb(90, 90, 90)
        }
        val tileLabelPaint = textPaint(8f, bold = true, color = Color.rgb(33, 33, 33))
        for (tile in tiling.tiles) {
            val r = RectF(
                x(tile.rectCm.left),
                y(tile.rectCm.top),
                x(tile.rectCm.right),
                y(tile.rectCm.bottom)
            )
            canvas.drawRect(r, tileStroke)
            val labelSize = (min(r.width(), r.height()) * 0.22f).coerceIn(5f, 15f)
            tileLabelPaint.textSize = labelSize
            val labelW = tileLabelPaint.measureText(tile.label)
            canvas.drawText(
                tile.label,
                r.centerX() - labelW / 2f,
                r.centerY() + labelSize / 3f,
                tileLabelPaint
            )
        }

        // Column numbers and row letters make the assembly order unambiguous.
        val headerPaint = textPaint(7f, color = Color.GRAY)
        for (c in 0 until tiling.cols) {
            val tile = tiling.tiles[c]
            val cx = x(tile.rectCm.left + tile.rectCm.width / 2)
            canvas.drawText("${c + 1}", cx - 2f, mapTop - 4f, headerPaint)
        }
        for (r in 0 until tiling.rows) {
            val tile = tiling.tiles[r * tiling.cols]
            val cy = y(tile.rectCm.top + tile.rectCm.height / 2)
            canvas.drawText(TilingMath.rowLabel(r), mapLeft - 12f, cy, headerPaint)
        }

        canvas.drawText(
            "A1 is top-left. Print every sheet at Actual size / 100%. " +
                "Join the shaded right/bottom strips under the next sheet.",
            margin,
            pageH - margin,
            smallPaint
        )
    }

    // ------------------------------------------------------------------ tile page

    private fun drawTilePage(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        request: ExportRequest,
        tile: Tile,
        sheetNumber: Int,
        sheetCount: Int
    ) {
        val tiling = request.tiling
        canvas.drawColor(Color.WHITE)
        val imagePaint = imagePaint(request.brightness, request.contrast)

        // 1. Artwork for this sheet. Decode only the needed source region at a
        //    print-appropriate resolution (roughly 150-200 DPI, capped for RAM).
        val intersection = tile.designIntersectionCm
        if (request.source != null && intersection != null) {
            val maxSideCm = max(intersection.width, intersection.height)
            val dpi = if (maxSideCm > 40.0) 150 else 200
            val target = ((maxSideCm / 2.54) * dpi).roundToInt().coerceIn(1024, 3500)
            val tileBitmap = tileRenderer.renderTile(
                source = request.source,
                crop = request.crop,
                flipHorizontal = request.flipHorizontal,
                tiling = tiling,
                tile = tile,
                targetMaxDimension = target
            )
            if (tileBitmap != null) {
                val dst = RectF(
                    cmToPt(intersection.left - tile.rectCm.left),
                    cmToPt(intersection.top - tile.rectCm.top),
                    cmToPt(intersection.right - tile.rectCm.left),
                    cmToPt(intersection.bottom - tile.rectCm.top)
                )
                canvas.save()
                canvas.clipRect(0f, 0f, pageW, pageH)
                try {
                    canvas.drawBitmap(tileBitmap, null, dst, imagePaint)
                } finally {
                    canvas.restore()
                    // Each page is independent. Release its native pixel buffer now
                    // rather than retaining one bitmap per page until the export ends.
                    tileBitmap.recycle()
                }
            }

            // Mark the true design boundary so the outer blank margins are clear.
            val boundary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
                color = Color.rgb(0, 105, 92)
            }
            canvas.drawRect(
                cmToPt(tiling.offsetX - tile.rectCm.left),
                cmToPt(tiling.offsetY - tile.rectCm.top),
                cmToPt(tiling.offsetX + tiling.designWidthCm - tile.rectCm.left),
                cmToPt(tiling.offsetY + tiling.designHeightCm - tile.rectCm.top),
                boundary
            )
        }

        // 2. Real-world grid (5 cm/10 cm/etc.) with centimetre labels.
        if (request.gridEnabled && request.gridCellCm > 0.0) {
            drawGrid(canvas, pageW, pageH, request, tile)
        }

        // 3. Overlap strips, registration marks, tile label, scale note.
        drawOverlapGuides(canvas, pageW, pageH, tiling.overlapCm)
        drawRegistrationMarks(canvas, pageW, pageH)
        drawTileLabels(canvas, pageW, pageH, request, tile, sheetNumber, sheetCount)
    }

    private fun drawGrid(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        request: ExportRequest,
        tile: Tile
    ) {
        val tiling = request.tiling
        val cell = request.gridCellCm.coerceAtLeast(0.5)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.45f
            color = Color.argb(125, 0, 105, 92)
        }
        val labelPaint = textPaint(6f, color = Color.argb(190, 0, 77, 64))

        val firstCol = TilingMath.firstGridIndex(tile.rectCm.left, tiling.offsetX, cell)
        val lastCol = TilingMath.lastGridIndex(tile.rectCm.right, tiling.offsetX, cell)
        for (n in firstCol..lastCol) {
            val designX = tiling.offsetX + n * cell
            val px = cmToPt(designX - tile.rectCm.left)
            if (px in 0f..pageW) {
                canvas.drawLine(px, 0f, px, pageH, linePaint)
                canvas.drawText(fmt(n * cell), px + 2f, 8f, labelPaint)
            }
        }

        val firstRow = TilingMath.firstGridIndex(tile.rectCm.top, tiling.offsetY, cell)
        val lastRow = TilingMath.lastGridIndex(tile.rectCm.bottom, tiling.offsetY, cell)
        for (n in firstRow..lastRow) {
            val designY = tiling.offsetY + n * cell
            val py = cmToPt(designY - tile.rectCm.top)
            if (py in 0f..pageH) {
                canvas.drawLine(0f, py, pageW, py, linePaint)
                canvas.drawText(fmt(n * cell), 2f, py - 2f, labelPaint)
            }
        }
    }

    private fun drawOverlapGuides(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        overlapCm: Double
    ) {
        if (overlapCm <= 0.01) return
        val overlap = cmToPt(overlapCm)
        val shade = Paint().apply {
            style = Paint.Style.FILL
            color = Color.argb(26, 0, 137, 123)
        }
        // Right and bottom strips slide under the neighbouring sheet.
        canvas.drawRect(pageW - overlap, 0f, pageW, pageH, shade)
        canvas.drawRect(0f, pageH - overlap, pageW - overlap, pageH, shade)

        val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = Color.rgb(0, 137, 123)
            pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
        canvas.drawLine(pageW - overlap, 0f, pageW - overlap, pageH, dash)
        canvas.drawLine(0f, pageH - overlap, pageW, pageH - overlap, dash)

        val label = textPaint(6f, color = Color.rgb(0, 105, 92))
        canvas.drawText(
            "${fmt(overlapCm * 10)} mm",
            pageW - overlap + 2f,
            pageH - 5f,
            label
        )
    }

    private fun drawRegistrationMarks(canvas: Canvas, pageW: Float, pageH: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
            color = Color.DKGRAY
        }
        val margin = cmToPt(0.5)
        val arm = cmToPt(0.3)
        val points = listOf(
            margin to margin,
            pageW - margin to margin,
            margin to pageH - margin,
            pageW - margin to pageH - margin,
            pageW / 2f to margin,
            pageW / 2f to pageH - margin,
            margin to pageH / 2f,
            pageW - margin to pageH / 2f
        )
        for ((x, y) in points) {
            canvas.drawLine(x - arm, y, x + arm, y, paint)
            canvas.drawLine(x, y - arm, x, y + arm, paint)
        }
    }

    private fun drawTileLabels(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        request: ExportRequest,
        tile: Tile,
        sheetNumber: Int,
        sheetCount: Int
    ) {
        val tiling = request.tiling
        val titlePaint = textPaint(16f, bold = true, color = Color.rgb(0, 77, 64))
        val subPaint = textPaint(7f, color = Color.DKGRAY)
        val tinyPaint = textPaint(6.5f, color = Color.GRAY)

        val pad = cmToPt(0.16)
        val left = cmToPt(0.4)
        val top = cmToPt(0.4)
        val subtitle = "${request.paperLabel} · ${fmt(tiling.sheetWidthCm)} x ${fmt(tiling.sheetHeightCm)} cm"
        val boxW = max(titlePaint.measureText(tile.label), subPaint.measureText(subtitle)) + pad * 2
        val boxH = 20f + 10f + pad * 2
        val box = RectF(left, top, left + boxW, top + boxH)
        canvas.drawRoundRect(
            box,
            4f,
            4f,
            Paint().apply { color = Color.argb(235, 255, 255, 255) }
        )
        canvas.drawText(tile.label, box.left + pad, box.top + pad + 15f, titlePaint)
        canvas.drawText(subtitle, box.left + pad, box.top + pad + 26f, subPaint)

        val scaleText = "Scale 1:1 · grid ${fmt(request.gridCellCm)} cm · wall " +
            "${fmt(tiling.wallWidthCm)} x ${fmt(tiling.wallHeightCm)} cm"
        val scaleW = tinyPaint.measureText(scaleText) + pad * 2
        val scaleBox = RectF(
            left,
            pageH - cmToPt(0.4) - 12f - pad,
            left + scaleW,
            pageH - cmToPt(0.4)
        )
        canvas.drawRoundRect(
            scaleBox,
            3f,
            3f,
            Paint().apply { color = Color.argb(225, 255, 255, 255) }
        )
        canvas.drawText(scaleText, scaleBox.left + pad, scaleBox.bottom - pad - 2f, tinyPaint)

        val countText = "$sheetNumber / $sheetCount"
        val countW = tinyPaint.measureText(countText)
        canvas.drawText(
            countText,
            pageW - cmToPt(0.4) - countW,
            pageH - cmToPt(0.4) - 2f,
            tinyPaint
        )
    }

    // ------------------------------------------------------------------ helpers

    private fun imagePaint(brightness: Float, contrast: Float): Paint = Paint().apply {
        isAntiAlias = true
        isFilterBitmap = true
        colorFilter = ImageAdjust.colorFilter(brightness, contrast)
    }

    private fun textPaint(sizePt: Float, bold: Boolean = false, color: Int = Color.BLACK): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePt
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

    private fun cmToPt(cm: Double): Float = (cm * 72.0 / 2.54).toFloat()

    private fun fmt(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }
}