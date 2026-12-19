package com.samuel.taskplanner.ui

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SmallFloatingActionButton
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuel.taskplanner.MainViewModel
import com.samuel.taskplanner.R
import com.samuel.taskplanner.reminders.ReminderScheduler
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerApp(vm: MainViewModel, openTaskId: Long? = null, onOpenHandled: () -> Unit = {}) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var editorId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editorDate by rememberSaveable { mutableStateOf<String?>(null) }
    var calendarDay by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }
    val focus = remember { FocusRequester() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val startVoice = rememberVoiceInput { text ->
        vm.addQuickTask(text)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(context.getString(R.string.voice_added, text))
        }
    }
    val currentEditor = editorId
    val currentDetail = detailId

    LaunchedEffect(searchOpen) {
        if (searchOpen) focus.requestFocus()
    }
    LaunchedEffect(openTaskId) {
        if (openTaskId != null) {
            editorId = null
            showSettings = false
            detailId = openTaskId
            onOpenHandled()
        }
    }

    if (currentEditor != null) {
        BackHandler {
            editorId = null
            editorDate = null
        }
        TaskEditor(
            taskId = currentEditor,
            vm = vm,
            initialDate = editorDate,
            onClose = {
                editorId = null
                editorDate = null
            }
        )
        return
    }
    if (currentDetail != null) {
        BackHandler { detailId = null }
        TaskDetailScreen(
            taskId = currentDetail,
            vm = vm,
            onBack = { detailId = null },
            onEdit = { editorId = currentDetail }
        )
        return
    }
    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(onBack = { showSettings = false })
        return
    }
    if (searchOpen) {
        BackHandler {
            searchOpen = false
            query = ""
        }
    }

    val titles = listOf(
        stringResource(R.string.tab_tasks),
        stringResource(R.string.tab_calendar),
        stringResource(R.string.tab_me)
    )
    val icons = listOf("\u2705", "\uD83D\uDCC5", "\uD83D\uDCCA")

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            GradientTopBar(
                title = {
                    if (searchOpen) {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(stringResource(R.string.search_hint), color = Color.White.copy(alpha = 0.7f))
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focus)
                        )
                    } else {
                        Text(titles[tab])
                    }
                },
                navigationIcon = {
                    if (searchOpen) {
                        IconButton(onClick = {
                            searchOpen = false
                            query = ""
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = {
                    if (searchOpen) {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear))
                            }
                        }
                    } else {
                        if (tab == 0) {
                            IconButton(onClick = { searchOpen = true }) {
                                Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                            }
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (LocalBackdrop.current.active) 0.88f else 1f)
            ) {
                titles.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = {
                            tab = index
                            if (index != 0) {
                                searchOpen = false
                                query = ""
                            }
                        },
                        icon = { Text(icons[index], fontSize = 22.sp) },
                        label = { Text(label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab == 0) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SmallFloatingActionButton(
                        onClick = startVoice,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text("\uD83C\uDFA4", fontSize = 20.sp)
                    }
                    FloatingActionButton(
                        onClick = { editorId = 0L },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_task))
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        when (tab) {
            0 -> TasksScreen(
                vm = vm,
                snackbar = snackbar,
                query = query,
                onOpen = { detailId = it },
                onEdit = { editorId = it },
                modifier = Modifier.padding(padding)
            )
            1 -> CalendarScreen(
                vm = vm,
                selectedDay = calendarDay,
                onSelectDay = { calendarDay = it },
                onAdd = {
                    editorDate = calendarDay
                    editorId = 0L
                },
                onOpen = { detailId = it },
                modifier = Modifier.padding(padding)
            )
            else -> MeScreen(vm = vm, modifier = Modifier.padding(padding))
        }
    }
}
