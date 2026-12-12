package com.wallscale.calligraphy.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.wallscale.calligraphy.QuranicSampleCatalog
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
import kotlin.math.abs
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
 *   page 1       assembly map / project summary
 *   optional page 2  required Tanzil source notice for Qur'anic artwork
 *   next page    physical print-scale calibration check
 *   remaining pages  one page per sheet at the exact selected paper size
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
        val hasTanzilNotice = request.source?.attribution?.contains("Tanzil Quran Text") == true
        val noticePageCount = if (hasTanzilNotice) 1 else 0
        val calibrationPageNumber = 2 + noticePageCount
        val tilePageOffset = 2 + noticePageCount
        val totalPages = tiling.tiles.size + tilePageOffset
        val document = PdfDocument()

        try {
            // Page 1: overview.
            onProgress(1, totalPages)
            var info = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
            var page = document.startPage(info)
            drawOverview(page.canvas, pageW.toFloat(), pageH.toFloat(), request)
            document.finishPage(page)

            if (hasTanzilNotice) {
                onProgress(2, totalPages)
                // Keep the legal page legible even when a tiny custom tracing sheet is selected.
                val noticeW = max(pageW, cmToPt(21.0).roundToInt())
                val noticeH = max(pageH, cmToPt(29.7).roundToInt())
                info = PdfDocument.PageInfo.Builder(noticeW, noticeH, 2).create()
                page = document.startPage(info)
                drawTanzilNotice(page.canvas, noticeW.toFloat(), noticeH.toFloat())
                document.finishPage(page)
            }

            onProgress(calibrationPageNumber, totalPages)
            info = PdfDocument.PageInfo.Builder(pageW, pageH, calibrationPageNumber).create()
            page = document.startPage(info)
            drawCalibrationPage(page.canvas, pageW.toFloat(), pageH.toFloat())
            document.finishPage(page)

            // Individual sheets follow the overview, legal notice (if any), and calibration page.
            tiling.tiles.forEachIndexed { index, tile ->
                if (!currentCoroutineContext().isActive) throw CancellationException("Export cancelled")
                val pageNumber = index + tilePageOffset + 1
                onProgress(pageNumber, totalPages)
                info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create()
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

        // The quantized sheet grid overshoots the wall, so show where it ends.
        val wallRect = RectF(
            x(tiling.wallRectCm.left),
            y(tiling.wallRectCm.top),
            x(tiling.wallRectCm.right),
            y(tiling.wallRectCm.bottom)
        )
        val wallStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = Color.rgb(230, 81, 0)
            pathEffect = DashPathEffect(floatArrayOf(7f, 4f), 0f)
        }
        canvas.drawRect(wallRect, wallStroke)
        val wallTag = "WALL EDGE"
        val wallLabel = textPaint(7f, bold = true, color = Color.rgb(230, 81, 0))
        canvas.drawRoundRect(
            wallRect.left + 2f,
            wallRect.top + 2f,
            wallRect.left + wallLabel.measureText(wallTag) + 7f,
            wallRect.top + 13f,
            3f,
            3f,
            Paint().apply { color = Color.argb(235, 255, 255, 255) }
        )
        canvas.drawText(wallTag, wallRect.left + 4.5f, wallRect.top + 10.5f, wallLabel)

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
            "Wall coordinates (cm): 0 to ${fmt(tiling.wallWidthCm)} left to right, " +
                "0 to ${fmt(tiling.wallHeightCm)} top to bottom, measured from the " +
                "wall's top-left corner. The dashed orange line is the WALL EDGE.",
            margin,
            pageH - margin - 10f,
            smallPaint
        )
        canvas.drawText(
            "A1 is top-left. Print every sheet at Actual size / 100%. " +
                "Join the shaded right/bottom strips under the next sheet.",
            margin,
            pageH - margin,
            smallPaint
        )
    }

    /** A physical square verifies the print dialog has not silently scaled the PDF. */
    private fun drawCalibrationPage(canvas: Canvas, pageW: Float, pageH: Float) {
        canvas.drawColor(Color.WHITE)
        val margin = cmToPt(1.2)
        val title = textPaint(17f, bold = true, color = Color.rgb(0, 77, 64))
        val body = textPaint(10f, color = Color.DKGRAY)
        val small = textPaint(8.5f, color = Color.GRAY)
        canvas.drawText("Print scale check", margin, margin + 20f, title)
        canvas.drawText("Print at Actual size / 100% — do not use Fit to page.", margin, margin + 40f, body)

        val oneCm = cmToPt(1.0)
        val side = min(cmToPt(10.0), min(pageW, pageH) - cmToPt(3.2)).coerceAtLeast(cmToPt(2.0))
        val sideCm = side / oneCm
        val left = (pageW - side) / 2f
        val top = pageH * .34f
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(left, top, left + side, top + side, stroke)
        val label = "Measure this square: ${fmt(sideCm.toDouble())} × ${fmt(sideCm.toDouble())} cm"
        canvas.drawText(label, (pageW - body.measureText(label)) / 2f, top - cmToPt(.45), body)

        val rulerY = top + side + cmToPt(1.3)
        val rulerLeft = (pageW - side) / 2f
        canvas.drawLine(rulerLeft, rulerY, rulerLeft + side, rulerY, stroke)
        val ticks = 10
        for (i in 0..ticks) {
            val x = rulerLeft + side * i / ticks
            val tick = if (i % 5 == 0) cmToPt(.35) else cmToPt(.18)
            canvas.drawLine(x, rulerY - tick, x, rulerY + tick, stroke)
        }
        val rulerText = "Ruler length: ${fmt(sideCm.toDouble())} cm"
        canvas.drawText(rulerText, (pageW - body.measureText(rulerText)) / 2f, rulerY + cmToPt(.9), body)
        canvas.drawText("If the measurement is wrong, check printer scaling before printing all tiles.", margin, pageH - margin - 12f, small)
        canvas.drawText("This calibration page is a guide; the tile pages follow at the same 1:1 scale.", margin, pageH - margin, small)
    }

    /** Tanzil requires the full verbatim-text notice in files containing the ayah text. */
    private fun drawTanzilNotice(canvas: Canvas, pageW: Float, pageH: Float) {
        canvas.drawColor(Color.WHITE)
        val margin = cmToPt(1.4)
        val title = textPaint(14f, bold = true, color = Color.rgb(0, 77, 64))
        val body = textPaint(8f, color = Color.DKGRAY)
        canvas.drawText("Qur'anic text source and terms", margin, margin + 18f, title)
        canvas.drawText("Tanzil Quran Text (Uthmani, Version 1.1) · https://tanzil.net/", margin, margin + 34f, body)

        val maxWidth = pageW - margin * 2f
        var y = margin + 55f
        val lineHeight = 11f
        for (paragraph in QuranicSampleCatalog.copyrightNotice.lines()) {
            if (paragraph.isBlank()) {
                y += lineHeight * 0.6f
                continue
            }
            var line = ""
            for (word in paragraph.trim().split(Regex("\\s+"))) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (line.isNotEmpty() && body.measureText(candidate) > maxWidth) {
                    canvas.drawText(line, margin, y, body)
                    y += lineHeight
                    line = word
                } else {
                    line = candidate
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line, margin, y, body)
                y += lineHeight
            }
        }
        canvas.drawText("Selected ayah text reproduced verbatim; no wording or diacritics altered.", margin, pageH - margin, body)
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

            // Mark the artwork boundary, but only when it differs from the wall:
            // in "fit whole design" mode the blank wall margin starts here.
            val wallRect = tiling.wallRectCm
            val designRectCm = tiling.designRectCm
            val designMatchesWall = abs(designRectCm.left - wallRect.left) < 0.05 &&
                abs(designRectCm.top - wallRect.top) < 0.05 &&
                abs(designRectCm.width - wallRect.width) < 0.05 &&
                abs(designRectCm.height - wallRect.height) < 0.05
            if (!designMatchesWall) {
                val boundary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.1f
                    color = Color.rgb(0, 105, 92)
                    pathEffect = DashPathEffect(floatArrayOf(5f, 3f), 0f)
                }
                canvas.drawRect(
                    cmToPt(designRectCm.left - tile.rectCm.left),
                    cmToPt(designRectCm.top - tile.rectCm.top),
                    cmToPt(designRectCm.right - tile.rectCm.left),
                    cmToPt(designRectCm.bottom - tile.rectCm.top),
                    boundary
                )
            }
        }

        // 2. Real-world grid (5 cm/10 cm/etc.) anchored to the wall corner.
        if (request.gridEnabled && request.gridCellCm > 0.0) {
            drawGrid(canvas, pageW, pageH, request, tile)
        }

        // 3. Wall edge, where the quantized sheet grid overshoots the wall.
        drawWallEdges(canvas, pageW, pageH, request, tile)

        // 4. Overlap strips, registration marks, tile label, scale note.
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
        val wall = tiling.wallRectCm
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.45f
            color = Color.argb(125, 0, 105, 92)
        }
        val labelPaint = textPaint(6f, color = Color.argb(190, 0, 77, 64))

        // The grid is anchored to the wall's top-left corner, so the labels are
        // real wall coordinates (0, 5, 10, ...) even on a partial edge sheet.
        // Lines are clipped to the wall so blank paper stays uncluttered.
        fun xOf(cm: Double): Float = cmToPt((cm - tile.rectCm.left).coerceIn(0.0, tile.rectCm.width))
        fun yOf(cm: Double): Float = cmToPt((cm - tile.rectCm.top).coerceIn(0.0, tile.rectCm.height))

        val firstCol = TilingMath.firstGridIndex(tile.rectCm.left, wall.left, cell)
        val lastCol = TilingMath.lastGridIndex(tile.rectCm.right, wall.left, cell)
        for (n in firstCol..lastCol) {
            val wallX = wall.left + n * cell
            if (wallX < wall.left - 1e-6 || wallX > wall.right + 1e-6) continue
            if (wallX < tile.rectCm.left - 1e-6 || wallX > tile.rectCm.right + 1e-6) continue
            val px = cmToPt(wallX - tile.rectCm.left)
            canvas.drawLine(px, yOf(wall.top), px, yOf(wall.bottom), linePaint)
            val labelY = (yOf(wall.top) + 8f).coerceAtMost(pageH - 4f)
            canvas.drawText(fmt(n * cell), px + 2f, labelY, labelPaint)
        }

        val firstRow = TilingMath.firstGridIndex(tile.rectCm.top, wall.top, cell)
        val lastRow = TilingMath.lastGridIndex(tile.rectCm.bottom, wall.top, cell)
        for (n in firstRow..lastRow) {
            val wallY = wall.top + n * cell
            if (wallY < wall.top - 1e-6 || wallY > wall.bottom + 1e-6) continue
            if (wallY < tile.rectCm.top - 1e-6 || wallY > tile.rectCm.bottom + 1e-6) continue
            val py = cmToPt(wallY - tile.rectCm.top)
            canvas.drawLine(xOf(wall.left), py, xOf(wall.right), py, linePaint)
            val labelX = xOf(wall.left) + 2f
            val labelY = if (py > 12f) py - 2f else py + 8f
            canvas.drawText(fmt(n * cell), labelX, labelY, labelPaint)
        }
    }

    /**
     * Marks where the real wall ends on this sheet. The sheet grid is quantized,
     * so the outer sheets usually finish partway across the wall instead of on a
     * sheet edge; this dashed line and its label give the exact position.
     */
    private fun drawWallEdges(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        request: ExportRequest,
        tile: Tile
    ) {
        val tiling = request.tiling
        val wall = tiling.wallRectCm
        val rect = tile.rectCm
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.rgb(230, 81, 0)
            pathEffect = DashPathEffect(floatArrayOf(8f, 4f), 0f)
        }
        val text = textPaint(7f, bold = true, color = Color.rgb(230, 81, 0))
        val pill = Paint().apply { color = Color.argb(240, 255, 255, 255) }

        fun vertical(wallX: Double, caption: String) {
            val xCm = wallX - rect.left
            if (xCm < -1e-6 || xCm > rect.width + 1e-6) return
            val px = cmToPt(xCm)
            canvas.drawLine(px, 0f, px, pageH, line)
            drawEdgeLabel(canvas, pageW, pageH, px, pageH * 0.4f, caption, text, pill)
        }

        fun horizontal(wallY: Double, caption: String) {
            val yCm = wallY - rect.top
            if (yCm < -1e-6 || yCm > rect.height + 1e-6) return
            val py = cmToPt(yCm)
            canvas.drawLine(0f, py, pageW, py, line)
            drawEdgeLabel(canvas, pageW, pageH, pageW / 2f, py, caption, text, pill)
        }

        vertical(wall.left, "WALL EDGE \u00b7 X 0 cm")
        vertical(wall.right, "WALL EDGE \u00b7 X ${fmt(tiling.wallWidthCm)} cm")
        horizontal(wall.top, "WALL EDGE \u00b7 Y 0 cm")
        horizontal(wall.bottom, "WALL EDGE \u00b7 Y ${fmt(tiling.wallHeightCm)} cm")
    }

    private fun drawEdgeLabel(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        anchorX: Float,
        anchorY: Float,
        caption: String,
        text: Paint,
        pill: Paint
    ) {
        val pad = 2.5f
        val w = text.measureText(caption) + pad * 2
        val h = text.textSize + pad * 2
        var left = anchorX + 4f
        if (left + w > pageW - 2f) left = anchorX - w - 4f
        val top = (anchorY - h / 2f).coerceIn(2f, pageH - h - 2f)
        canvas.drawRoundRect(RectF(left, top, left + w, top + h), 3f, 3f, pill)
        canvas.drawText(caption, left + pad, top + h - pad - 1f, text)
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