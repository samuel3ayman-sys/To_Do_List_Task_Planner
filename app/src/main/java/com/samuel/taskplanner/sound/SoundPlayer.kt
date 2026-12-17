package com.samuel.taskplanner.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.samuel.taskplanner.settings.AppSettings
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

// Plays the short sound when a task is completed. The built-in sounds are generated, so no files are needed.
object SoundPlayer {
    private const val RATE = 22050

    val BUILT_IN = listOf("ding", "chime", "pop", "system")

    fun playCompletion(context: Context) {
        val settings = AppSettings.get(context)
        if (!settings.soundEnabled) return
        play(context, settings.completionSound)
    }

    // Also used to preview a sound in Settings.
    fun play(context: Context, choice: String) {
        try {
            when {
                choice == "ding" || choice == "chime" || choice == "pop" -> playTone(choice)
                choice == "system" -> {
                    RingtoneManager.getRingtone(
                        context,
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    )?.play()
                }
                choice.isNotEmpty() -> playFile(context, Uri.parse(choice))
            }
        } catch (e: Exception) {
            // a sound that cannot play is simply skipped
        }
    }

    private fun playFile(context: Context, uri: Uri) {
        val player = MediaPlayer()
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        player.setDataSource(context, uri)
        player.setOnCompletionListener { it.release() }
        player.setOnErrorListener { mp, _, _ ->
            mp.release()
            true
        }
        player.prepare()
        player.start()
    }

    private fun playTone(kind: String) {
        val data = pcm(kind)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(data, 0, data.size)
        track.play()
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                track.release()
            } catch (e: Exception) {
                // already released
            }
        }, 1500)
    }

    private fun pcm(kind: String): ShortArray {
        // frequency, start time in seconds
        val notes: List<Pair<Double, Double>> = when (kind) {
            "chime" -> listOf(784.0 to 0.0, 988.0 to 0.12, 1318.0 to 0.24)
            "pop" -> listOf(560.0 to 0.0)
            else -> listOf(880.0 to 0.0, 1320.0 to 0.09)
        }
        val noteSeconds = if (kind == "pop") 0.14 else 0.4
        val decay = if (kind == "pop") 28.0 else 7.0
        val total = ((notes.last().second + noteSeconds) * RATE).toInt()
        val out = ShortArray(total)
        for ((freq, start) in notes) {
            val offset = (start * RATE).toInt()
            val length = (noteSeconds * RATE).toInt()
            for (i in 0 until length) {
                val index = offset + i
                if (index >= total) break
                val t = i.toDouble() / RATE
                val f = if (kind == "pop") freq * (1.0 - t * 3.0) else freq
                val value = sin(2.0 * PI * f * t) * exp(-t * decay) * 0.45
                val mixed = out[index] + (value * Short.MAX_VALUE).toInt()
                out[index] = mixed.coerceIn(-32768, 32767).toShort()
            }
        }
        return out
    }
}
