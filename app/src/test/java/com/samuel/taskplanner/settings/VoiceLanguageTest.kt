package com.samuel.taskplanner.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceLanguageTest {
    @Test
    fun followsTheAppLanguage() {
        assertEquals("ar-EG", VoiceLanguage.tag("ar", "", "en-US"))
        assertEquals("es-ES", VoiceLanguage.tag("es", "", "en-US"))
        assertEquals("fr-FR", VoiceLanguage.tag("fr", "", "en-US"))
        assertEquals("hi-IN", VoiceLanguage.tag("hi", "", "en-US"))
        assertEquals("en-US", VoiceLanguage.tag("en", "", "ar-EG"))
    }

    @Test
    fun followsThePhoneWhenTheAppLanguageIsAutomatic() {
        assertEquals("en-US", VoiceLanguage.tag("", "", "en-GB"))
        assertEquals("ar-EG", VoiceLanguage.tag("", "", "ar-SA"))
    }

    @Test
    fun aVoiceChoiceWinsOverTheAppLanguage() {
        assertEquals("ar-EG", VoiceLanguage.tag("en", "ar-EG", "en-US"))
        assertEquals("es-ES", VoiceLanguage.tag("fr", "es-ES", "en-US"))
    }

    @Test
    fun unknownLanguagesPassThrough() {
        assertEquals("de-DE", VoiceLanguage.tag("", "", "de-DE"))
    }
}
