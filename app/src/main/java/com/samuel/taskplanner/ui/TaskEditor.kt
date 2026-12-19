package com.samuel.taskplanner.ui

import com.samuel.taskplanner.data.NewTask
import com.samuel.taskplanner.settings.AppSettings
import android.text.format.DateFormat
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuel.taskplanner.MainViewModel
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.SubtaskEntity
import com.samuel.taskplanner.data.TaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private data class SubDraft(val key: Long, val title: String, val done: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditor(taskId: Long, vm: MainViewModel, initialDate: String? = null, onClose: () -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val existing = remember(taskId) { items.firstOrNull { it.task.id == taskId } }
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var title by rememberSaveable { mutableStateOf(existing?.task?.title ?: "") }
    var notes by rememberSaveable { mutableStateOf(existing?.task?.notes ?: "") }
    var emoji by rememberSaveable { mutableStateOf(existing?.task?.emoji ?: "\uD83D\uDCDD") }
    var categoryId by rememberSaveable { mutableStateOf(existing?.task?.categoryId) }
    var starred by rememberSaveable { mutableStateOf(existing?.task?.starred ?: false) }
    var dueDate by rememberSaveable {
        mutableStateOf(if (existing != null) existing.task.dueDate else NewTask.dueDate(initialDate))
    }
    var dueMinutes by rememberSaveable { mutableStateOf(existing?.task?.dueMinutes) }
    var reminderMode by rememberSaveable { mutableIntStateOf(existing?.task?.reminderMode ?: 0) }
    var reminderOffset by rememberSaveable { mutableIntStateOf(existing?.task?.reminderOffset ?: 0) }
    var repeatType by rememberSaveable { mutableIntStateOf(existing?.task?.repeatType ?: 0) }
    var repeatDays by rememberSaveable { mutableIntStateOf(existing?.task?.repeatDays ?: 0) }
    var intervalText by rememberSaveable {
        mutableStateOf(if (existing?.task?.repeatType == 5) (existing?.task?.repeatInterval ?: 2).toString() else "2")
    }
    var alarmSound by rememberSaveable { mutableStateOf(existing?.task?.alarmSound) }
    var showAlarmDialog by remember { mutableStateOf(false) }
    val alarmPickers = rememberAlarmPickers { alarmSound = it.ifEmpty { null } }
    var newSub by rememberSaveable { mutableStateOf("") }
    var nextKey by remember { mutableLongStateOf(1L) }
    val subs = remember {
        mutableStateListOf<SubDraft>().apply {
            existing?.subtasks?.forEach { add(SubDraft(it.id, it.title, it.done)) }
        }
    }
    var showEmoji by remember { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    val startVoice = rememberVoiceInput { text ->
        title = if (title.isBlank()) text else title.trimEnd() + " " + text
    }

    fun addSub() {
        val t = newSub.trim()
        if (t.isNotEmpty()) {
            subs.add(SubDraft(-(nextKey++), t, false))
            newSub = ""
        }
    }

    fun save() {
        val completedAt: Long? = existing?.task?.completedAt
        val base = existing?.task ?: TaskEntity(title = "")
        val task = base.copy(
            title = title.trim(),
            notes = notes.trim(),
            categoryId = categoryId,
            emoji = emoji,
            starred = starred,
            dueDate = if (existing == null) NewTask.dueDate(dueDate) else dueDate,
            dueMinutes = if (dueDate != null || existing == null) dueMinutes else null,
            progress = if (completedAt != null) 100 else 0,
            reminderMode = if (dueDate != null || existing == null) reminderMode else 0,
            alarmSound = if (reminderMode == 2) alarmSound else null,
            reminderOffset = reminderOffset,
            repeatType = repeatType,
            repeatInterval = if (repeatType == 5) (intervalText.toIntOrNull()?.coerceIn(1, 365) ?: 1) else 1,
            repeatDays = if (repeatType == 2) {
                if (repeatDays == 0) 1 shl ((parseDate(dueDate) ?: LocalDate.now()).dayOfWeek.value - 1) else repeatDays
            } else {
                0
            },
            completedAt = completedAt
        )
        AppSettings.get(context).bumpEmoji(emoji)
        vm.saveTask(
            task,
            subs.map { SubtaskEntity(taskId = task.id, title = it.title, done = it.done) }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            GradientTopBar(
                title = {
                    Text(stringResource(if (existing == null) R.string.new_task else R.string.edit_task))
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = {
                            vm.deleteTask(existing)
                            onClose()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                    TextButton(
                        onClick = {
                            save()
                            onClose()
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color.White,
                            disabledContentColor = Color.White.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { showEmoji = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) { Text(emoji, fontSize = 28.sp) }
                }
                OutlinedTextField(
                colors = fieldColors(),
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.task_title)) },
                    maxLines = 3,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = startVoice) {
                    Text("\uD83C\uDFA4", fontSize = 24.sp)
                }
                IconButton(onClick = { starred = !starred }) {
                    Text(
                        if (starred) "\u2605" else "\u2606",
                        fontSize = 28.sp,
                        color = if (starred) Color(0xFFFFB300) else mutedOnBackdrop()
                    )
                }
            }

            OutlinedTextField(
                colors = fieldColors(),
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.notes)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.category), style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BigFilterChip(
                    selected = categoryId == null,
                    label = stringResource(R.string.no_category),
                    onClick = { categoryId = null }
                )
                categories.forEach { c ->
                    BigFilterChip(
                        selected = categoryId == c.id,
                        label = c.emoji + " " + c.name,
                        onClick = { categoryId = c.id }
                    )
                }
            }

            Text(stringResource(R.string.due_date), style = MaterialTheme.typography.titleSmall)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val parsed = parseDate(dueDate)
                OutlinedButton(onClick = { showDate = true }, colors = backdropOutlinedButtonColors()) {
                    Text(if (parsed != null) formatDate(parsed) else stringResource(R.string.set_date))
                }
                OutlinedButton(onClick = { showTime = true }, enabled = parsed != null, colors = backdropOutlinedButtonColors()) {
                    Text(dueMinutes?.let { formatTime(it) } ?: stringResource(R.string.set_time))
                }
                if (parsed != null && existing != null) {
                    TextButton(onClick = {
                        dueDate = null
                        dueMinutes = null
                    }, colors = backdropTextButtonColors()) {
                        Text(stringResource(R.string.remove_date))
                    }
                }
            }

            Text(stringResource(R.string.reminder), style = MaterialTheme.typography.titleSmall)
            if (dueDate == null) {
                Text(
                    stringResource(R.string.reminder_needs_date),
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedOnBackdrop()
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BigFilterChip(selected = reminderMode == 0, label = stringResource(R.string.reminder_none)) {
                        reminderMode = 0
                    }
                    BigFilterChip(
                        selected = reminderMode == 1,
                        label = "\uD83D\uDD14 " + stringResource(R.string.reminder_notification)
                    ) {
                        reminderMode = 1
                        askNotifications()
                    }
                    BigFilterChip(
                        selected = reminderMode == 2,
                        label = "\u23F0 " + stringResource(R.string.reminder_alarm)
                    ) {
                        reminderMode = 2
                        askNotifications()
                    }
                }
                if (reminderMode != 0) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(0, 10, 60, 1440).forEach { off ->
                            BigFilterChip(selected = reminderOffset == off, label = offsetLabel(off)) {
                                reminderOffset = off
                            }
                        }
                    }
                }
                if (reminderMode == 2) {
                    OutlinedButton(onClick = { showAlarmDialog = true }, colors = backdropOutlinedButtonColors()) {
                        Text("\uD83D\uDD0A " + stringResource(R.string.alarm_sound) + ": " + alarmLabel(alarmSound))
                    }
                }
                if (reminderMode == 2 && !Permissions.fullScreenAllowed(context)) {
                    TextButton(onClick = { Permissions.openFullScreenSettings(context) }, colors = backdropTextButtonColors()) {
                        Text(stringResource(R.string.allow_fullscreen))
                    }
                }
            }

            Text(stringResource(R.string.repeat), style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    0 to R.string.repeat_none,
                    1 to R.string.repeat_daily,
                    2 to R.string.repeat_weekly,
                    3 to R.string.repeat_monthly,
                    4 to R.string.repeat_yearly,
                    5 to R.string.repeat_custom
                ).forEach { (type, label) ->
                    BigFilterChip(selected = repeatType == type, label = stringResource(label)) {
                        repeatType = type
                    }
                }
            }
            if (repeatType == 2) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..7).forEach { d ->
                        val bit = 1 shl (d - 1)
                        BigFilterChip(selected = (repeatDays and bit) != 0, label = weekdayShort(d)) {
                            repeatDays = repeatDays xor bit
                        }
                    }
                }
            }
            if (repeatType == 5) {
                OutlinedTextField(
                colors = fieldColors(),
                    value = intervalText,
                    onValueChange = { v -> intervalText = v.filter { it.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.repeat_every_days)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(stringResource(R.string.subtasks), style = MaterialTheme.typography.titleSmall)
            subs.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = s.done,
                        onCheckedChange = { checked ->
                            val i = subs.indexOfFirst { it.key == s.key }
                            if (i >= 0) subs[i] = s.copy(done = checked)
                        }
                    )
                    Text(
                        s.title,
                        modifier = Modifier.weight(1f),
                        textDecoration = if (s.done) TextDecoration.LineThrough else null
                    )
                    IconButton(onClick = { subs.removeAll { it.key == s.key } }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.delete))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                colors = fieldColors(),
                    value = newSub,
                    onValueChange = { newSub = it },
                    placeholder = { Text(stringResource(R.string.add_subtask)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addSub() }),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { addSub() }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
                }
            }
        }
    }

    if (showAlarmDialog) {
        AlarmSoundDialog(
            current = alarmSound,
            pickers = alarmPickers,
            onChosen = { alarmSound = it },
            onDismiss = { showAlarmDialog = false }
        )
    }

    if (showEmoji) {
        EmojiPickerDialog(
            onPick = {
                emoji = it
                showEmoji = false
            },
            onDismiss = { showEmoji = false }
        )
    }

    if (showDate) {
        val initial = (parseDate(dueDate) ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        dueDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showTime) {
        val start = dueMinutes ?: (9 * 60)
        val state = rememberTimePickerState(
            initialHour = start / 60,
            initialMinute = start % 60,
            is24Hour = DateFormat.is24HourFormat(context)
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    dueMinutes = state.hour * 60 + state.minute
                    showTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTime = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state = state) }
        )
    }
}
