package com.samuel.taskplanner.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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

@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings = AppSettings.get(context)
    val type = settings.backgroundType
    val version = settings.backgroundVersion
    val colors = MaterialTheme.colorScheme
    val image by produceState<ImageBitmap?>(initialValue = null, type, version) {
        value = if (type == "image") {
            withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(backgroundFile(context).path)?.asImageBitmap()
            }
        } else {
            null
        }
    }
    Box(Modifier.fillMaxSize().background(colors.background)) {
        when (type) {
            "image" -> {
                val bitmap = image
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            "gradient", "snow", "stars", "aurora" -> PatternBackground(type, colors.primary, colors.background)
            else -> {}
        }
        if (type != "none") {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = settings.backgroundDim)))
        }
        content()
    }
}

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
