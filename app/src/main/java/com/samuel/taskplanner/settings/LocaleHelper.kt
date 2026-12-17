package com.samuel.taskplanner.settings

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

// Applies the language chosen inside the app.
object LocaleHelper {
    private val systemLocale: Locale = Locale.getDefault()

    val LANGUAGES: List<Pair<String, String>> = listOf(
        "" to "",
        "en" to "English",
        "ar" to "\u0627\u0644\u0639\u0631\u0628\u064A\u0629",
        "es" to "Espa\u00F1ol",
        "fr" to "Fran\u00E7ais",
        "hi" to "\u0939\u093F\u0928\u094D\u0926\u0940"
    )

    fun wrap(base: Context): Context {
        val tag = AppSettings.get(base).language
        if (tag.isEmpty()) {
            Locale.setDefault(systemLocale)
            return base
        }
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
