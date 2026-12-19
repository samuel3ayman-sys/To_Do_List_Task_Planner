package com.samuel.taskplanner.ui

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.taskplanner.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ThumbCache = LruCache<Int, ImageBitmap>(24)

// Simple (drawn, not photographed) backgrounds offered at the top of the picker.
private val SIMPLE_TYPES = listOf("none", "gradient", "snow", "stars", "aurora")

private fun simplePreview(type: String): Brush = when (type) {
    "gradient" -> Brush.verticalGradient(listOf(Color(0xFF8FA8FF), Color(0xFFEEF2FF)))
    "snow" -> Brush.verticalGradient(listOf(Color(0xFFBFD9F5), Color(0xFFEAF4FF)))
    "stars" -> Brush.verticalGradient(listOf(Color(0xFF0B1030), Color(0xFF2A1B5E)))
    "aurora" -> Brush.linearGradient(listOf(Color(0xFF0F3D3E), Color(0xFF2E8B8B), Color(0xFF4B2E83)))
    else -> Brush.verticalGradient(listOf(Color(0xFFDDDDDD), Color(0xFFBBBBBB)))
}

@Composable
internal fun BackgroundPickerDialog(
    current: String,
    onSimple: (String) -> Unit,
    onPhoto: () -> Unit,
    onWallpaper: (Wallpaper, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var applyTheme by rememberSaveable { mutableStateOf(true) }
    val simpleLabels = mapOf(
        "none" to stringResource(R.string.bg_none),
        "gradient" to stringResource(R.string.bg_gradient),
        "snow" to stringResource(R.string.bg_snow),
        "stars" to stringResource(R.string.bg_stars),
        "aurora" to stringResource(R.string.bg_aurora)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.background)) },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.wp_match_theme),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = applyTheme, onCheckedChange = { applyTheme = it })
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp)
                ) {
                    items(SIMPLE_TYPES) { type ->
                        PickerTile(
                            label = simpleLabels[type] ?: type,
                            selected = current == type,
                            onClick = {
                                onSimple(type)
                                onDismiss()
                            }
                        ) {
                            Box(Modifier.fillMaxSize().background(simplePreview(type)))
                        }
                    }
                    item {
                        PickerTile(
                            label = stringResource(R.string.bg_photo_short),
                            selected = current == "image",
                            onClick = {
                                onPhoto()
                                onDismiss()
                            }
                        ) {
                            Box(
                                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) { Text("\uD83D\uDDBC\uFE0F", fontSize = 30.sp) }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.wp_gallery),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(WALLPAPERS) { wp ->
                        PickerTile(
                            label = stringResource(wp.nameRes),
                            selected = current == WP_PREFIX + wp.id,
                            onClick = {
                                onWallpaper(wp, applyTheme)
                                onDismiss()
                            }
                        ) {
                            WallpaperThumb(wp.resId)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}

@Composable
private fun PickerTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .aspectRatio(0.62f)
            .clip(shape)
            .border(if (selected) 3.dp else 0.dp, if (selected) primary else Color.Transparent, shape)
            .clickable(onClick = onClick)
    ) {
        content()
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                .padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 5.dp)
        ) {
            Text(
                label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun WallpaperThumb(resId: Int) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = ThumbCache.get(resId), resId) {
        if (value == null) {
            val loaded = withContext(Dispatchers.IO) { decodeWallpaper(context, resId, 6)?.asImageBitmap() }
            if (loaded != null) {
                ThumbCache.put(resId, loaded)
                value = loaded
            }
        }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
    }
}
