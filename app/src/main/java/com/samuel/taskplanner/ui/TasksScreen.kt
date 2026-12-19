package com.samuel.taskplanner.ui

import com.samuel.taskplanner.ads.AdSlot
import com.samuel.taskplanner.sound.SoundPlayer
import com.samuel.taskplanner.settings.AppSettings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuel.taskplanner.MainViewModel
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.CategoryEntity
import com.samuel.taskplanner.data.TaskItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val FILTER_ALL = -1L
private const val FILTER_STARRED = -2L

private val GREEN = Color(0xFF2E9E5B)
private val RED = Color(0xFFD64545)
private val AMBER = Color(0xFFFFB300)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    vm: MainViewModel,
    snackbar: SnackbarHostState,
    query: String,
    onOpen: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableLongStateOf(FILTER_ALL) }
    var completing by remember { mutableStateOf(setOf<Long>()) }
    var showCategories by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val completedMsg = stringResource(R.string.snack_completed)
    val deletedMsg = stringResource(R.string.snack_deleted)
    val undoLabel = stringResource(R.string.undo)
    val clearedTemplate = stringResource(R.string.snack_cleared)

    LaunchedEffect(categories) {
        if (categories.isNotEmpty() && filter >= 0 && categories.none { it.id == filter }) {
            filter = FILTER_ALL
        }
    }

    fun showUndo(message: String, onUndo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    fun complete(item: TaskItem) {
        val id = item.task.id
        SoundPlayer.playCompletion(context)
        // the last open task gets the bigger party
        Celebration.fire(context, allDone = items.count { it.task.completedAt == null } <= 1)
        completing = completing + id
        scope.launch {
            delay(420)
            vm.setDone(id, true)
            showUndo(completedMsg) { vm.setDone(id, false) }
            delay(300)
            completing = completing - id
        }
    }

    val todoCount = items.count { it.task.completedAt == null }
    val doneCount = items.size - todoCount

    val shown = remember(items, query, filter, subTab, categories) {
        val q = query.trim().lowercase()
        val names = categories.associate { it.id to it.name.lowercase() }
        val base = items
            .filter { (it.task.completedAt != null) == (subTab == 1) }
            .filter {
                when (filter) {
                    FILTER_ALL -> true
                    FILTER_STARRED -> it.task.starred
                    else -> it.task.categoryId == filter
                }
            }
            .filter {
                q.isEmpty() ||
                    it.task.title.lowercase().contains(q) ||
                    it.task.notes.lowercase().contains(q) ||
                    (it.task.categoryId?.let { id -> names[id] }?.contains(q) == true)
            }
        if (subTab == 1) {
            base.sortedByDescending { it.task.completedAt ?: 0L }
        } else {
            base.sortedWith(
                compareByDescending<TaskItem> { it.task.starred }
                    .thenBy { it.task.dueDate ?: "9999-12-31" }
                    .thenBy { it.task.dueMinutes ?: 0 }
                    .thenBy { it.task.createdAt }
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SegmentedTabs(
            selected = subTab,
            todoLabel = stringResource(R.string.todo) + "  " + todoCount,
            doneLabel = stringResource(R.string.done) + "  " + doneCount,
            onSelect = { subTab = it }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                BigFilterChip(
                    selected = filter == FILTER_ALL,
                    label = stringResource(R.string.filter_all),
                    onClick = { filter = FILTER_ALL }
                )
            }
            item {
                BigFilterChip(
                    selected = filter == FILTER_STARRED,
                    label = "\u2605 " + stringResource(R.string.filter_starred),
                    onClick = { filter = FILTER_STARRED }
                )
            }
            items(categories, key = { it.id }) { c ->
                BigFilterChip(
                    selected = filter == c.id,
                    label = c.emoji + " " + c.name,
                    onClick = { filter = c.id }
                )
            }
            item {
                ActionChip(
                    label = stringResource(R.string.edit_categories),
                    onClick = { showCategories = true }
                )
            }
        }

        if (subTab == 1 && doneCount > 0) {
            OutlinedButton(
                onClick = { confirmClear = true },
                shape = RoundedCornerShape(22.dp),
                colors = backdropOutlinedButtonColors(),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).height(44.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    "  " + stringResource(R.string.clear_done),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val message = when {
                    query.isNotBlank() || filter != FILTER_ALL -> R.string.empty_search
                    subTab == 1 -> R.string.empty_done
                    else -> R.string.empty_todo
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("\u2728", fontSize = 44.sp)
                    Text(
                        stringResource(message),
                        color = mutedOnBackdrop(),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shown, key = { it.task.id }) { item ->
                    TaskRow(
                        item = item,
                        category = categories.firstOrNull { it.id == item.task.categoryId },
                        checked = item.isDone || item.task.id in completing,
                        isDoneTab = subTab == 1,
                        onToggle = { if (item.isDone) vm.setDone(item.task.id, false) else complete(item) },
                        onOpen = { onOpen(item.task.id) },
                        onEdit = { onEdit(item.task.id) },
                        onStar = { vm.setStar(item.task.id, !item.task.starred) },
                        onSwipeRight = { if (item.isDone) vm.setDone(item.task.id, false) else complete(item) },
                        onSwipeLeft = {
                            vm.deleteTask(item)
                            showUndo(deletedMsg) { vm.undoDelete() }
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
        AdSlot()
    }

    if (showCategories) {
        CategoryManagerDialog(vm = vm, categories = categories, onDismiss = { showCategories = false })
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_done_title)) },
            text = { Text(stringResource(R.string.clear_done_message, doneCount)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    val count = doneCount
                    vm.clearDone()
                    showUndo(String.format(clearedTemplate, count)) { vm.undoClearDone() }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun SegmentedTabs(
    selected: Int,
    todoLabel: String,
    doneLabel: String,
    onSelect: (Int) -> Unit
) {
    val labels = listOf(todoLabel, doneLabel)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = selected == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskRow(
    item: TaskItem,
    category: CategoryEntity?,
    checked: Boolean,
    isDoneTab: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onStar: () -> Unit,
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val right by rememberUpdatedState(onSwipeRight)
    val left by rememberUpdatedState(onSwipeLeft)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> right()
                SwipeToDismissBoxValue.EndToStart -> left()
                else -> {}
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bg = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> GREEN
                SwipeToDismissBoxValue.EndToStart -> RED
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(bg)
                    .padding(horizontal = 22.dp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
            ) {
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> Icon(
                        if (isDoneTab) Icons.Default.Refresh else Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White
                    )
                    SwipeToDismissBoxValue.EndToStart -> Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color.White
                    )
                    else -> {}
                }
            }
        }
    ) {
        val task = item.task
        val compact = AppSettings.get(LocalContext.current).compactCards
        val due = dueText(task)
        val overdue = isOverdue(task)
        val stripe = if (category != null) Color(category.color) else MaterialTheme.colorScheme.outline
        val subtaskText = if (item.subtasks.isNotEmpty()) {
            stringResource(R.string.subtask_count, item.subtasks.count { it.done }, item.subtasks.size)
        } else {
            null
        }
        val extras = listOfNotNull(
            category?.let { it.emoji + " " + it.name },
            subtaskText,
            if (task.notes.isNotBlank()) "\uD83D\uDCDD" else null,
            if (task.reminderMode != 0 && task.dueDate != null) {
                if (task.reminderMode == 2) "\u23F0" else "\uD83D\uDD14"
            } else {
                null
            },
            if (task.repeatType != 0) "\uD83D\uDD01" else null
        )
        Card(
            onClick = onOpen,
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    Box(
                        Modifier
                            .width(6.dp)
                            .fillMaxHeight()
                            .background(stripe)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 2.dp, end = 2.dp, top = if (compact) 2.dp else 8.dp, bottom = if (compact) 2.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedCheck(checked = checked, onToggle = onToggle)
                        Box(
                            modifier = Modifier
                                .size(if (compact) 36.dp else 44.dp)
                                .clip(CircleShape)
                                .background(stripe.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(task.emoji, fontSize = 22.sp)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                        ) {
                            Text(
                                task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textDecoration = if (checked) TextDecoration.LineThrough else null,
                                color = if (checked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (due != null) {
                                Text(
                                    due,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (overdue) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (overdue) RED else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (extras.isNotEmpty() && !compact) {
                                Text(
                                    extras.joinToString("  \u2022  "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onStar, modifier = Modifier.size(40.dp)) {
                            Text(
                                if (task.starred) "\u2605" else "\u2606",
                                fontSize = 24.sp,
                                color = if (task.starred) AMBER else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (item.subtasks.isNotEmpty()) {
                    ProgressLine(
                        fraction = item.percent / 100f,
                        color = if (checked) GREEN else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
internal fun AnimatedCheck(checked: Boolean, onToggle: () -> Unit) {
    val scale = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    LaunchedEffect(checked) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        if (checked) {
            launch {
                burst.snapTo(0f)
                burst.animateTo(1f, tween(550))
            }
            scale.snapTo(0.7f)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        } else {
            scale.snapTo(1f)
        }
    }

    val fill by animateColorAsState(if (checked) primary else Color.Transparent, label = "fill")
    val border by animateColorAsState(if (checked) primary else outline, label = "border")

    Box(
        modifier = Modifier
            .size(52.dp)
            .toggleable(value = checked, onValueChange = { onToggle() }, role = Role.Checkbox),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val p = burst.value
            if (p > 0f && p < 1f) {
                val reach = size.minDimension / 2f * (0.55f + 0.5f * p)
                val c = center
                for (i in 0 until 8) {
                    val angle = i * (2.0 * PI / 8.0)
                    drawCircle(
                        color = if (i % 2 == 0) AMBER else primary,
                        radius = 3.dp.toPx() * (1f - p),
                        center = Offset(c.x + (cos(angle) * reach).toFloat(), c.y + (sin(angle) * reach).toFloat()),
                        alpha = 1f - p
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(26.dp)
                .scale(scale.value)
                .clip(RoundedCornerShape(8.dp))
                .background(fill)
                .border(2.dp, border, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(Icons.Default.Check, contentDescription = null, tint = onPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}
