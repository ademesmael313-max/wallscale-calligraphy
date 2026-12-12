package com.wallscale.calligraphy.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wallscale.calligraphy.model.SampleArtwork

@Composable
fun SampleGalleryDialog(
    samples: List<SampleArtwork>,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (SampleArtwork) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf("All") }
    val modernCount = remember(samples) { samples.count { it.id.startsWith("modern_") } }
    val colorfulCount = remember(samples) { samples.count { it.id.startsWith("modern_color_") } }
    val quranicCount = remember(samples) { samples.count { it.id.startsWith("quranic_") } }
    val wallSketchCount = remember(samples) { samples.count { it.id.startsWith("wall_") } }
    val comicCount = remember(samples) { samples.count { it.id.startsWith("comic_") } }
    val symbolCount = remember(samples) { samples.count { it.id.startsWith("symbol_") } }
    val traditionalCount = samples.size - modernCount - quranicCount - wallSketchCount - comicCount - symbolCount
    val filtered = remember(query, selectedStyle, samples, favoriteIds) {
        val q = query.trim().lowercase()
        samples.filter { sample ->
            val inStyle = when (selectedStyle) {
                "Modern" -> sample.id.startsWith("modern_")
                "Colorful" -> sample.id.startsWith("modern_color_")
                "Qur'anic" -> sample.id.startsWith("quranic_")
                "Wall Sketches" -> sample.id.startsWith("wall_")
                "Comics & Pop" -> sample.id.startsWith("comic_")
                "Icons & Symbols" -> sample.id.startsWith("symbol_")
                "Favorites" -> sample.id in favoriteIds
                "Traditional" -> !sample.id.startsWith("modern_") && !sample.id.startsWith("quranic_") && !sample.id.startsWith("wall_") && !sample.id.startsWith("comic_") && !sample.id.startsWith("symbol_")
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                sample.title.lowercase().contains(q) ||
                sample.subtitle.lowercase().contains(q) ||
                sample.arabic.contains(query.trim())
            inStyle && matchesQuery
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Design gallery", fontWeight = FontWeight.Bold)
                Text(
                    "Choose from ${samples.size} designs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search by phrase, category, or text") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Favorites", "Modern", "Colorful", "Qur'anic", "Wall Sketches", "Comics & Pop", "Icons & Symbols", "Traditional").forEach { style ->
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { selectedStyle = style },
                            label = { Text(style) }
                        )
                    }
                }
                Text(
                    "${filtered.size} shown · ${favoriteIds.size} favorites · $modernCount modern ($colorfulCount colorful) + $quranicCount Qur'anic + $wallSketchCount wall sketches + $comicCount comics/pop + $symbolCount icons & symbols + $traditionalCount traditional",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 370.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                "No matching designs. Try a transliteration or category name.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(filtered, key = { it.id }) { sample ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(sample) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(width = 104.dp, height = 84.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(sample.drawableRes),
                                        contentDescription = sample.title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().padding(5.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        sample.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        sample.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (sample.arabic.isNotBlank()) {
                                        Text(
                                            sample.arabic,
                                            style = MaterialTheme.typography.titleMedium,
                                            textAlign = TextAlign.Start,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(onClick = { onToggleFavorite(sample.id) }) {
                                    val isFavorite = sample.id in favoriteIds
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Wall Sketches are original hand-inked pen-tracing designs created for this app, separate from devotional calligraphy. Qur'anic collection: Tanzil Quran Text (Uthmani 1.1), reproduced verbatim under CC BY 3.0; https://tanzil.net/. Modern collection: Reem Kufi Project Authors, SIL OFL 1.1. Traditional collection: BaAlwi Heritage (ID), Waqf 2026 by Ba Alawi Masters Heritage Trust, CC BY 4.0. Comics & Pop includes unofficial fan art and user-provided references; Icons & Symbols contains user-provided stencils, including recognizable brand marks. Creators and redistribution permissions for user references are not verified, and no brand affiliation or endorsement is implied. Full notices are bundled with the app and exported Qur'anic PDFs.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Visit Tanzil source website",
                                modifier = Modifier.clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://tanzil.net/")))
                                    }
                                }.padding(vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
