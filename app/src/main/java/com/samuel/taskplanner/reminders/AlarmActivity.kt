package com.samuel.taskplanner.reminders

import com.samuel.taskplanner.settings.LocaleHelper
import androidx.activity.SystemBarStyle
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.samuel.taskplanner.R
import com.samuel.taskplanner.ui.PlannerTheme
import com.samuel.taskplanner.ui.formatTime
import java.time.LocalTime

// Full-screen screen shown over the lock screen while an alarm rings.
class AlarmActivity : ComponentActivity() {
    private val stoppedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            finish()
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))

        ContextCompat.registerReceiver(
            this,
            stoppedReceiver,
            IntentFilter(Notifications.ACTION_ALARM_STOPPED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0L)
        val title = intent.getStringExtra(Notifications.EXTRA_TITLE) ?: ""
        val emoji = intent.getStringExtra(Notifications.EXTRA_EMOJI) ?: "\u23F0"

        fun send(action: String, minutes: Int) {
            sendBroadcast(
                Intent(this, ReminderActionReceiver::class.java)
                    .setAction(action)
                    .putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                    .putExtra(ReminderScheduler.EXTRA_MODE, 2)
                    .putExtra(Notifications.EXTRA_MINUTES, minutes)
            )
            finish()
        }

        setContent {
            PlannerTheme {
                AlarmScreen(
                    emoji = emoji,
                    title = title,
                    onDone = { send(Notifications.ACTION_DONE, 0) },
                    onSnooze = { send(Notifications.ACTION_SNOOZE, it) },
                    onDismiss = { send(Notifications.ACTION_DISMISS, 0) }
                )
            }
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(stoppedReceiver)
        } catch (e: Exception) {
            // already unregistered
        }
        super.onDestroy()
    }
}

@Composable
private fun AlarmScreen(
    emoji: String,
    title: String,
    onDone: () -> Unit,
    onSnooze: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val now = remember {
        val t = LocalTime.now()
        formatTime(t.hour * 60 + t.minute)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2F5BFF), Color(0xFF6A4DFF))))
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(now, color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.alarm_ringing), color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(emoji, fontSize = 88.sp)
            Text(
                title,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF2F5BFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
            ) {
                Text(stringResource(R.string.action_done), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(5, 10, 15).forEach { m ->
                    OutlinedButton(
                        onClick = { onSnooze(m) },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(2.dp, Color.White),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Text(stringResource(R.string.snooze_minutes, m), fontSize = 16.sp)
                    }
                }
            }
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.action_dismiss), fontSize = 17.sp)
            }
        }
    }
}
