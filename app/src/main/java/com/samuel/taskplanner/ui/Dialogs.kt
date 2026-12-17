package com.samuel.taskplanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.taskplanner.MainViewModel
import com.samuel.taskplanner.R
import com.samuel.taskplanner.data.CategoryEntity
import com.samuel.taskplanner.settings.AppSettings

@Composable
fun EmojiPickerDialog(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val recent = AppSettings.get(LocalContext.current).topEmojis(8)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pick_emoji)) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(48.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                if (recent.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.emoji_most_used),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                    items(recent) { e -> EmojiCell(e, onPick) }
                }
                EMOJI_GROUPS.forEach { (titleRes, list) ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(titleRes),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                        )
                    }
                    items(list) { e -> EmojiCell(e, onPick) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun EmojiCell(emoji: String, onPick: (String) -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable { onPick(emoji) },
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 26.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerDialog(
    vm: MainViewModel,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit
) {
    var editingId by remember { mutableLongStateOf(0L) }
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("\uD83C\uDFF7\uFE0F") }
    var color by remember { mutableLongStateOf(CATEGORY_COLORS[0]) }
    var showEmoji by remember { mutableStateOf(false) }

    fun resetForm() {
        editingId = 0L
        name = ""
        emoji = "\uD83C\uDFF7\uFE0F"
        color = CATEGORY_COLORS[0]
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.categories_title)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                categories.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingId = c.id
                                name = c.name
                                emoji = c.emoji
                                color = c.color
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(c.color))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(c.emoji + " " + c.name, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            vm.deleteCategory(c.id)
                            if (editingId == c.id) resetForm()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { showEmoji = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text(emoji, fontSize = 24.sp) }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.category_name)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CATEGORY_COLORS.forEach { c ->
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    if (color == c) 3.dp else 0.dp,
                                    MaterialTheme.colorScheme.onSurface,
                                    CircleShape
                                )
                                .clickable { color = c }
                        )
                    }
                }
                Button(
                    onClick = {
                        val n = name.trim()
                        if (n.isNotEmpty()) {
                            if (editingId != 0L) {
                                vm.updateCategory(CategoryEntity(id = editingId, name = n, color = color, emoji = emoji))
                            } else {
                                vm.addCategory(CategoryEntity(name = n, color = color, emoji = emoji))
                            }
                            resetForm()
                        }
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text(stringResource(if (editingId != 0L) R.string.save else R.string.add))
                }
            }
        }
    )

    if (showEmoji) {
        EmojiPickerDialog(
            onPick = {
                emoji = it
                showEmoji = false
            },
            onDismiss = { showEmoji = false }
        )
    }
}
