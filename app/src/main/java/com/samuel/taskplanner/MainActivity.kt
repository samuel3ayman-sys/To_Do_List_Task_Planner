package com.samuel.taskplanner

import java.time.LocalDate
import com.samuel.taskplanner.settings.AppSettings
import com.samuel.taskplanner.data.AppDatabase
import com.samuel.taskplanner.settings.LocaleHelper
import androidx.activity.SystemBarStyle
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.samuel.taskplanner.reminders.Notifications
import com.samuel.taskplanner.reminders.ReminderScheduler
import com.samuel.taskplanner.ui.PlannerApp
import com.samuel.taskplanner.ui.PlannerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_TASK = "open_task"
    }

    private val openTask = mutableStateOf<Long?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        Notifications.ensureChannels(this)
        readIntent(intent)
        lifecycleScope.launch(Dispatchers.IO) {
            if (AppSettings.get(applicationContext).takeUndatedFixFlag()) {
                AppDatabase.get(applicationContext).dao().giveUndatedTasksADate(LocalDate.now().toString())
            }
            ReminderScheduler.rescheduleAll(applicationContext)
        }
        setContent {
            PlannerTheme {
                val vm: MainViewModel = viewModel()
                PlannerApp(
                    vm = vm,
                    openTaskId = openTask.value,
                    onOpenHandled = { openTask.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(source: Intent?) {
        val id = source?.getLongExtra(EXTRA_OPEN_TASK, 0L) ?: 0L
        if (id > 0L) openTask.value = id
    }
}
