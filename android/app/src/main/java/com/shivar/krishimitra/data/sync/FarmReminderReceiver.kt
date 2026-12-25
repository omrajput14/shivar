package com.shivar.krishimitra.data.sync

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.shivar.krishimitra.MainActivity
import com.shivar.krishimitra.R
import com.shivar.krishimitra.data.local.ShivarDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives exact/idle [android.app.AlarmManager] spray & farm reminders and re-arms
 * all pending future reminders after device reboot.
 */
class FarmReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ReminderScheduler.ACTION_FIRE_REMINDER -> handleFireReminder(context, intent)
            Intent.ACTION_BOOT_COMPLETED -> handleBootCompleted(context)
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleFireReminder(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
        val alarmCode = intent.getIntExtra(
            ReminderScheduler.EXTRA_ALARM_CODE,
            title.hashCode(),
        )

        ReminderScheduler.ensureNotificationChannel(context)
        if (!ReminderScheduler.hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            alarmCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body.ifBlank { title })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifBlank { title }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(alarmCode, notification)
        }
    }

    private fun handleBootCompleted(context: Context) {
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = ShivarDatabase.getInstance(appCtx)
                val now = System.currentTimeMillis()
                val pendingTasks = db.customTaskDao().getAllPending()
                val plotsById = db.farmPlotDao().getAll().associateBy { it.id }

                pendingTasks.forEach { task ->
                    if (task.dueTs <= now) return@forEach
                    val meta = ReminderScheduler.parseMeta(task.notificationId, task.isSpray)
                    if (!meta.alertsEnabled) return@forEach
                    val plotName = plotsById[task.plotId]?.name.orEmpty()
                    val body = if (plotName.isNotBlank()) plotName else task.title
                    ReminderScheduler.scheduleAlarm(
                        context = appCtx,
                        alarmCode = meta.alarmCode,
                        taskId = task.id,
                        title = task.title,
                        body = body,
                        triggerAtMs = task.dueTs,
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
