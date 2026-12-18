package com.samuel.taskplanner.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ToneSynthTest {
    private fun peak(pcm: ShortArray): Int = pcm.maxOf { abs(it.toInt()) }

    // Estimated pitch from how often the wave crosses zero in the first `seconds`.
    private fun pitch(pcm: ShortArray, seconds: Double): Double {
        val n = (seconds * ToneSynth.RATE).toInt()
        var crossings = 0
        for (i in 1 until n) if ((pcm[i - 1] < 0) != (pcm[i] < 0)) crossings++
        return crossings / (2.0 * seconds)
    }

    @Test
    fun everyCompletionSoundHasSamples() {
        for (id in ToneSynth.COMPLETION_IDS) assertTrue(id, ToneSynth.completion(id, 0.5f).isNotEmpty())
    }

    @Test
    fun defaultCompletionSoundIsQuiet() {
        val limit = (0.6 * 0.5 * Short.MAX_VALUE).toInt() + 5
        for (id in ToneSynth.COMPLETION_IDS) {
            assertTrue("$id is too loud", peak(ToneSynth.completion(id, 0.5f)) <= limit)
        }
    }

    @Test
    fun volumeScalesTheSound() {
        val quiet = peak(ToneSynth.completion("soft", 0.25f))
        val loud = peak(ToneSynth.completion("soft", 1.0f))
        assertTrue(quiet < loud)
    }

    @Test
    fun zeroVolumeIsSilent() {
        assertEquals(0, peak(ToneSynth.completion("soft", 0f)))
    }

    @Test
    fun softSoundIsLowPitched() {
        val hz = pitch(ToneSynth.completion("soft", 0.5f), 0.05)
        assertTrue("pitch was $hz", hz in 450.0..600.0)
    }

    @Test
    fun deepSoundIsLowerThanSoftSound() {
        val soft = pitch(ToneSynth.completion("soft", 0.5f), 0.05)
        val deep = pitch(ToneSynth.completion("deep", 0.5f), 0.05)
        assertTrue(deep < soft)
    }

    @Test
    fun alarmsAreLoudButNotClipped() {
        for (id in ToneSynth.ALARM_IDS) {
            val p = peak(ToneSynth.alarm(id))
            assertTrue("$id peak $p", p in 20000..Short.MAX_VALUE.toInt())
        }
    }

    @Test
    fun wavFileHasAValidHeader() {
        val pcm = ToneSynth.completion("soft", 0.5f)
        val wav = ToneSynth.wavBytes(pcm)
        assertEquals("RIFF", String(wav, 0, 4))
        assertEquals("WAVE", String(wav, 8, 4))
        assertEquals("fmt ", String(wav, 12, 4))
        assertEquals("data", String(wav, 36, 4))
        assertEquals(44 + pcm.size * 2, wav.size)
        val rate = (wav[24].toInt() and 0xFF) or ((wav[25].toInt() and 0xFF) shl 8) or
            ((wav[26].toInt() and 0xFF) shl 16)
        assertEquals(ToneSynth.RATE, rate)
    }
}
