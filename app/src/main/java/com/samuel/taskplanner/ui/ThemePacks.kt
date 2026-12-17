package com.samuel.taskplanner.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.samuel.taskplanner.R

data class ThemePack(
    val id: String,
    val nameRes: Int,
    val primaryLight: Long,
    val primaryDark: Long,
    val secondary: Long,
    val bgLight: Long,
    val bgDark: Long,
    val surfaceDark: Long,
    val headerLight: Pair<Long, Long>,
    val headerDark: Pair<Long, Long>
)

val THEME_PACKS: List<ThemePack> = listOf(
    ThemePack(
        "ocean", R.string.pack_ocean,
        0xFF2F5BFF, 0xFF8FA8FF, 0xFF6A4DFF, 0xFFEEF2FF, 0xFF0D1122, 0xFF181E36,
        0xFF2F5BFF to 0xFF6A4DFF, 0xFF1F3FB5 to 0xFF4B2BA8
    ),
    ThemePack(
        "forest", R.string.pack_forest,
        0xFF2E8B57, 0xFF7FD4A0, 0xFF00897B, 0xFFEDF6EE, 0xFF0C1A12, 0xFF14281C,
        0xFF2E8B57 to 0xFF00897B, 0xFF1B5E3A to 0xFF00695C
    ),
    ThemePack(
        "sunset", R.string.pack_sunset,
        0xFFF4511E, 0xFFFF9E80, 0xFFD81B60, 0xFFFFF3EC, 0xFF1E100C, 0xFF2A1814,
        0xFFF4511E to 0xFFD81B60, 0xFFBF360C to 0xFF880E4F
    ),
    ThemePack(
        "christmas", R.string.pack_christmas,
        0xFFC62828, 0xFFEF9A9A, 0xFF2E7D32, 0xFFF4FAF3, 0xFF0F1A12, 0xFF1A2A1E,
        0xFFC62828 to 0xFF2E7D32, 0xFF8E1B1B to 0xFF1B5E20
    ),
    ThemePack(
        "ramadan", R.string.pack_ramadan,
        0xFF5E35B1, 0xFFB39DDB, 0xFFC9A227, 0xFFF5F0FF, 0xFF120C24, 0xFF1D1536,
        0xFF4527A0 to 0xFFB8860B, 0xFF311B92 to 0xFF7A5C00
    )
)

fun packById(id: String): ThemePack = THEME_PACKS.firstOrNull { it.id == id } ?: THEME_PACKS[0]

fun colorSchemeFor(pack: ThemePack, dark: Boolean): ColorScheme {
    val primary = Color(if (dark) pack.primaryDark else pack.primaryLight)
    val secondary = Color(pack.secondary)
    val bg = Color(if (dark) pack.bgDark else pack.bgLight)
    val surface = if (dark) Color(pack.surfaceDark) else Color.White
    val onSurface = if (dark) Color(0xFFE4E8FA) else Color(0xFF1B2140)
    val onPrimary = if (dark) Color(0xFF101426) else Color.White
    val container = if (dark) lerp(primary, Color.Black, 0.65f) else lerp(primary, Color.White, 0.82f)
    val onContainer = if (dark) lerp(primary, Color.White, 0.8f) else lerp(primary, Color.Black, 0.6f)
    val secondaryContainer = if (dark) lerp(secondary, Color.Black, 0.6f) else lerp(secondary, Color.White, 0.82f)
    val surfaceVariant = lerp(bg, primary, if (dark) 0.18f else 0.12f)
    val onSurfaceVariant = lerp(onSurface, bg, 0.35f)
    val outline = lerp(onSurface, bg, 0.55f)
    val outlineVariant = lerp(bg, onSurface, 0.2f)
    return if (dark) {
        darkColorScheme(
            primary = primary, onPrimary = onPrimary,
            primaryContainer = container, onPrimaryContainer = onContainer,
            secondary = secondary, secondaryContainer = secondaryContainer,
            background = bg, onBackground = onSurface,
            surface = surface, onSurface = onSurface,
            surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant,
            outline = outline, outlineVariant = outlineVariant
        )
    } else {
        lightColorScheme(
            primary = primary, onPrimary = onPrimary,
            primaryContainer = container, onPrimaryContainer = onContainer,
            secondary = secondary, secondaryContainer = secondaryContainer,
            background = bg, onBackground = onSurface,
            surface = surface, onSurface = onSurface,
            surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant,
            outline = outline, outlineVariant = outlineVariant
        )
    }
}
