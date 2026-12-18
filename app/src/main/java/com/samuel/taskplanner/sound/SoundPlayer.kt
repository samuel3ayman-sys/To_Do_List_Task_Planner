package com.samuel.taskplanner.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.samuel.taskplanner.settings.AppSettings

// Plays the short sound when a task is completed, and previews sounds in Settings.
object SoundPlayer {
    private var preview: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    fun playCompletion(context: Context) {
        val settings = AppSettings.get(context)
        if (!settings.soundEnabled) return
        play(context, settings.completionSound)
    }

    fun play(context: Context, choice: String) {
        val volume = AppSettings.get(context).completionVolume
        try {
            when {
                choice in ToneSynth.COMPLETION_IDS -> playTone(choice, volume)
                choice == "system" -> {
                    val ringtone = RingtoneManager.getRingtone(
                        context,
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    )
                    if (Build.VERSION.SDK_INT >= 28) ringtone?.volume = volume
                    ringtone?.play()
                }
                choice.isNotEmpty() -> playFile(context, Uri.parse(choice), volume)
            }
        } catch (e: Exception) {
            // a sound that cannot play is simply skipped
        }
    }

    private fun playFile(context: Context, uri: Uri, volume: Float) {
        val player = MediaPlayer()
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        player.setDataSource(context, uri)
        player.setVolume(volume, volume)
        player.setOnCompletionListener { it.release() }
        player.setOnErrorListener { mp, _, _ ->
            mp.release()
            true
        }
        player.prepare()
        player.start()
    }

    private fun playTone(id: String, volume: Float) {
        val data = ToneSynth.completion(id, volume)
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
                    .setSampleRate(ToneSynth.RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(data, 0, data.size)
        track.play()
        handler.postDelayed({
            try {
                track.release()
            } catch (e: Exception) {
                // already released
            }
        }, 2000)
    }

    // Plays an alarm sound for three seconds so the user can hear their choice.
    fun previewAlarm(context: Context, spec: String?) {
        stopPreview()
        val uri = AlarmSounds.resolve(context, spec)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: return
        try {
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setDataSource(context, uri)
            player.isLooping = true
            player.prepare()
            player.start()
            preview = player
            handler.postDelayed({ stopPreview() }, 3000)
        } catch (e: Exception) {
            stopPreview()
        }
    }

    private fun stopPreview() {
        try {
            preview?.stop()
        } catch (e: Exception) {
            // not playing
        }
        preview?.release()
        preview = null
    }
}
