package com.samuel.taskplanner.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.samuel.taskplanner.R

// A built-in wallpaper. The picture itself is a real image file in res/drawable-nodpi.
// themeId is the colour theme that matches the picture (used by "also apply matching colours").
data class Wallpaper(val id: String, val nameRes: Int, val resId: Int, val themeId: String)

const val WP_PREFIX = "wp:"

val WALLPAPERS: List<Wallpaper> = listOf(
    Wallpaper("mountain_dawn", R.string.wp_mountain_dawn, R.drawable.wp_mountain_dawn, "sunset"),
    Wallpaper("misty_forest", R.string.wp_misty_forest, R.drawable.wp_misty_forest, "forest"),
    Wallpaper("ocean_moon", R.string.wp_ocean_moon, R.drawable.wp_ocean_moon, "ocean"),
    Wallpaper("desert_dunes", R.string.wp_desert_dunes, R.drawable.wp_desert_dunes, "desert"),
    Wallpaper("aurora_peaks", R.string.wp_aurora_peaks, R.drawable.wp_aurora_peaks, "aurora"),
    Wallpaper("city_night", R.string.wp_city_night, R.drawable.wp_city_night, "neon"),
    Wallpaper("cherry_blossom", R.string.wp_cherry_blossom, R.drawable.wp_cherry_blossom, "sakura"),
    Wallpaper("galaxy", R.string.wp_galaxy, R.drawable.wp_galaxy, "galaxy"),
    Wallpaper("snowy_pines", R.string.wp_snowy_pines, R.drawable.wp_snowy_pines, "christmas"),
    Wallpaper("ramadan_night", R.string.wp_ramadan_night, R.drawable.wp_ramadan_night, "ramadan"),
    Wallpaper("tropical_beach", R.string.wp_tropical_beach, R.drawable.wp_tropical_beach, "tropical"),
    Wallpaper("autumn_hills", R.string.wp_autumn_hills, R.drawable.wp_autumn_hills, "autumn"),
    Wallpaper("lavender_field", R.string.wp_lavender_field, R.drawable.wp_lavender_field, "lavender"),
    Wallpaper("rainy_night", R.string.wp_rainy_night, R.drawable.wp_rainy_night, "midnight"),
    Wallpaper("mint_waves", R.string.wp_mint_waves, R.drawable.wp_mint_waves, "mint"),
    Wallpaper("slate_geometry", R.string.wp_slate_geometry, R.drawable.wp_slate_geometry, "slate"),
    Wallpaper("amoled_glow", R.string.wp_amoled_glow, R.drawable.wp_amoled_glow, "amoled"),
    Wallpaper("gradient_mesh", R.string.wp_gradient_mesh, R.drawable.wp_gradient_mesh, "cotton"),
    Wallpaper("sunset_gradient", R.string.wp_sunset_gradient, R.drawable.wp_sunset_gradient, "sunset"),
    Wallpaper("floating_islands", R.string.wp_floating_islands, R.drawable.wp_floating_islands, "sky"),
    Wallpaper("underwater_forest", R.string.wp_underwater_forest, R.drawable.wp_underwater_forest, "deepsea"),
    Wallpaper("crystal_cave", R.string.wp_crystal_cave, R.drawable.wp_crystal_cave, "crystal"),
    Wallpaper("y2k_chrome", R.string.wp_y2k_chrome, R.drawable.wp_y2k_chrome, "bubblegum"),
    Wallpaper("glass_orbs", R.string.wp_glass_orbs, R.drawable.wp_glass_orbs, "aurora"),
    Wallpaper("planet_horizon", R.string.wp_planet_horizon, R.drawable.wp_planet_horizon, "galaxy"),
    Wallpaper("jungle_leaves", R.string.wp_jungle_leaves, R.drawable.wp_jungle_leaves, "jungle"),
    Wallpaper("neon_grid", R.string.wp_neon_grid, R.drawable.wp_neon_grid, "synthwave"),
    Wallpaper("zen_stones", R.string.wp_zen_stones, R.drawable.wp_zen_stones, "zen")
)

fun wallpaperById(id: String): Wallpaper? = WALLPAPERS.firstOrNull { it.id == id }

fun wallpaperForType(type: String): Wallpaper? =
    if (type.startsWith(WP_PREFIX)) wallpaperById(type.removePrefix(WP_PREFIX)) else null

internal fun decodeWallpaper(context: Context, resId: Int, sample: Int): Bitmap? {
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeResource(context.resources, resId, options)
}

// Average brightness of a picture from 0 (black) to 1 (white). Used to choose readable text colours.
internal fun averageBrightness(bitmap: Bitmap): Float {
    val w = 12
    val h = 24
    val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
    var sum = 0.0
    for (y in 0 until h) {
        for (x in 0 until w) {
            val p = small.getPixel(x, y)
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            sum += (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        }
    }
    return (sum / (w * h)).toFloat()
}
