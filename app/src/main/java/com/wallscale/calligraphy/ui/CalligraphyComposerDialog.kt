package com.wallscale.calligraphy.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.wallscale.calligraphy.model.CalligraphyStyle
import com.wallscale.calligraphy.util.CalligraphyRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Composer for turning typed Arabic into a calligraphy artwork. The preview and
 * the saved source use the same renderer, so what is shown here is what gets
 * tiled and exported.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalligraphyComposerDialog(
    onDismiss: () -> Unit,
    onApply: (String, CalligraphyStyle) -> Unit
) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(CalligraphyStyle.NASKH) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var rendering by remember { mutableStateOf(false) }
    val renderMutex = remember { Mutex() }
    val trimmed = text.trim()

    LaunchedEffect(trimmed, style) {
        if (trimmed.isEmpty()) {
            preview = null
            rendering = false
            return@LaunchedEffect
        }
        // Restarting on each keystroke cancels the previous wait, so only a
        // pause in typing triggers a render.
        delay(300)
        rendering = true
        // Serialize the blocking bitmap work: a cancelled composition may
        // still be finishing an earlier render, and the next one waits here.
        val bitmap = renderMutex.withLock {
            withContext(Dispatchers.Default) {
                runCatching { CalligraphyRenderer.render(context, trimmed, style, maxWidth = 1200) }
                    .getOrNull()
            }
        }
        if (!isActive) return@LaunchedEffect
        preview = bitmap
        rendering = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Arabic calligraphy", fontWeight = FontWeight.Bold)
                Text(
                    "Type a phrase and render it with a bundled calligraphy face.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 200) text = it },
                    label = { Text("Arabic text") },
                    placeholder = { Text("بسم الله الرحمن الرحيم") },
                    minLines = 3,
                    maxLines = 5,
                    textStyle = LocalTextStyle.current.copy(
                        textDirection = TextDirection.Rtl,
                        textAlign = TextAlign.Right
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CalligraphyStyle.entries.forEach { option ->
                        FilterChip(
                            selected = style == option,
                            onClick = { style = option },
                            label = { Text("${option.label} · ${option.arabicLabel}") }
                        )
                    }
                }
                Text(
                    style.description,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    val image = preview?.takeIf { !it.isRecycled }?.asImageBitmap()
                    if (image != null) {
                        Image(
                            bitmap = image,
                            contentDescription = "Calligraphy preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(10.dp)
                        )
                    } else {
                        Text(
                            if (rendering) "Rendering…" else "Your phrase appears here",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6B7773)
                        )
                    }
                    if (rendering && image != null) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                        )
                    }
                }
                Text(
                    "Bundled fonts: Amiri, Aref Ruqaa and Reem Kufi (SIL Open Font License).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(trimmed, style) },
                enabled = trimmed.isNotEmpty()
            ) { Text("Use artwork") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
