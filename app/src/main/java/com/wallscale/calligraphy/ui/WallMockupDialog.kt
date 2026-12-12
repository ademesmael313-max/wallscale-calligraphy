package com.wallscale.calligraphy.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun WallMockupDialog(
    state: UiState,
    onDismiss: () -> Unit,
    onChoosePhoto: () -> Unit,
    onTakePhoto: () -> Unit
) {
    val photoPath = state.wallPreviewPhotoPath
    val wallPhoto by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = withContext(Dispatchers.IO) { photoPath?.let(::decodeWallPhoto) }
    }
    DisposableEffect(wallPhoto) {
        onDispose { wallPhoto?.takeIf { !it.isRecycled }?.recycle() }
    }
    var zoom by remember(photoPath, state.source?.path) { mutableFloatStateOf(.72f) }
    var pan by remember(photoPath, state.source?.path) { mutableStateOf(Offset.Zero) }
    var opacity by remember { mutableFloatStateOf(.82f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wall photo preview") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (wallPhoto == null) "Choose or take a photo of the wall, then drag and pinch the design to preview its placement."
                    else "Drag with one finger and pinch to resize. The grid is a placement guide; printed sheets remain true-scale.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Canvas(
                    modifier = Modifier.fillMaxWidth().height(310.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFE7E3DC))
                        .pointerInput(photoPath, state.source?.path) {
                            detectTransformGestures { _, panChange, zoomChange, _ ->
                                pan += panChange
                                zoom = (zoom * zoomChange).coerceIn(.2f, 2.2f)
                            }
                        }
                ) {
                    val photo = wallPhoto?.takeUnless { it.isRecycled }
                    if (photo != null) {
                        val scale = min(size.width / photo.width, size.height / photo.height)
                        val bgWidth = photo.width * scale
                        val bgHeight = photo.height * scale
                        val bgLeft = (size.width - bgWidth) / 2f
                        val bgTop = (size.height - bgHeight) / 2f
                        drawImage(
                            image = photo.asImageBitmap(),
                            dstOffset = IntOffset(bgLeft.roundToInt(), bgTop.roundToInt()),
                            dstSize = IntSize(bgWidth.roundToInt().coerceAtLeast(1), bgHeight.roundToInt().coerceAtLeast(1))
                        )
                    } else {
                        drawRect(Color(0xFFE7E3DC))
                        drawIntoCanvas { canvas ->
                            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.DKGRAY
                                textSize = 17.dp.toPx()
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                            canvas.nativeCanvas.drawText("Wall photo preview", size.width / 2f, size.height / 2f, paint)
                        }
                    }

                    val artwork = state.previewBitmap?.takeUnless { it.isRecycled }
                    if (artwork != null) {
                        val aspect = state.croppedAspect?.toFloat()?.takeIf { it > 0f }
                            ?: (artwork.width.toFloat() / artwork.height.coerceAtLeast(1))
                        val baseWidth = min(size.width * .64f, size.height * .60f * aspect)
                        val drawWidth = baseWidth * zoom
                        val drawHeight = drawWidth / aspect
                        val left = (size.width - drawWidth) / 2f + pan.x
                        val top = (size.height - drawHeight) / 2f + pan.y
                        val dst = IntOffset(left.roundToInt(), top.roundToInt())
                        val dstSize = IntSize(drawWidth.roundToInt().coerceAtLeast(1), drawHeight.roundToInt().coerceAtLeast(1))
                        drawImage(
                            image = artwork.asImageBitmap(),
                            dstOffset = dst,
                            dstSize = dstSize,
                            alpha = opacity
                        )
                        val gridRect = androidx.compose.ui.geometry.Rect(
                            left, top, left + drawWidth, top + drawHeight
                        )
                        drawRect(Color.White.copy(alpha = .85f), topLeft = gridRect.topLeft, size = gridRect.size, style = Stroke(1.5f))
                        if (state.gridEnabled) {
                            val verticalCount = state.tiling.cols.coerceIn(1, 12)
                            val horizontalCount = state.tiling.rows.coerceIn(1, 12)
                            for (i in 1 until verticalCount) {
                                val x = left + drawWidth * i / verticalCount
                                drawLine(Color.White.copy(alpha = .75f), Offset(x, top), Offset(x, top + drawHeight), strokeWidth = 1f)
                            }
                            for (i in 1 until horizontalCount) {
                                val y = top + drawHeight * i / horizontalCount
                                drawLine(Color.White.copy(alpha = .75f), Offset(left, y), Offset(left + drawWidth, y), strokeWidth = 1f)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onChoosePhoto, modifier = Modifier.weight(1f)) { Text("Choose wall photo") }
                    OutlinedButton(onClick = onTakePhoto, modifier = Modifier.weight(1f)) { Text("Take photo") }
                }
                Text("Design opacity · ${(opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = .25f..1f)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

private fun decodeWallPhoto(path: String): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / sample > 1800 || bounds.outHeight / sample > 1800) sample *= 2
    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}.getOrNull()
