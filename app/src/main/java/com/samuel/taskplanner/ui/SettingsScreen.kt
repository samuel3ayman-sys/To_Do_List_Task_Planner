package com.samuel.taskplanner.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import com.samuel.taskplanner.R
import com.samuel.taskplanner.reminders.ReminderScheduler
import com.samuel.taskplanner.settings.AppSettings
import com.samuel.taskplanner.settings.LocaleHelper
import com.samuel.taskplanner.sound.SoundPlayer
import com.samuel.taskplanner.widget.TaskWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private const val FEEDBACK_EMAIL = "samuel3ayman@gmail.com"

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun saveBackground(context: Context, uri: Uri): Boolean = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    if (bitmap == null) {
        false
    } else {
        val orientation = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val finalBitmap = if (degrees != 0f) {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
        } else {
            bitmap
        }
        backgroundFile(context).outputStream().use { finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        true
    }
} catch (e: Exception) {
    false
}

private fun copyAudio(context: Context, uri: Uri, name: String): String? = try {
    val file = File(context.filesDir, name)
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { out -> input.copyTo(out) }
    }
    Uri.fromFile(file).toString()
} catch (e: Exception) {
    null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = AppSettings.get(context)
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf("") }
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }
    val notificationsOk = Permissions.notificationsAllowed(context)
    val fullScreenOk = Permissions.fullScreenAllowed(context)

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { saveBackground(context, uri) }
                if (ok) settings.updateBackground("image")
                else Toast.makeText(context, R.string.picture_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    val completionFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { copyAudio(context, uri, "completion_sound") }
                if (saved != null) {
                    settings.updateCompletionSound(saved)
                    SoundPlayer.play(context, saved)
                } else {
                    Toast.makeText(context, R.string.sound_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val alarmFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { copyAudio(context, uri, "alarm_sound") }
                if (saved != null) settings.updateAlarmSound(saved)
                else Toast.makeText(context, R.string.sound_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val picked = IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            settings.updateAlarmSound(picked?.toString() ?: "")
        }
    }

    val modeLabels = listOf(
        0 to stringResource(R.string.mode_system),
        1 to stringResource(R.string.mode_light),
        2 to stringResource(R.string.mode_dark)
    )
    val packName = stringResource(packById(settings.themePack).nameRes)
    val backgroundLabels = listOf(
        "none" to stringResource(R.string.bg_none),
        "gradient" to stringResource(R.string.bg_gradient),
        "snow" to stringResource(R.string.bg_snow),
        "stars" to stringResource(R.string.bg_stars),
        "aurora" to stringResource(R.string.bg_aurora),
        "image" to stringResource(R.string.bg_photo)
    )
    val completionLabels = listOf(
        "ding" to stringResource(R.string.sound_ding),
        "chime" to stringResource(R.string.sound_chime),
        "pop" to stringResource(R.string.sound_pop),
        "system" to stringResource(R.string.sound_system),
        "file" to stringResource(R.string.sound_file)
    )
    val completionKey = when {
        settings.completionSound in SoundPlayer.BUILT_IN -> settings.completionSound
        else -> "file"
    }
    val alarmKey = when {
        settings.alarmSound.isEmpty() -> "default"
        settings.alarmSound.startsWith("file:") -> "file"
        else -> "phone"
    }
    val alarmLabels = listOf(
        "default" to stringResource(R.string.alarm_default),
        "phone" to stringResource(R.string.alarm_phone_tones),
        "file" to stringResource(R.string.sound_file)
    )
    val languageOptions = LocaleHelper.LANGUAGES.map { (tag, name) ->
        tag to (if (tag.isEmpty()) stringResource(R.string.lang_system) else name)
    }
    val weekOptions = listOf(0 to stringResource(R.string.week_auto)) + listOf(6, 7, 1).map {
        it to DayOfWeek.of(it).getDisplayName(TextStyle.FULL, Locale.getDefault())
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            GradientTopBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Section(stringResource(R.string.section_appearance)) {
                ChoiceRow(stringResource(R.string.theme_mode), modeLabels.first { it.first == settings.themeMode }.second) {
                    dialog = "mode"
                }
                ChoiceRow(stringResource(R.string.theme_pack), packName) { dialog = "pack" }
                ChoiceRow(
                    stringResource(R.string.background),
                    backgroundLabels.first { it.first == settings.backgroundType }.second
                ) { dialog = "bg" }
                if (settings.backgroundType != "none") {
                    Text(stringResource(R.string.bg_dim), style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = settings.backgroundDim,
                        onValueChange = { settings.updateBackgroundDim(it) },
                        valueRange = 0f..0.7f
                    )
                }
                SwitchRow(stringResource(R.string.compact_cards), settings.compactCards) { settings.updateCompactCards(it) }
                ChoiceRow(
                    stringResource(R.string.week_start),
                    weekOptions.first { it.first == settings.weekStart }.second
                ) { dialog = "week" }
            }

            Section(stringResource(R.string.section_sounds)) {
                SwitchRow(stringResource(R.string.sound_on_complete), settings.soundEnabled) { settings.updateSoundEnabled(it) }
                ChoiceRow(
                    stringResource(R.string.completion_sound),
                    completionLabels.first { it.first == completionKey }.second
                ) { dialog = "cs" }
                ChoiceRow(
                    stringResource(R.string.alarm_sound),
                    alarmLabels.first { it.first == alarmKey }.second
                ) { dialog = "as" }
            }

            Section(stringResource(R.string.section_language)) {
                ChoiceRow(
                    stringResource(R.string.language),
                    languageOptions.first { it.first == settings.language }.second
                ) { dialog = "lang" }
            }

            Section(stringResource(R.string.settings_reminders)) {
                Text(
                    (if (notificationsOk) "\u2705 " else "\u26A0\uFE0F ") +
                        stringResource(if (notificationsOk) R.string.status_notifications_on else R.string.status_notifications_off)
                )
                Text(
                    (if (fullScreenOk) "\u2705 " else "\u26A0\uFE0F ") +
                        stringResource(if (fullScreenOk) R.string.status_fullscreen_on else R.string.status_fullscreen_off)
                )
                OutlinedButton(
                    onClick = { Permissions.openNotificationSettings(context) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.btn_notification_settings)) }
                if (!fullScreenOk) {
                    OutlinedButton(
                        onClick = { Permissions.openFullScreenSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.allow_fullscreen)) }
                }
                OutlinedButton(
                    onClick = { Permissions.openBatterySettings(context) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.btn_battery_settings)) }
                Button(
                    onClick = {
                        ReminderScheduler.scheduleTest(context, 2)
                        Toast.makeText(context, R.string.test_scheduled, Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.btn_test_alarm)) }
                OutlinedButton(
                    onClick = {
                        ReminderScheduler.scheduleTest(context, 1)
                        Toast.makeText(context, R.string.test_scheduled, Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.btn_test_notification)) }
                Text(
                    stringResource(R.string.settings_reminders_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Section(stringResource(R.string.section_widget)) {
                Button(
                    onClick = {
                        if (!TaskWidgetProvider.requestPin(context)) {
                            Toast.makeText(context, R.string.widget_manual, Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.widget_add)) }
                ChoiceRow(
                    stringResource(R.string.widget_shows),
                    stringResource(if (settings.widgetShowAll) R.string.widget_all else R.string.widget_today)
                ) { dialog = "widget" }
            }

            Section(stringResource(R.string.section_about)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.settings_version, version))
                OutlinedButton(
                    onClick = {
                        val body = "App: " + version + "\nAndroid: " + Build.VERSION.RELEASE +
                            "\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL + "\n\n"
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                            .putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
                            .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name) + " " + version)
                            .putExtra(Intent.EXTRA_TEXT, body)
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, R.string.feedback_no_app, Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.send_feedback)) }
            }
        }
    }

    when (dialog) {
        "mode" -> ChoiceDialog(
            title = stringResource(R.string.theme_mode),
            options = modeLabels,
            selected = settings.themeMode,
            onSelect = { settings.updateThemeMode(it) },
            onDismiss = { dialog = "" }
        )
        "pack" -> ChoiceDialog(
            title = stringResource(R.string.theme_pack),
            options = THEME_PACKS.map { it.id to stringResource(it.nameRes) },
            selected = settings.themePack,
            onSelect = { settings.updateThemePack(it) },
            onDismiss = { dialog = "" },
            leading = { id ->
                val pack = packById(id)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(pack.primaryLight)))
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(pack.secondary)))
                }
            }
        )
        "bg" -> ChoiceDialog(
            title = stringResource(R.string.background),
            options = backgroundLabels,
            selected = settings.backgroundType,
            onSelect = {
                if (it == "image") {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } else {
                    settings.updateBackground(it)
                }
            },
            onDismiss = { dialog = "" }
        )
        "week" -> ChoiceDialog(
            title = stringResource(R.string.week_start),
            options = weekOptions,
            selected = settings.weekStart,
            onSelect = { settings.updateWeekStart(it) },
            onDismiss = { dialog = "" }
        )
        "cs" -> ChoiceDialog(
            title = stringResource(R.string.completion_sound),
            options = completionLabels,
            selected = completionKey,
            onSelect = {
                if (it == "file") {
                    completionFile.launch(arrayOf("audio/*"))
                } else {
                    settings.updateCompletionSound(it)
                    SoundPlayer.play(context, it)
                }
            },
            onDismiss = { dialog = "" }
        )
        "as" -> ChoiceDialog(
            title = stringResource(R.string.alarm_sound),
            options = alarmLabels,
            selected = alarmKey,
            onSelect = {
                when (it) {
                    "default" -> settings.updateAlarmSound("")
                    "file" -> alarmFile.launch(arrayOf("audio/*"))
                    else -> {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        try {
                            ringtonePicker.launch(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, R.string.sound_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            },
            onDismiss = { dialog = "" }
        )
        "lang" -> ChoiceDialog(
            title = stringResource(R.string.language),
            options = languageOptions,
            selected = settings.language,
            onSelect = {
                if (it != settings.language) {
                    settings.updateLanguage(it)
                    context.findActivity()?.recreate()
                }
            },
            onDismiss = { dialog = "" }
        )
        "widget" -> ChoiceDialog(
            title = stringResource(R.string.widget_shows),
            options = listOf(false to stringResource(R.string.widget_today), true to stringResource(R.string.widget_all)),
            selected = settings.widgetShowAll,
            onSelect = {
                settings.updateWidgetShowAll(it)
                TaskWidgetProvider.refresh(context)
            },
            onDismiss = { dialog = "" }
        )
        else -> {}
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun ChoiceRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            value,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    leading: @Composable (T) -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(key)
                                onDismiss()
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = key == selected,
                            onClick = {
                                onSelect(key)
                                onDismiss()
                            }
                        )
                        Spacer(Modifier.width(4.dp))
                        leading(key)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}
