package com.samuel.taskplanner.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.taskplanner.R
import com.samuel.taskplanner.settings.AppSettings
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

// Small party shown when a task is marked done: confetti plus a cheerful sentence.
// Call Celebration.fire(...) from any screen; the overlay is drawn once, on top of the whole app.
object Celebration {
    var tick by mutableIntStateOf(0)
        private set
    var message by mutableStateOf("")
        private set
    var big by mutableStateOf(false)
        private set

    // allDone = this was the last open task, so the party is bigger.
    fun fire(context: Context, allDone: Boolean = false) {
        if (!AppSettings.get(context).celebrations) return
        val list = context.resources.getStringArray(if (allDone) R.array.cheer_all_done else R.array.cheer_messages)
        if (list.isEmpty()) return
        message = list[Random.nextInt(list.size)]
        big = allDone
        tick += 1
    }
}

private class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spin: Float,
    val round: Boolean,
    val delay: Float
)

private val CONFETTI = listOf(
    Color(0xFFFF5252), Color(0xFFFFC107), Color(0xFF4CAF50), Color(0xFF2196F3),
    Color(0xFF9C27B0), Color(0xFFFF9800), Color(0xFF00BCD4), Color(0xFFE91E63)
)

private fun makeParticles(seed: Int, big: Boolean): List<Particle> {
    val r = Random(seed * 7919 + 13)
    val count = if (big) 160 else 70
    return List(count) {
        val angle = if (big) {
            r.nextFloat() * (2f * PI.toFloat())
        } else {
            -PI.toFloat() * (0.08f + 0.84f * r.nextFloat())
        }
        Particle(
            angle = angle,
            speed = 0.55f + r.nextFloat() * 0.95f,
            size = 5f + r.nextFloat() * 6f,
            color = CONFETTI[r.nextInt(CONFETTI.size)],
            spin = 4f + r.nextFloat() * 10f,
            round = r.nextFloat() < 0.3f,
            delay = r.nextFloat() * 0.12f
        )
    }
}

@Composable
fun CelebrationOverlay() {
    val tick = Celebration.tick
    val big = Celebration.big
    val progress = remember { Animatable(1f) }
    val pop = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(false) }
    val particles = remember(tick) { makeParticles(tick, big) }
    val duration = if (big) 3200f else 2100f

    LaunchedEffect(tick) {
        if (tick == 0) return@LaunchedEffect
        visible = true
        launch {
            pop.snapTo(0f)
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(duration.toInt(), easing = LinearEasing))
        visible = false
    }

    if (!visible) return

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val t = progress.value
            val secs = t * duration / 1000f
            val fade = if (t > 0.72f) 1f - (t - 0.72f) / 0.28f else 1f
            val originY = if (big) size.height * 0.45f else size.height * 0.36f
            val gravity = size.height * 0.85f
            val drag = 2.0f
            for (p in particles) {
                val s = secs - p.delay
                if (s <= 0f) continue
                val reach = p.speed * size.width * (1f - exp(-drag * s)) / drag
                val x = size.width / 2f + cos(p.angle) * reach
                val y = originY + sin(p.angle) * reach + 0.5f * gravity * s * s
                val px = p.size * density
                if (p.round) {
                    drawCircle(p.color, radius = px * 0.5f, center = Offset(x, y), alpha = fade)
                } else {
                    val flip = abs(cos(s * p.spin * 0.6f)).coerceAtLeast(0.15f)
                    rotate(degrees = s * p.spin * 40f, pivot = Offset(x, y)) {
                        drawRect(
                            color = p.color,
                            topLeft = Offset(x - px, y - px * flip * 0.6f),
                            size = Size(px * 2f, px * flip * 1.2f),
                            alpha = fade
                        )
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 72.dp, start = 24.dp, end = 24.dp)
                .widthIn(max = 340.dp)
                .graphicsLayer {
                    val scale = pop.value
                    scaleX = scale
                    scaleY = scale
                    val t = progress.value
                    alpha = if (t > 0.8f) 1f - (t - 0.8f) / 0.2f else 1f
                }
        ) {
            Text(
                Celebration.message,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                fontSize = if (big) 22.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}
