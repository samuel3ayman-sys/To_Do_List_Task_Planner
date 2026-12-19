package com.samuel.taskplanner.ui

import com.samuel.taskplanner.sound.SoundPlayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuel.taskplanner.MainViewModel
import com.samuel.taskplanner.R
import java.time.LocalDate

private val DETAIL_GREEN = Color(0xFF2E9E5B)
private val DETAIL_RED = Color(0xFFD64545)
private val DETAIL_AMBER = Color(0xFFFFB300)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(taskId: Long, vm: MainViewModel, onBack: () -> Unit, onEdit: () -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val item = items.firstOrNull { it.task.id == taskId }
    var showDate by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (item == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val task = item.task
    val category = categories.firstOrNull { it.id == task.categoryId }
    val accent = if (category != null) Color(category.color) else MaterialTheme.colorScheme.primary
    val due = dueText(task)
    val overdue = isOverdue(task)
    val done = item.isDone
    val today = LocalDate.now()
    val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            GradientTopBar(
                title = { Text(stringResource(R.string.details_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                    }
                    IconButton(onClick = {
                        vm.deleteTask(item)
                        onBack()
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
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
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = cardColors,
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(task.emoji, fontSize = 30.sp)
                        }
                        Text(
                            task.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (done) TextDecoration.LineThrough else null,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp)
                        )
                        IconButton(onClick = { vm.setStar(task.id, !task.starred) }) {
                            Text(
                                if (task.starred) "\u2605" else "\u2606",
                                fontSize = 30.sp,
                                color = if (task.starred) DETAIL_AMBER else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (category != null) Pill(category.emoji + " " + category.name, accent)
                        Pill(
                            "\uD83D\uDCC5 " + (due ?: stringResource(R.string.no_due)),
                            if (overdue) DETAIL_RED else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (done) Pill("\u2705 " + stringResource(R.string.status_done), DETAIL_GREEN)
                        reminderText(task)?.let {
                            Pill(
                                (if (task.reminderMode == 2) "\u23F0 " else "\uD83D\uDD14 ") + it,
                                MaterialTheme.colorScheme.primary
                            )
                        }
                        repeatText(task)?.let { Pill("\uD83D\uDD01 " + it, MaterialTheme.colorScheme.secondary) }
                    }
                }
            }

            if (task.notes.isNotBlank()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = cardColors,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.notes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(task.notes, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            if (item.subtasks.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = cardColors,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.subtasks),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                stringResource(R.string.subtask_count, item.subtasks.count { it.done }, item.subtasks.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(modifier = Modifier.clip(RoundedCornerShape(6.dp))) {
                            ProgressLine(
                                fraction = item.percent / 100f,
                                color = if (done) DETAIL_GREEN else MaterialTheme.colorScheme.primary,
                                thickness = 8
                            )
                        }
                        item.subtasks.forEach { s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.setSubtaskDone(s.id, !s.done) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = s.done, onCheckedChange = { vm.setSubtaskDone(s.id, it) })
                                Text(
                                    s.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textDecoration = if (s.done) TextDecoration.LineThrough else null,
                                    color = if (s.done) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = cardColors,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.move_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionChip(stringResource(R.string.today)) { vm.moveTask(task.id, today.toString()) }
                        ActionChip(stringResource(R.string.tomorrow)) { vm.moveTask(task.id, today.plusDays(1).toString()) }
                        ActionChip(stringResource(R.string.next_week)) { vm.moveTask(task.id, today.plusDays(7).toString()) }
                        ActionChip(stringResource(R.string.pick_date)) { showDate = true }
                        if (task.dueDate != null) {
                            ActionChip(stringResource(R.string.no_date)) { vm.moveTask(task.id, null) }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (!done) {
                        SoundPlayer.playCompletion(context)
                        Celebration.fire(context)
                    }
                    vm.setDone(task.id, !done)
                    if (!done) onBack()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    stringResource(if (done) R.string.mark_undone else R.string.mark_done),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showDate) {
        DatePickDialog(
            initial = parseDate(task.dueDate),
            onPick = { vm.moveTask(task.id, it.toString()) },
            onDismiss = { showDate = false }
        )
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
