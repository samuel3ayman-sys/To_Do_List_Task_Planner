package com.samuel.taskplanner.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    vm: MainViewModel,
    snackbar: SnackbarHostState,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableLongStateOf(FILTER_ALL) }
    var completing by remember { mutableStateOf(setOf<Long>()) }
    var showCategories by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val completedMsg = stringResource(R.string.snack_completed)
    val deletedMsg = stringResource(R.string.snack_deleted)
    val undoLabel = stringResource(R.string.undo)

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
        completing = completing + id
        scope.launch {
            delay(420)
            vm.setDone(id, true)
            showUndo(completedMsg) { vm.setDone(id, false) }
            delay(300)
            completing = completing - id
        }
    }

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
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text(stringResource(R.string.todo)) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text(stringResource(R.string.done)) })
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search_hint)) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filter == FILTER_ALL,
                    onClick = { filter = FILTER_ALL },
                    label = { Text(stringResource(R.string.filter_all)) }
                )
            }
            item {
                FilterChip(
                    selected = filter == FILTER_STARRED,
                    onClick = { filter = FILTER_STARRED },
                    label = { Text("\u2605 " + stringResource(R.string.filter_starred)) }
                )
            }
            items(categories, key = { it.id }) { c ->
                FilterChip(
                    selected = filter == c.id,
                    onClick = { filter = c.id },
                    label = { Text(c.emoji + " " + c.name) }
                )
            }
            item {
                AssistChip(
                    onClick = { showCategories = true },
                    label = { Text(stringResource(R.string.edit_categories)) }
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
                Text(
                    stringResource(message),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(32.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(shown, key = { it.task.id }) { item ->
                    TaskRow(
                        item = item,
                        category = categories.firstOrNull { it.id == item.task.categoryId },
                        checked = item.isDone || item.task.id in completing,
                        isDoneTab = subTab == 1,
                        onToggle = { if (item.isDone) vm.setDone(item.task.id, false) else complete(item) },
                        onOpen = { onOpen(item.task.id) },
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
    }

    if (showCategories) {
        CategoryManagerDialog(vm = vm, categories = categories, onDismiss = { showCategories = false })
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
                SwipeToDismissBoxValue.StartToEnd -> Color(0xFF2E9E5B)
                SwipeToDismissBoxValue.EndToStart -> Color(0xFFD64545)
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .padding(horizontal = 20.dp),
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
        val due = dueText(task)
        val overdue = isOverdue(task)
        val percent = item.percent
        Card(
            onClick = onOpen,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedCheck(checked = checked, onToggle = onToggle)
                Text(task.emoji, fontSize = 24.sp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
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
                            color = if (overdue) Color(0xFFD64545) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val subtaskText = if (item.subtasks.isNotEmpty()) {
                        stringResource(R.string.subtask_count, item.subtasks.count { it.done }, item.subtasks.size)
                    } else {
                        null
                    }
                    val extras = listOfNotNull(
                        category?.let { it.emoji + " " + it.name },
                        subtaskText,
                        if (task.notes.isNotBlank()) "\uD83D\uDCDD" else null
                    )
                    if (extras.isNotEmpty()) {
                        Text(
                            extras.joinToString("  \u2022  "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!checked && percent in 1..99) {
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LinearProgressIndicator(
                                progress = { percent / 100f },
                                modifier = Modifier.weight(1f).height(5.dp)
                            )
                            Text(
                                "$percent%",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = onStar) {
                    Text(
                        if (task.starred) "\u2605" else "\u2606",
                        fontSize = 24.sp,
                        color = if (task.starred) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedCheck(checked: Boolean, onToggle: () -> Unit) {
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
                        color = if (i % 2 == 0) Color(0xFFFFB300) else primary,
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
