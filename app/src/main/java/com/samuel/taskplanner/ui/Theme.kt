package com.samuel.taskplanner.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.samuel.taskplanner.settings.AppSettings

val LocalHeaderColors = staticCompositionLocalOf { listOf(Color(0xFF2F5BFF), Color(0xFF6A4DFF)) }

@Composable
fun PlannerTheme(content: @Composable () -> Unit) {
    val settings = AppSettings.get(LocalContext.current)
    val dark = when (settings.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val pack = packById(settings.themePack)
    val header = (if (dark) pack.headerDark else pack.headerLight).let { listOf(Color(it.first), Color(it.second)) }
    CompositionLocalProvider(LocalHeaderColors provides header) {
        MaterialTheme(colorScheme = colorSchemeFor(pack, dark)) {
            AppBackground(content)
        }
    }
}
