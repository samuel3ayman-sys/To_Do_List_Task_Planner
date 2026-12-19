package com.samuel.taskplanner.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

// All app options. Values are Compose state, so screens update as soon as a value changes.
class AppSettings private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // 0 = follow the phone, 1 = light, 2 = dark
    var themeMode by mutableIntStateOf(prefs.getInt("theme_mode", 0))
        private set
    var themePack by mutableStateOf(prefs.getString("theme_pack", "ocean") ?: "ocean")
        private set

    // none, gradient, snow, stars, aurora, image
    var backgroundType by mutableStateOf(prefs.getString("bg_type", "none") ?: "none")
        private set
    var backgroundVersion by mutableIntStateOf(prefs.getInt("bg_version", 0))
        private set
    var backgroundDim by mutableFloatStateOf(prefs.getFloat("bg_dim", 0.2f))
        private set

    var soundEnabled by mutableStateOf(prefs.getBoolean("sound_on", true))
        private set
    // soft, deep, bubble, marimba, tick, system, or a file uri
    var completionSound by mutableStateOf(migrateSound(prefs.getString("completion_sound", "soft") ?: "soft"))
        private set
    // 0 to 1, applied to the completion sound
    var completionVolume by mutableFloatStateOf(prefs.getFloat("completion_volume", 0.5f))
        private set
    // empty = the phone's default alarm sound, otherwise a uri
    var alarmSound by mutableStateOf(prefs.getString("alarm_sound", "") ?: "")
        private set

    // empty = follow the phone, otherwise en, ar, es, fr, hi
    var language by mutableStateOf(prefs.getString("language", "") ?: "")
        private set
    // empty = same as the app language, otherwise a tag such as ar-EG
    var voiceLanguage by mutableStateOf(prefs.getString("voice_language", "") ?: "")
        private set

    var compactCards by mutableStateOf(prefs.getBoolean("compact", false))
        private set
    // 0 = automatic, otherwise a DayOfWeek value (1 Monday ... 7 Sunday)
    var weekStart by mutableIntStateOf(prefs.getInt("week_start", 0))
        private set
    var widgetShowAll by mutableStateOf(prefs.getBoolean("widget_all", false))
        private set
    // confetti and a cheerful message when a task is marked done
    var celebrations by mutableStateOf(prefs.getBoolean("celebrations", true))
        private set

    private var emojiCounts by mutableStateOf(parseCounts(prefs.getString("emoji_counts", "") ?: ""))

    fun updateThemeMode(value: Int) {
        themeMode = value
        prefs.edit().putInt("theme_mode", value).apply()
    }

    fun updateThemePack(value: String) {
        themePack = value
        prefs.edit().putString("theme_pack", value).apply()
    }

    fun updateBackground(type: String) {
        backgroundType = type
        backgroundVersion += 1
        prefs.edit().putString("bg_type", type).putInt("bg_version", backgroundVersion).apply()
    }

    fun updateBackgroundDim(value: Float) {
        backgroundDim = value
        prefs.edit().putFloat("bg_dim", value).apply()
    }

    fun updateSoundEnabled(value: Boolean) {
        soundEnabled = value
        prefs.edit().putBoolean("sound_on", value).apply()
    }

    fun updateCompletionSound(value: String) {
        completionSound = value
        prefs.edit().putString("completion_sound", value).apply()
    }

    fun updateCompletionVolume(value: Float) {
        completionVolume = value
        prefs.edit().putFloat("completion_volume", value).apply()
    }

    fun updateVoiceLanguage(value: String) {
        voiceLanguage = value
        prefs.edit().putString("voice_language", value).apply()
    }

    // True once, so the one-time clean-up of old undated tasks runs only a single time.
    fun takeUndatedFixFlag(): Boolean {
        if (prefs.getBoolean("undated_fixed", false)) return false
        prefs.edit().putBoolean("undated_fixed", true).apply()
        return true
    }

    fun updateAlarmSound(value: String) {
        alarmSound = value
        prefs.edit().putString("alarm_sound", value).apply()
    }

    fun updateLanguage(value: String) {
        language = value
        prefs.edit().putString("language", value).apply()
    }

    fun updateCompactCards(value: Boolean) {
        compactCards = value
        prefs.edit().putBoolean("compact", value).apply()
    }

    fun updateWeekStart(value: Int) {
        weekStart = value
        prefs.edit().putInt("week_start", value).apply()
    }

    fun updateCelebrations(value: Boolean) {
        celebrations = value
        prefs.edit().putBoolean("celebrations", value).apply()
    }

    fun updateWidgetShowAll(value: Boolean) {
        widgetShowAll = value
        prefs.edit().putBoolean("widget_all", value).apply()
    }

    fun bumpEmoji(emoji: String) {
        val map = emojiCounts.toMutableMap()
        map[emoji] = (map[emoji] ?: 0) + 1
        emojiCounts = map
        prefs.edit().putString("emoji_counts", map.entries.joinToString(",") { it.key + ":" + it.value }).apply()
    }

    fun topEmojis(count: Int): List<String> =
        emojiCounts.entries.sortedByDescending { it.value }.take(count).map { it.key }

    fun effectiveLanguageTag(): String =
        VoiceLanguage.tag(language, voiceLanguage, Locale.getDefault().toLanguageTag())

    // The first version used harsher sounds, so the old names now point to the softer ones.
    private fun migrateSound(value: String): String = when (value) {
        "ding" -> "soft"
        "chime" -> "deep"
        "pop" -> "bubble"
        else -> value
    }

    private fun parseCounts(text: String): Map<String, Int> {
        val result = HashMap<String, Int>()
        for (part in text.split(",")) {
            val i = part.lastIndexOf(':')
            if (i <= 0) continue
            val n = part.substring(i + 1).toIntOrNull() ?: continue
            result[part.substring(0, i)] = n
        }
        return result
    }

    companion object {
        @Volatile
        private var instance: AppSettings? = null

        fun get(context: Context): AppSettings =
            instance ?: synchronized(this) {
                instance ?: AppSettings(context.applicationContext ?: context).also { instance = it }
            }
    }
}
