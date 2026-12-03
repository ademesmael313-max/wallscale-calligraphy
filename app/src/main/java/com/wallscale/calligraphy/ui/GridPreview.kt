package com.wallscale.calligraphy.ui

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF as AndroidRectF
import com.wallscale.calligraphy.util.ImageAdjust
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wallscale.calligraphy.model.TilingResult
import com.wallscale.calligraphy.util.TilingMath
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Live preview of the complete tiled paper area.
 *
 * The same cm-space model used by the PDF is mapped into the canvas, so the
 * number of sheets, labels and grid lines update instantly while the user types.
 */
@Composable
fun GridPreview(
    bitmap: Bitmap?,
    tiling: TilingResult,
    gridEnabled: Boolean,
    gridCellCm: Double,
    brightness: Float = 0f,
    contrast: Float = 0f,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF15201E))
    ) {
        val totalW = tiling.totalTiledWidthCm
        val totalH = tiling.totalTiledHeightCm
        if (totalW <= 0.0 || totalH <= 0.0) return@Canvas

        val scale = min(size.width / totalW.toFloat(), size.height / totalH.toFloat())
        val mapLeft = (size.width - totalW.toFloat() * scale) / 2f
        val mapTop = (size.height - totalH.toFloat() * scale) / 2f
        fun x(cm: Double) = mapLeft + (cm * scale).toFloat()
        fun y(cm: Double) = mapTop + (cm * scale).toFloat()

        // Paper area.
        drawRect(
            color = Color(0xFFF5F5F5),
            topLeft = Offset(mapLeft, mapTop),
            size = Size(totalW.toFloat() * scale, totalH.toFloat() * scale)
        )

        // Wall edges: the sheet grid finishes partway across the wall, so this
        // dashed orange rectangle is where the real wall ends.
        val wallRect = tiling.wallRectCm
        drawRect(
            color = Color(0xFFE65100),
            topLeft = Offset(x(wallRect.left), y(wallRect.top)),
            size = Size(
                (wallRect.width * scale).toFloat(),
                (wallRect.height * scale).toFloat()
            ),
            style = Stroke(
                width = 2f,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(9f * density, 6f * density)
                )
            )
        )
        val designRect = tiling.designRectCm
        val designTopLeft = Offset(x(designRect.left), y(designRect.top))
        val designSize = Size(
            (designRect.width * scale).toFloat(),
            (designRect.height * scale).toFloat()
        )
        if (bitmap != null && !bitmap.isRecycled && designSize.width >= 1f && designSize.height >= 1f) {
            drawContext.canvas.nativeCanvas.drawBitmap(
                bitmap,
                null,
                AndroidRectF(
                    designTopLeft.x,
                    designTopLeft.y,
                    designTopLeft.x + designSize.width,
                    designTopLeft.y + designSize.height
                ),
                AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ImageAdjust.colorFilter(brightness, contrast)
                }
            )
        } else {
            drawRect(
                color = Color(0xFFD7DEDD),
                topLeft = designTopLeft,
                size = designSize
            )
            drawContext.canvas.nativeCanvas.drawText(
                "Choose an image to preview",
                designTopLeft.x + designSize.width / 2f -
                    AndroidPaint().apply { textSize = 12f }.measureText("Choose an image to preview") / 2f,
                designTopLeft.y + designSize.height / 2f,
                AndroidPaint().apply {
                    color = android.graphics.Color.DKGRAY
                    textSize = 12f * density
                    isAntiAlias = true
                }
            )
        }

        // Real-world grid, anchored to the wall's top-left corner so it reads as
        // wall coordinates, and clipped to the wall itself.
        if (gridEnabled && gridCellCm > 0.0 && wallRect.width > 0.0 && wallRect.height > 0.0) {
            val cell = gridCellCm
            val gridColor = Color(0x8000695C)
            val wallTopY = y(wallRect.top)
            val wallBottomY = y(wallRect.bottom)
            val wallLeftX = x(wallRect.left)
            val wallRightX = x(wallRect.right)
            val firstCol = TilingMath.firstGridIndex(wallRect.left, wallRect.left, cell)
            val lastCol = TilingMath.lastGridIndex(wallRect.right, wallRect.left, cell)
            for (n in firstCol..lastCol) {
                val wallX = wallRect.left + n * cell
                if (wallX < wallRect.left - 1e-6 || wallX > wallRect.right + 1e-6) continue
                val gx = x(wallX)
                drawLine(
                    color = gridColor,
                    start = Offset(gx, wallTopY),
                    end = Offset(gx, wallBottomY),
                    strokeWidth = 1f
                )
            }
            val firstRow = TilingMath.firstGridIndex(wallRect.top, wallRect.top, cell)
            val lastRow = TilingMath.lastGridIndex(wallRect.bottom, wallRect.top, cell)
            for (n in firstRow..lastRow) {
                val wallY = wallRect.top + n * cell
                if (wallY < wallRect.top - 1e-6 || wallY > wallRect.bottom + 1e-6) continue
                val gy = y(wallY)
                drawLine(
                    color = gridColor,
                    start = Offset(wallLeftX, gy),
                    end = Offset(wallRightX, gy),
                    strokeWidth = 1f
                )
            }
        }

        // Artwork boundary, drawn only when it differs from the wall (the
        // artwork fits inside the wall leaving blank wall margin).
        if (designRect.width < wallRect.width - 0.05 || designRect.height < wallRect.height - 0.05) {
            drawRect(
                color = Color(0xFF00897B),
                topLeft = designTopLeft,
                size = designSize,
                style = Stroke(width = 2f)
            )
        }

        // "WALL EDGE" tag, drawn after the artwork so it stays readable.
        drawContext.canvas.nativeCanvas.drawText(
            "WALL EDGE",
            x(wallRect.left) + 3f * density,
            y(wallRect.top) + 10f * density,
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(230, 81, 0)
                textSize = 8f * density
                isFakeBoldText = true
            }
        )

        // Sheet boundaries and labels.
        val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(0, 77, 64)
            textSize = 11f * density
            isFakeBoldText = true
        }
        for (tile in tiling.tiles) {
            val left = x(tile.rectCm.left)
            val top = y(tile.rectCm.top)
            val right = x(tile.rectCm.right)
            val bottom = y(tile.rectCm.bottom)
            drawRect(
                color = Color(0xFF00695C),
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(width = 1.5f)
            )
            drawTileLabel(
                text = tile.label,
                centerX = (left + right) / 2f,
                centerY = (top + bottom) / 2f,
                paint = labelPaint
            )
        }

        // Outer paper border.
        drawRect(
            color = Color(0xFF90A4A0),
            topLeft = Offset(mapLeft, mapTop),
            size = Size(totalW.toFloat() * scale, totalH.toFloat() * scale),
            style = Stroke(width = 1f)
        )
    }
}

private fun DrawScope.drawTileLabel(
    text: String,
    centerX: Float,
    centerY: Float,
    paint: AndroidPaint
) {
    val textWidth = paint.measureText(text)
    val boxW = textWidth + 12f
    val boxH = paint.textSize + 10f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.88f),
        topLeft = Offset(centerX - boxW / 2f, centerY - boxH / 2f),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawContext.canvas.nativeCanvas.drawText(
        text,
        centerX - textWidth / 2f,
        centerY + paint.textSize / 3f,
        paint
    )
}

