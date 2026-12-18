package com.samuel.taskplanner.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Generates the built-in sounds as plain numbers, so they can be tested without a phone.
object ToneSynth {
    const val RATE = 22050

    val COMPLETION_IDS = listOf("soft", "deep", "bubble", "marimba", "tick")
    val ALARM_IDS = listOf("beep", "bell", "rise", "digital")

    // Highest level (0 to 1) a completion sound reaches when the volume slider is at 100%.
    private const val COMPLETION_MAX_GAIN = 0.6

    private class Note(
        val start: Double,
        val duration: Double,
        val freq: Double,
        val decay: Double,
        val amp: Double = 1.0,
        val freqEnd: Double = freq,
        val overtones: List<Pair<Int, Double>> = emptyList(),
        val attack: Double = 0.01
    )

    private fun render(notes: List<Note>, seconds: Double): DoubleArray {
        val total = (seconds * RATE).toInt()
        val out = DoubleArray(total)
        for (n in notes) {
            val begin = (n.start * RATE).toInt()
            val length = (n.duration * RATE).toInt()
            var phase = 0.0
            for (i in 0 until length) {
                val index = begin + i
                if (index >= total) break
                val t = i.toDouble() / RATE
                val f = n.freq + (n.freqEnd - n.freq) * (t / n.duration)
                phase += 2.0 * PI * f / RATE
                var s = sin(phase)
                for ((multiple, level) in n.overtones) s += level * sin(phase * multiple)
                val fadeIn = min(1.0, t / n.attack)
                val fadeOut = min(1.0, (n.duration - t) / 0.01)
                out[index] += s * exp(-t * n.decay) * fadeIn * fadeOut * n.amp
            }
        }
        return out
    }

    // Scales so the loudest point equals `gain` (never louder), then converts to 16-bit.
    private fun toPcm(samples: DoubleArray, gain: Double): ShortArray {
        var peak = 0.0
        for (s in samples) peak = max(peak, abs(s))
        val scale = if (peak > 0.0) gain / peak else 0.0
        return ShortArray(samples.size) { (samples[it] * scale * Short.MAX_VALUE).toInt().toShort() }
    }

    // Short, low and soft sounds for completing a task. `volume` is 0 to 1.
    fun completion(id: String, volume: Float): ShortArray {
        val gain = volume.coerceIn(0f, 1f) * COMPLETION_MAX_GAIN
        val samples = when (id) {
            "deep" -> render(
                listOf(
                    Note(0.00, 0.70, 392.00, 5.0),
                    Note(0.13, 0.70, 493.88, 5.0, 0.9),
                    Note(0.26, 0.80, 587.33, 5.0, 0.8)
                ), 1.1
            )
            "bubble" -> render(listOf(Note(0.0, 0.16, 330.0, 18.0, freqEnd = 620.0)), 0.2)
            "marimba" -> render(listOf(Note(0.0, 0.45, 440.0, 10.0, overtones = listOf(4 to 0.25))), 0.5)
            "tick" -> render(listOf(Note(0.0, 0.05, 600.0, 60.0, attack = 0.002)), 0.06)
            else -> render(
                listOf(
                    Note(0.00, 0.55, 523.25, 7.0),
                    Note(0.09, 0.55, 659.25, 7.0, 0.8)
                ), 0.7
            )
        }
        return toPcm(samples, gain)
    }

    // Loopable alarm patterns. Alarms are meant to be loud.
    fun alarm(id: String): ShortArray {
        val samples = when (id) {
            "bell" -> render(
                listOf(
                    Note(0.0, 1.2, 659.25, 3.5, overtones = listOf(2 to 0.5, 3 to 0.3)),
                    Note(1.0, 1.2, 659.25, 3.5, overtones = listOf(2 to 0.5, 3 to 0.3))
                ), 2.2
            )
            "rise" -> render(
                listOf(
                    Note(0.0, 0.28, 440.00, 2.0),
                    Note(0.3, 0.28, 554.37, 2.0),
                    Note(0.6, 0.28, 659.25, 2.0)
                ), 1.6
            )
            "digital" -> render(
                (0 until 6).map { Note(it * 0.1, 0.09, if (it % 2 == 0) 1000.0 else 800.0, 0.0) }, 1.4
            )
            else -> render(
                (0 until 3).map { Note(it * 0.33, 0.18, 880.0, 0.0, overtones = listOf(3 to 0.3)) }, 1.6
            )
        }
        return toPcm(samples, 0.85)
    }

    // A WAV file (16-bit, mono) around the samples.
    fun wavBytes(pcm: ShortArray, rate: Int = RATE): ByteArray {
        val dataSize = pcm.size * 2
        val out = ByteArray(44 + dataSize)
        fun putInt(offset: Int, value: Int) {
            for (i in 0 until 4) out[offset + i] = ((value shr (8 * i)) and 0xFF).toByte()
        }
        fun putShort(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value shr 8) and 0xFF).toByte()
        }
        "RIFF".forEachIndexed { i, c -> out[i] = c.code.toByte() }
        putInt(4, 36 + dataSize)
        "WAVE".forEachIndexed { i, c -> out[8 + i] = c.code.toByte() }
        "fmt ".forEachIndexed { i, c -> out[12 + i] = c.code.toByte() }
        putInt(16, 16)
        putShort(20, 1)
        putShort(22, 1)
        putInt(24, rate)
        putInt(28, rate * 2)
        putShort(32, 2)
        putShort(34, 16)
        "data".forEachIndexed { i, c -> out[36 + i] = c.code.toByte() }
        putInt(40, dataSize)
        for (i in pcm.indices) putShort(44 + i * 2, pcm[i].toInt())
        return out
    }
}
