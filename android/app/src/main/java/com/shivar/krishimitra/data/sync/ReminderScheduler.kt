package com.shivar.krishimitra.data.sync

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val CHANNEL_ID = "shivar_farm_reminders"
    private const val CHANNEL_NAME = "Farm & Spray Reminders"
    private const val SYNC_WORK_NAME = "shivar_periodic_farm_sync"

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Scheduled watering, fertilizer, and spray reminders at 7 AM"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun schedulePeriodicSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<FarmSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    /**
     * Schedules a one-time local notification for 7:00 AM on the due date
     * (or 60 minutes from now if 7 AM has already passed).
     * Returns the WorkManager request UUID string.
     */
    fun scheduleFarmReminder(
        context: Context,
        title: String,
        body: String,
        dueTs: Long,
    ): String {
        ensureNotificationChannel(context)
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = dueTs
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val triggerMs = if (cal.timeInMillis <= now + 60_000L) {
            now + TimeUnit.MINUTES.toMillis(60)
        } else {
            cal.timeInMillis
        }
        val delayMs = (triggerMs - now).coerceAtLeast(1_000L)

        val inputData = Data.Builder()
            .putString(SprayReminderWorker.KEY_TITLE, title)
            .putString(SprayReminderWorker.KEY_BODY, body)
            .build()

        val request = OneTimeWorkRequestBuilder<SprayReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueue(request)
        return request.id.toString()
    }

    fun cancelFarmReminder(context: Context, notificationId: String?) {
        if (notificationId.isNullOrBlank()) return
        runCatching {
            val uuid = UUID.fromString(notificationId)
            WorkManager.getInstance(context.applicationContext).cancelWorkById(uuid)
        }
    }
}
