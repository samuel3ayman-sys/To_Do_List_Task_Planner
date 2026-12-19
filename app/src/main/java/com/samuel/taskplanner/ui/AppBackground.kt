package com.samuel.taskplanner.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.samuel.taskplanner.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

fun backgroundFile(context: Context): File = File(context.filesDir, "background.jpg")

// What screens need to know to stay readable on top of a wallpaper.
// active = a wallpaper or pattern is showing, text / muted = colours for text drawn straight on it.
class BackdropInfo(val active: Boolean, val text: Color, val muted: Color)

val LocalBackdrop = staticCompositionLocalOf { BackdropInfo(false, Color.Unspecified, Color.Unspecified) }

// Colour for small guidance text that sits directly on the background (not inside a card).
@Composable
fun mutedOnBackdrop(): Color {
    val backdrop = LocalBackdrop.current
    return if (backdrop.active) backdrop.muted else MaterialTheme.colorScheme.onSurfaceVariant
}

// Colour for a star or other icon drawn straight on the background.
@Composable
fun iconOnBackdrop(): Color = mutedOnBackdrop()

private class LoadedBackground(val bitmap: ImageBitmap, val brightness: Float)

private fun Color.brightness(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings = AppSettings.get(context)
    val type = settings.backgroundType
    val version = settings.backgroundVersion
    val colors = MaterialTheme.colorScheme
    val wallpaper = wallpaperForType(type)
    val loaded by produceState<LoadedBackground?>(initialValue = null, type, version) {
        value = if (type == "image" || wallpaper != null) {
            withContext(Dispatchers.IO) {
                val bitmap = if (wallpaper != null) {
                    decodeWallpaper(context, wallpaper.resId, 1)
                } else {
                    BitmapFactory.decodeFile(backgroundFile(context).path)
                }
                bitmap?.let { LoadedBackground(it.asImageBitmap(), averageBrightness(it)) }
            }
        } else {
            null
        }
    }

    val active = type != "none"
    val image = loaded
    // How bright the background is, so we can pick light or dark text for it.
    val brightness: Float? = when {
        !active -> null
        type == "image" || wallpaper != null -> image?.brightness
        type == "snow" -> 0.82f
        type == "stars" -> 0.10f
        type == "aurora" -> 0.30f
        else -> lerpColor(colors.background, colors.primary, 0.22f).brightness()
    }
    val userDim = if (active) settings.backgroundDim else 0f
    var dim = userDim
    var info = BackdropInfo(active, colors.onBackground, colors.onSurfaceVariant)
    if (brightness != null) {
        val afterDim = brightness * (1f - userDim)
        if (afterDim < 0.5f) {
            // dark picture: white text, and darken a little more if the picture is still fairly bright
            if (brightness > 0.3f) dim = maxOf(userDim, 1f - 0.3f / brightness).coerceAtMost(0.75f)
            info = BackdropInfo(true, Color.White, Color.White.copy(alpha = 0.82f))
        } else {
            info = BackdropInfo(true, Color(0xFF111827), Color(0xFF374151))
        }
    }

    CompositionLocalProvider(LocalBackdrop provides info, LocalContentColor provides info.text) {
        Box(Modifier.fillMaxSize().background(colors.background)) {
            when {
                type == "image" || wallpaper != null -> {
                    if (image != null) {
                        Image(
                            bitmap = image.bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                type == "gradient" || type == "snow" || type == "stars" || type == "aurora" ->
                    PatternBackground(type, colors.primary, colors.background)
                else -> {}
            }
            if (active && dim > 0f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
            }
            content()
            CelebrationOverlay()
        }
    }
}

private fun lerpColor(a: Color, b: Color, f: Float): Color = Color(
    red = a.red + (b.red - a.red) * f,
    green = a.green + (b.green - a.green) * f,
    blue = a.blue + (b.blue - a.blue) * f,
    alpha = 1f
)

@Composable
private fun PatternBackground(type: String, primary: Color, base: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val brush = when (type) {
            "snow" -> Brush.verticalGradient(listOf(Color(0xFFBFD9F5), Color(0xFFEAF4FF)))
            "stars" -> Brush.verticalGradient(listOf(Color(0xFF0B1030), Color(0xFF2A1B5E)))
            "aurora" -> Brush.linearGradient(listOf(Color(0xFF0F3D3E), Color(0xFF2E8B8B), Color(0xFF4B2E83)))
            else -> Brush.verticalGradient(listOf(primary.copy(alpha = 0.45f), base))
        }
        drawRect(brush)
        if (type == "snow" || type == "stars") {
            val random = Random(42)
            repeat(80) {
                val x = random.nextFloat() * size.width
                val y = random.nextFloat() * size.height
                val r = (1.2f + random.nextFloat() * 2.6f) * density
                val alpha = if (type == "stars") 0.45f + random.nextFloat() * 0.55f else 0.85f
                drawCircle(Color.White.copy(alpha = alpha), r, Offset(x, y))
            }
        }
        if (type == "stars") {
            val c = Offset(size.width * 0.8f, size.height * 0.1f)
            drawCircle(Color(0xFFFFD54F), 34.dp.toPx(), c)
            drawCircle(Color(0xFF241766), 30.dp.toPx(), Offset(c.x + 14.dp.toPx(), c.y - 6.dp.toPx()))
        }
    }
}
