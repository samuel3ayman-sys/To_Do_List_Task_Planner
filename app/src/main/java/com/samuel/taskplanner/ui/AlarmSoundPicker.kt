package com.samuel.taskplanner.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.IntentCompat
import com.samuel.taskplanner.R
import com.samuel.taskplanner.sound.AlarmSounds
import com.samuel.taskplanner.sound.SoundPlayer
import com.samuel.taskplanner.sound.ToneSynth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Copies a chosen audio file into the app, so it keeps working after the original is moved or deleted.
internal fun copyAudio(context: Context, uri: Uri, name: String): String? = try {
    val file = File(context.filesDir, name)
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { out -> input.copyTo(out) }
    }
    Uri.fromFile(file).toString()
} catch (e: Exception) {
    null
}

class AlarmPickers(val chooseFile: () -> Unit, val choosePhoneTone: () -> Unit)

// Sets up the two system pickers (audio file, phone alarm tones). Call it once at the top of a screen.
// onPicked receives the chosen sound, or an empty text when the default was picked.
@Composable
fun rememberAlarmPickers(onPicked: (String) -> Unit): AlarmPickers {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(onPicked)
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    copyAudio(context, uri, "alarm_" + System.currentTimeMillis())
                }
                if (saved != null) {
                    current(saved)
                    SoundPlayer.previewAlarm(context, saved)
                } else {
                    Toast.makeText(context, R.string.sound_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val toneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val picked = IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            current(picked?.toString() ?: "")
        }
    }
    return remember {
        AlarmPickers(
            chooseFile = { fileLauncher.launch(arrayOf("audio/*")) },
            choosePhoneTone = {
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                try {
                    toneLauncher.launch(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, R.string.sound_failed, Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

@Composable
fun alarmLabel(spec: String?): String = when {
    spec.isNullOrEmpty() -> stringResource(R.string.alarm_default)
    spec.startsWith(AlarmSounds.PREFIX) -> when (spec.removePrefix(AlarmSounds.PREFIX)) {
        "beep" -> stringResource(R.string.alarm_beep)
        "bell" -> stringResource(R.string.alarm_bell)
        "rise" -> stringResource(R.string.alarm_rise)
        "digital" -> stringResource(R.string.alarm_digital)
        else -> stringResource(R.string.alarm_default)
    }
    spec.startsWith("file:") -> stringResource(R.string.sound_file)
    else -> stringResource(R.string.alarm_phone_tones)
}

// current = null or empty means "use the default alarm sound".
@Composable
fun AlarmSoundDialog(
    current: String?,
    pickers: AlarmPickers,
    onChosen: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val key = when {
        current.isNullOrEmpty() -> "default"
        current.startsWith(AlarmSounds.PREFIX) -> current.removePrefix(AlarmSounds.PREFIX)
        current.startsWith("file:") -> "file"
        else -> "phone"
    }
    val names = mapOf(
        "default" to stringResource(R.string.alarm_default),
        "beep" to stringResource(R.string.alarm_beep),
        "bell" to stringResource(R.string.alarm_bell),
        "rise" to stringResource(R.string.alarm_rise),
        "digital" to stringResource(R.string.alarm_digital),
        "phone" to stringResource(R.string.alarm_phone_tones),
        "file" to stringResource(R.string.sound_file)
    )
    val order = listOf("default") + ToneSynth.ALARM_IDS + listOf("phone", "file")
    ChoiceDialog(
        title = stringResource(R.string.alarm_sound),
        options = order.map { it to (names[it] ?: it) },
        selected = key,
        onSelect = { choice ->
            when (choice) {
                "default" -> onChosen(null)
                "phone" -> pickers.choosePhoneTone()
                "file" -> pickers.chooseFile()
                else -> {
                    val spec = AlarmSounds.PREFIX + choice
                    onChosen(spec)
                    SoundPlayer.previewAlarm(context, spec)
                }
            }
        },
        onDismiss = onDismiss
    )
}
