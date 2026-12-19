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
    ),
    ThemePack(
        "desert", R.string.pack_desert,
        0xFFC2692A, 0xFFFFB27A, 0xFFB8860B, 0xFFFFF4E6, 0xFF1F140C, 0xFF2C1D12,
        0xFFD9822B to 0xFFA5552E, 0xFF8F4A1B to 0xFF6B3320
    ),
    ThemePack(
        "aurora", R.string.pack_aurora,
        0xFF00897B, 0xFF5EEAD4, 0xFF5E35B1, 0xFFE8F8F5, 0xFF07151C, 0xFF0F222B,
        0xFF00897B to 0xFF5E35B1, 0xFF00695C to 0xFF4527A0
    ),
    ThemePack(
        "neon", R.string.pack_neon,
        0xFFD81B8A, 0xFFFF7AC6, 0xFF00ACC1, 0xFFFDEFF7, 0xFF120A24, 0xFF1E1236,
        0xFFD81B8A to 0xFF6A1B9A, 0xFF8E1466 to 0xFF4A148C
    ),
    ThemePack(
        "sakura", R.string.pack_sakura,
        0xFFD6457F, 0xFFFFA3C4, 0xFF9C5BC4, 0xFFFFF0F5, 0xFF24121A, 0xFF33202A,
        0xFFE8618F to 0xFFB05BC8, 0xFF9C2F5B to 0xFF6A3A86
    ),
    ThemePack(
        "galaxy", R.string.pack_galaxy,
        0xFF6A3DE8, 0xFFB79CFF, 0xFFC2389F, 0xFFF1EEFF, 0xFF0A0620, 0xFF161033,
        0xFF5B35D5 to 0xFFB02F95, 0xFF3B1FA3 to 0xFF7A1F68
    ),
    ThemePack(
        "tropical", R.string.pack_tropical,
        0xFFE5483A, 0xFFFFA59A, 0xFF00838F, 0xFFFFF4EC, 0xFF0E1E24, 0xFF152F38,
        0xFFE5483A to 0xFF00838F, 0xFFB5392E to 0xFF00697A
    ),
    ThemePack(
        "autumn", R.string.pack_autumn,
        0xFFB5481A, 0xFFF2A15F, 0xFF9A6B00, 0xFFFFF3E3, 0xFF1D1009, 0xFF2B1A10,
        0xFFC8571F to 0xFF8A3516, 0xFF8A3516 to 0xFF5A2410
    ),
    ThemePack(
        "lavender", R.string.pack_lavender,
        0xFF7E57C2, 0xFFCBB4F5, 0xFFAB47BC, 0xFFF5EFFF, 0xFF160F26, 0xFF221836,
        0xFF7E57C2 to 0xFFAB47BC, 0xFF4F3290 to 0xFF7B2D8C
    ),
    ThemePack(
        "midnight", R.string.pack_midnight,
        0xFF2F6BF0, 0xFF8DB8FF, 0xFFE0457B, 0xFFEAF0FA, 0xFF08101C, 0xFF111C2E,
        0xFF2B5FD9 to 0xFF6A3FC8, 0xFF16336B to 0xFF3A2A7A
    ),
    ThemePack(
        "mint", R.string.pack_mint,
        0xFF148F78, 0xFF7FE3CB, 0xFF3D8BD9, 0xFFEAFAF5, 0xFF08201B, 0xFF10302A,
        0xFF148F78 to 0xFF3D8BD9, 0xFF0F6F5E to 0xFF2A5F9E
    ),
    ThemePack(
        "slate", R.string.pack_slate,
        0xFF5A6BD8, 0xFFA5B0FF, 0xFF8E5BD0, 0xFFEEF0F6, 0xFF0E111A, 0xFF181C2A,
        0xFF4A5AC8 to 0xFF6A4BB8, 0xFF2B3680 to 0xFF40307A
    ),
    ThemePack(
        "amoled", R.string.pack_amoled,
        0xFF6C4DFF, 0xFFB9A8FF, 0xFF00ACC1, 0xFFF2F0FF, 0xFF000000, 0xFF121212,
        0xFF6C4DFF to 0xFF00A3C4, 0xFF2A1A7A to 0xFF004E5C
    ),
    ThemePack(
        "cotton", R.string.pack_cotton,
        0xFFC2508F, 0xFFFFB3D9, 0xFF6A8CFF, 0xFFFFF5FA, 0xFF1E1420, 0xFF2C1E2E,
        0xFFE0709F to 0xFF8C7BE8, 0xFF9C3F70 to 0xFF5A4AA8
    ),
    ThemePack(
        "sky", R.string.pack_sky,
        0xFF1E88E5, 0xFF90CAF9, 0xFF00ACC1, 0xFFEAF5FF, 0xFF0A1622, 0xFF122436,
        0xFF1E88E5 to 0xFF00ACC1, 0xFF0D4F8B to 0xFF00697A
    ),
    ThemePack(
        "deepsea", R.string.pack_deepsea,
        0xFF00838F, 0xFF4DD0E1, 0xFF1565C0, 0xFFE6F6F8, 0xFF03131F, 0xFF0A2233,
        0xFF00838F to 0xFF1565C0, 0xFF005662 to 0xFF0D3C7A
    ),
    ThemePack(
        "crystal", R.string.pack_crystal,
        0xFF0097B8, 0xFF7FEAFF, 0xFFB040D8, 0xFFE9F9FF, 0xFF080C22, 0xFF121838,
        0xFF0097B8 to 0xFF9C3FD0, 0xFF006A82 to 0xFF6A2A8C
    ),
    ThemePack(
        "bubblegum", R.string.pack_bubblegum,
        0xFFD6358F, 0xFFFF8CCB, 0xFF0288D1, 0xFFFFF0FA, 0xFF220F1E, 0xFF331A2E,
        0xFFE0409A to 0xFF29A6E6, 0xFF9C2A6C to 0xFF1A7DB0
    ),
    ThemePack(
        "jungle", R.string.pack_jungle,
        0xFF2E7D32, 0xFF8BE08F, 0xFF689F38, 0xFFECF7EC, 0xFF071409, 0xFF10241A,
        0xFF2E7D32 to 0xFF689F38, 0xFF1B5E20 to 0xFF4A7A20
    ),
    ThemePack(
        "synthwave", R.string.pack_synthwave,
        0xFFD81B7E, 0xFFFF6EC7, 0xFFE65100, 0xFFFAEEFF, 0xFF100024, 0xFF1D0A3A,
        0xFFD81B7E to 0xFFE65100, 0xFF9C1060 to 0xFFB85400
    ),
    ThemePack(
        "zen", R.string.pack_zen,
        0xFFB5583A, 0xFFE8A387, 0xFF6E8260, 0xFFF7F1E6, 0xFF1C1712, 0xFF2A231B,
        0xFFC0623F to 0xFF6E8260, 0xFF7F3B26 to 0xFF4C5C40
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
