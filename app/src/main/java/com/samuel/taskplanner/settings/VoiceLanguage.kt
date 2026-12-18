package com.samuel.taskplanner.settings

// Chooses the language the speech recognizer listens for.
object VoiceLanguage {
    // "" means follow the app language.
    val OPTIONS: List<Pair<String, String>> = listOf(
        "" to "",
        "ar-EG" to "\u0627\u0644\u0639\u0631\u0628\u064A\u0629",
        "en-US" to "English",
        "es-ES" to "Espa\u00F1ol",
        "fr-FR" to "Fran\u00E7ais",
        "hi-IN" to "\u0939\u093F\u0928\u094D\u0926\u0940"
    )

    fun tag(appLanguage: String, voicePreference: String, systemTag: String): String {
        if (voicePreference.isNotEmpty()) return voicePreference
        val base = if (appLanguage.isEmpty()) systemTag else appLanguage
        return when (base.substringBefore('-').lowercase()) {
            "ar" -> "ar-EG"
            "es" -> "es-ES"
            "fr" -> "fr-FR"
            "hi" -> "hi-IN"
            "en" -> "en-US"
            else -> base
        }
    }
}
