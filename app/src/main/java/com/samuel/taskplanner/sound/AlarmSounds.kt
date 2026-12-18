package com.samuel.taskplanner.sound

import android.content.Context
import android.net.Uri
import java.io.File

// Turns an alarm sound setting into something the player can open.
// Settings look like: "" (default), "builtin:bell", "file:///...", or a phone ringtone address.
object AlarmSounds {
    const val PREFIX = "builtin:"

    fun resolve(context: Context, spec: String?): Uri? {
        if (spec.isNullOrEmpty()) return null
        if (!spec.startsWith(PREFIX)) return Uri.parse(spec)
        val id = spec.removePrefix(PREFIX)
        if (id !in ToneSynth.ALARM_IDS) return null
        return try {
            val file = File(context.filesDir, "alarm_builtin_" + id + ".wav")
            if (!file.exists() || file.length() < 100) {
                file.writeBytes(ToneSynth.wavBytes(ToneSynth.alarm(id)))
            }
            Uri.fromFile(file)
        } catch (e: Exception) {
            null
        }
    }
}
