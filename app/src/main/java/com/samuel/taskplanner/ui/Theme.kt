package com.samuel.taskplanner.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2962FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FF),
    onPrimaryContainer = Color(0xFF001A5C),
    secondary = Color(0xFF4F6BB5),
    secondaryContainer = Color(0xFFE1E8FA),
    background = Color(0xFFF5F7FF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE6EBF8),
    outline = Color(0xFF8A93AD)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8DAAFF),
    onPrimary = Color(0xFF002A8C),
    primaryContainer = Color(0xFF1B3FB0),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFFB5C4F0),
    secondaryContainer = Color(0xFF2B3A66),
    background = Color(0xFF0F1426),
    surface = Color(0xFF171D33),
    surfaceVariant = Color(0xFF252C47),
    outline = Color(0xFF8A93AD)
)

@Composable
fun PlannerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
