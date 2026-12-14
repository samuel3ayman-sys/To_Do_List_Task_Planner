package com.samuel.taskplanner.ui

import android.text.format.DateFormat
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
import androidx.compose.material3.TopAppBar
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
fun TaskEditor(taskId: Long, vm: MainViewModel, onClose: () -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val existing = remember(taskId) { items.firstOrNull { it.task.id == taskId } }
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf(existing?.task?.title ?: "") }
    var notes by rememberSaveable { mutableStateOf(existing?.task?.notes ?: "") }
    var emoji by rememberSaveable { mutableStateOf(existing?.task?.emoji ?: "\uD83D\uDCDD") }
    var categoryId by rememberSaveable { mutableStateOf(existing?.task?.categoryId) }
    var starred by rememberSaveable { mutableStateOf(existing?.task?.starred ?: false) }
    var dueDate by rememberSaveable { mutableStateOf(existing?.task?.dueDate) }
    var dueMinutes by rememberSaveable { mutableStateOf(existing?.task?.dueMinutes) }
    var progress by rememberSaveable { mutableIntStateOf(existing?.task?.progress ?: 0) }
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

    fun addSub() {
        val t = newSub.trim()
        if (t.isNotEmpty()) {
            subs.add(SubDraft(-(nextKey++), t, false))
            newSub = ""
        }
    }

    fun save() {
        val now = System.currentTimeMillis()
        val hasSubs = subs.isNotEmpty()
        val completedAt: Long? = when {
            hasSubs -> existing?.task?.completedAt
            progress >= 100 -> existing?.task?.completedAt ?: now
            else -> null
        }
        val base = existing?.task ?: TaskEntity(title = "")
        val task = base.copy(
            title = title.trim(),
            notes = notes.trim(),
            categoryId = categoryId,
            emoji = emoji,
            starred = starred,
            dueDate = dueDate,
            dueMinutes = if (dueDate != null) dueMinutes else null,
            progress = if (completedAt != null) 100 else if (hasSubs) 0 else progress,
            completedAt = completedAt
        )
        vm.saveTask(
            task,
            subs.map { SubtaskEntity(taskId = task.id, title = it.title, done = it.done) }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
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
                        enabled = title.isNotBlank()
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
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.task_title)) },
                    maxLines = 3,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { starred = !starred }) {
                    Text(
                        if (starred) "\u2605" else "\u2606",
                        fontSize = 28.sp,
                        color = if (starred) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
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
                FilterChip(
                    selected = categoryId == null,
                    onClick = { categoryId = null },
                    label = { Text(stringResource(R.string.no_category)) }
                )
                categories.forEach { c ->
                    FilterChip(
                        selected = categoryId == c.id,
                        onClick = { categoryId = c.id },
                        label = { Text(c.emoji + " " + c.name) }
                    )
                }
            }

            Text(stringResource(R.string.due_date), style = MaterialTheme.typography.titleSmall)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val parsed = parseDate(dueDate)
                OutlinedButton(onClick = { showDate = true }) {
                    Text(if (parsed != null) formatDate(parsed) else stringResource(R.string.set_date))
                }
                OutlinedButton(onClick = { showTime = true }, enabled = parsed != null) {
                    Text(dueMinutes?.let { formatTime(it) } ?: stringResource(R.string.set_time))
                }
                if (parsed != null) {
                    TextButton(onClick = {
                        dueDate = null
                        dueMinutes = null
                    }) {
                        Text(stringResource(R.string.remove_date))
                    }
                }
            }

            Text(stringResource(R.string.progress), style = MaterialTheme.typography.titleSmall)
            if (subs.isEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 25, 50, 75, 100).forEach { p ->
                        FilterChip(
                            selected = progress == p,
                            onClick = { progress = p },
                            label = { Text(if (p == 100) stringResource(R.string.done) else "$p%") }
                        )
                    }
                }
            } else {
                val pct = subs.count { it.done } * 100 / subs.size
                Text("$pct%", style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth())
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
