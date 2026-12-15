package com.samuel.taskplanner.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F5BFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF0B1F66),
    secondary = Color(0xFF6A4DFF),
    secondaryContainer = Color(0xFFE6E0FF),
    background = Color(0xFFEEF2FF),
    onBackground = Color(0xFF1B2140),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B2140),
    surfaceVariant = Color(0xFFDFE6FA),
    onSurfaceVariant = Color(0xFF58617F),
    outline = Color(0xFF8D96B5),
    outlineVariant = Color(0xFFCBD3EC)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FA8FF),
    onPrimary = Color(0xFF0A1F7A),
    primaryContainer = Color(0xFF223A9C),
    onPrimaryContainer = Color(0xFFDCE5FF),
    secondary = Color(0xFFB9A8FF),
    secondaryContainer = Color(0xFF3A2D80),
    background = Color(0xFF0D1122),
    onBackground = Color(0xFFE4E8FA),
    surface = Color(0xFF181E36),
    onSurface = Color(0xFFE4E8FA),
    surfaceVariant = Color(0xFF262D4A),
    onSurfaceVariant = Color(0xFFA9B2D2),
    outline = Color(0xFF7C85A6),
    outlineVariant = Color(0xFF39415F)
)

@Composable
fun PlannerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
