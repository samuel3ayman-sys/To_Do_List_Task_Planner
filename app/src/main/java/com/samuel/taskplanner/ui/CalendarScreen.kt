package com.samuel.taskplanner.ui

import java.time.DayOfWeek
import com.samuel.taskplanner.sound.SoundPlayer
import com.samuel.taskplanner.settings.AppSettings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuel.taskplanner.MainViewModel
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.TaskItem
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private val CAL_GREEN = Color(0xFF2E9E5B)
private val CAL_AMBER = Color(0xFFFFB300)

@Composable
fun CalendarScreen(
    vm: MainViewModel,
    selectedDay: String,
    onSelectDay: (String) -> Unit,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val selected = parseDate(selectedDay) ?: LocalDate.now()
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(selected).toString()) }
    val month = try {
        YearMonth.parse(monthText)
    } catch (e: Exception) {
        YearMonth.now()
    }
    val byDate = remember(items) { items.groupBy { it.task.dueDate } }
    val context = LocalContext.current
    val weekStart = AppSettings.get(context).weekStart
    val firstDay = if (weekStart == 0) {
        WeekFields.of(Locale.getDefault()).firstDayOfWeek
    } else {
        DayOfWeek.of(weekStart)
    }
    val today = LocalDate.now()
    val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)

    val firstOfMonth = month.atDay(1)
    val offset = (firstOfMonth.dayOfWeek.value - firstDay.value + 7) % 7
    val start = firstOfMonth.minusDays(offset.toLong())
    val weeks = (offset + month.lengthOfMonth() + 6) / 7

    Column(
        modifier = modifier
            .fillMaxSize()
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
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { monthText = month.minusMonths(1).toString() }) {
                        Text("\u2039", fontSize = 30.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + month.year,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { monthText = month.plusMonths(1).toString() }) {
                        Text("\u203A", fontSize = 30.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(onClick = {
                        monthText = YearMonth.now().toString()
                        onSelectDay(today.toString())
                    }) {
                        Text(stringResource(R.string.today))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (i in 0 until 7) {
                        Text(
                            firstDay.plus(i.toLong()).getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                for (w in 0 until weeks) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (d in 0 until 7) {
                            val date = start.plusDays((w * 7 + d).toLong())
                            DayCell(
                                date = date,
                                inMonth = date.month == month.month,
                                isSelected = date == selected,
                                isToday = date == today,
                                dayItems = byDate[date.toString()].orEmpty(),
                                onClick = {
                                    onSelectDay(date.toString())
                                    monthText = YearMonth.from(date).toString()
                                }
                            )
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = cardColors,
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        selected.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Button(onClick = onAdd, shape = RoundedCornerShape(14.dp)) {
                        Text("+ " + stringResource(R.string.add_task))
                    }
                }
                val dayItems = byDate[selected.toString()].orEmpty()
                    .sortedWith(compareBy<TaskItem>({ it.isDone }, { it.task.dueMinutes ?: -1 }))
                if (dayItems.isEmpty()) {
                    Text(
                        stringResource(R.string.cal_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    dayItems.forEach { item ->
                        DayTaskRow(
                            item = item,
                            onToggle = {
                                if (!item.isDone) {
                                    SoundPlayer.playCompletion(context)
                                    Celebration.fire(context)
                                }
                                vm.setDone(item.task.id, !item.isDone)
                            },
                            onOpen = { onOpen(item.task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    dayItems: List<TaskItem>,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(2.dp)
            .clip(shape)
            .background(if (isSelected) primary else Color.Transparent)
            .then(if (isToday && !isSelected) Modifier.border(1.5.dp, primary, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            date.dayOfMonth.toString(),
            fontSize = 16.sp,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                inMonth -> onSurface
                else -> onSurface.copy(alpha = 0.35f)
            }
        )
        Row(
            modifier = Modifier
                .height(9.dp)
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            dayItems.take(3).forEach { item ->
                Column(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                item.isDone -> CAL_GREEN
                                else -> primary
                            }
                        )
                ) {}
            }
        }
    }
}

@Composable
private fun DayTaskRow(item: TaskItem, onToggle: () -> Unit, onOpen: () -> Unit) {
    val task = item.task
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedCheck(checked = item.isDone, onToggle = onToggle)
        Text(task.emoji, fontSize = 20.sp)
        Column(modifier = Modifier
            .weight(1f)
            .padding(horizontal = 10.dp)) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
                color = if (item.isDone) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            val minutes = task.dueMinutes
            if (minutes != null) {
                Text(
                    formatTime(minutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (task.starred) Text("\u2605", fontSize = 20.sp, color = CAL_AMBER)
    }
}
