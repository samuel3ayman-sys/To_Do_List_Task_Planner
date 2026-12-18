package com.samuel.taskplanner.reminders

import com.samuel.taskplanner.sound.AlarmSounds
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

// Plays the alarm sound and vibration until the user reacts or five minutes pass.
class AlarmService : Service() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var title: String = ""
    private val timeout = Runnable {
        Notifications.postMissed(applicationContext, title)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val taskId = intent?.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0L) ?: 0L
        title = intent?.getStringExtra(Notifications.EXTRA_TITLE) ?: ""
        val emoji = intent?.getStringExtra(Notifications.EXTRA_EMOJI) ?: ""
        val sound = intent?.getStringExtra(Notifications.EXTRA_SOUND)

        Notifications.ensureChannels(this)
        val notification = Notifications.buildAlarm(this, Notifications.CH_ALARM, taskId, title, emoji, sound)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                Notifications.ALARM_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(Notifications.ALARM_NOTIFICATION_ID, notification)
        }

        startSound(AlarmSounds.resolve(this, sound))
        startVibration()
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, 5 * 60 * 1000L)
        return START_NOT_STICKY
    }

    private fun startSound(custom: Uri?) {
        stopSound()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val candidates = listOfNotNull(
            custom,
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        )
        for (uri in candidates) {
            try {
                val mp = MediaPlayer()
                mp.setAudioAttributes(attrs)
                mp.setDataSource(this, uri)
                mp.isLooping = true
                mp.prepare()
                mp.start()
                player = mp
                return
            } catch (e: Exception) {
                // try the next sound
            }
        }
    }

    private fun stopSound() {
        try {
            player?.stop()
        } catch (e: Exception) {
            // ignore
        }
        player?.release()
        player = null
    }

    @Suppress("DEPRECATION")
    private fun startVibration() {
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = v
        v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0))
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeout)
        stopSound()
        vibrator?.cancel()
        sendBroadcast(Intent(Notifications.ACTION_ALARM_STOPPED).setPackage(packageName))
        super.onDestroy()
    }
}
