package com.samuel.taskplanner.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuel.taskplanner.MainViewModel
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.StatsIndex
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val BAR_GREEN = Color(0xFF2E9E5B)
private val LABEL_HEIGHT = 20.dp
private val BAR_MAX_HEIGHT = 150.dp
private val CHART_HEIGHT = LABEL_HEIGHT + BAR_MAX_HEIGHT

@Composable
fun MeScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val items by vm.items.collectAsStateWithLifecycle()
    val index = remember(items) { StatsIndex(items.map { it.task }) }
    val today = LocalDate.now()
    var rangeDays by rememberSaveable { mutableIntStateOf(7) }
    var selectedOffset by rememberSaveable { mutableIntStateOf(0) }

    val todayStat = index.day(today)
    val streak = index.streak(today)
    val stats = index.range(today, rangeDays)
    val selected = index.day(today.minusDays(selectedOffset.toLong()))
    val withTasks = stats.filter { it.total > 0 }
    val average = if (withTasks.isEmpty()) 0 else withTasks.sumOf { it.percent } / withTasks.size
    val completedTotal = stats.sumOf { it.completed }
    val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)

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
            Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(fraction = todayStat.percent / 100f, label = todayStat.percent.toString() + "%")
                Column(modifier = Modifier.padding(start = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.me_today),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (todayStat.total == 0) {
                        Text(stringResource(R.string.me_no_tasks), style = MaterialTheme.typography.titleMedium)
                    } else {
                        Text(
                            stringResource(R.string.me_tasks_done, todayStat.completed, todayStat.total),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (streak > 0) {
                        Text(
                            stringResource(R.string.me_streak, streak),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigFilterChip(selected = rangeDays == 7, label = stringResource(R.string.me_range_7)) {
                rangeDays = 7
                selectedOffset = 0
            }
            BigFilterChip(selected = rangeDays == 30, label = stringResource(R.string.me_range_30)) {
                rangeDays = 30
                selectedOffset = 0
            }
        }

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = cardColors,
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val gap = if (rangeDays == 7) 8.dp else 2.dp
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.me_chart_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    stats.forEachIndexed { i, st ->
                        val offset = stats.size - 1 - i
                        val isSelected = offset == selectedOffset
                        val base = if (st.total > 0 && st.percent == 100) BAR_GREEN else MaterialTheme.colorScheme.primary
                        val color = when {
                            st.total == 0 -> MaterialTheme.colorScheme.outlineVariant
                            isSelected -> base
                            else -> base.copy(alpha = 0.5f)
                        }
                        val fraction = if (st.total == 0) 0.02f else (st.percent / 100f).coerceAtLeast(0.04f)
                        // The percentage is written above every bar in the 7 day view,
                        // and above the selected bar in the 30 day view (bars are too thin for all of them).
                        val showLabel = st.total > 0 && (rangeDays == 7 || isSelected)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { selectedOffset = offset },
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(LABEL_HEIGHT),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (showLabel) {
                                    Text(
                                        st.percent.toString() + "%",
                                        modifier = Modifier.wrapContentWidth(unbounded = true),
                                        fontSize = if (rangeDays == 7) 12.sp else 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        softWrap = false,
                                        maxLines = 1,
                                        color = if (isSelected) base else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(BAR_MAX_HEIGHT * fraction)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(color)
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    stats.forEachIndexed { i, st ->
                        val label = if (rangeDays == 7) {
                            weekdayShort(st.date.dayOfWeek.value)
                        } else if (i % 5 == 0 || i == stats.size - 1) {
                            st.date.dayOfMonth.toString()
                        } else {
                            ""
                        }
                        Text(
                            label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = if (rangeDays == 7) 12.sp else 10.sp,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    stringResource(
                        R.string.me_selected,
                        selected.date.format(DateTimeFormatter.ofPattern("EEE, d MMM")),
                        selected.completed,
                        selected.total,
                        selected.percent
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            SummaryCard(value = "$average%", label = stringResource(R.string.me_average), modifier = Modifier.weight(1f))
            SummaryCard(
                value = completedTotal.toString(),
                label = stringResource(R.string.me_completed_total),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProgressRing(fraction: Float, label: String) {
    val animated by animateFloatAsState(targetValue = fraction, label = "ring")
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    Box(modifier = Modifier.size(100.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animated.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
