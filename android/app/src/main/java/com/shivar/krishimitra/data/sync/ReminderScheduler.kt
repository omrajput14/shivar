package com.shivar.krishimitra.data.sync

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class ReminderKind(val wire: String) {
    SPRAY("SPRAY"),
    FERTILIZER("FERTILIZER"),
    WATER("WATER"),
    OTHER("OTHER");

    companion object {
        fun fromWire(raw: String?): ReminderKind =
            entries.firstOrNull { it.wire.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

/**
 * Metadata encoded backward-compatibly in Room's existing `CustomTaskEntity.notificationId`
 * column so Room stays at schema version 5 with zero destructive migrations.
 * Format: `v2|code=<int>|kind=<SPRAY|FERTILIZER|WATER|OTHER>|rep=<days>|on=<0|1>`
 */
data class ReminderMeta(
    val alarmCode: Int,
    val kind: ReminderKind,
    val repeatDays: Int = 0,
    val alertsEnabled: Boolean = true,
) {
    fun encode(): String =
        "v2|code=$alarmCode|kind=${kind.wire}|rep=${repeatDays.coerceAtLeast(0)}|on=${if (alertsEnabled) 1 else 0}"
}

object ReminderScheduler {
    const val CHANNEL_ID = "shivar_farm_reminders_v2"
    private const val CHANNEL_NAME = "Spray & Farm Reminders"
    private const val SYNC_WORK_NAME = "shivar_periodic_farm_sync"

    const val ACTION_FIRE_REMINDER = "com.shivar.krishimitra.ACTION_FIRE_REMINDER"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_ALARM_CODE = "extra_alarm_code"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Scheduled spray, fertilizer, and irrigation reminders"
            enableVibration(true)
            setShowBadge(true)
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

    fun newAlarmCode(seed: String = UUID.randomUUID().toString()): Int {
        val raw = abs(seed.hashCode())
        return if (raw == 0 || raw == Int.MIN_VALUE) 1001 else raw
    }

    fun parseMeta(notificationId: String?, fallbackIsSpray: Boolean): ReminderMeta {
        if (!notificationId.isNullOrBlank() && notificationId.startsWith("v2|")) {
            val map = mutableMapOf<String, String>()
            notificationId.removePrefix("v2|").split("|").forEach { part ->
                val idx = part.indexOf('=')
                if (idx > 0) {
                    map[part.substring(0, idx)] = part.substring(idx + 1)
                }
            }
            val code = map["code"]?.toIntOrNull()?.takeIf { it > 0 } ?: newAlarmCode(notificationId)
            val kind = map["kind"]?.let { ReminderKind.fromWire(it) }
                ?: if (fallbackIsSpray) ReminderKind.SPRAY else ReminderKind.OTHER
            val repeatDays = (map["rep"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
            val on = map["on"] != "0"
            return ReminderMeta(
                alarmCode = code,
                kind = kind,
                repeatDays = repeatDays,
                alertsEnabled = on,
            )
        }
        // Legacy WorkManager UUID or null string
        return ReminderMeta(
            alarmCode = newAlarmCode(notificationId ?: "legacy"),
            kind = if (fallbackIsSpray) ReminderKind.SPRAY else ReminderKind.OTHER,
            repeatDays = 0,
            alertsEnabled = !notificationId.isNullOrBlank(),
        )
    }

    /**
     * Computes exact trigger timestamp for a calendar date + hour/minute slot.
     * If the selected time is today and has already passed, bumps to 5 minutes from now
     * so farmers testing "Today" receive confirmation instead of a dropped alarm.
     */
    fun computeTriggerTimestamp(
        baseDateMs: Long,
        hourOfDay: Int,
        minute: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = baseDateMs
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = Calendar.getInstance().apply { timeInMillis = nowMs }
        val sameDay = cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        return when {
            sameDay && cal.timeInMillis <= nowMs -> nowMs + TimeUnit.MINUTES.toMillis(5)
            cal.timeInMillis <= nowMs -> nowMs + TimeUnit.MINUTES.toMillis(5)
            else -> cal.timeInMillis
        }
    }

    fun scheduleAlarm(
        context: Context,
        alarmCode: Int,
        taskId: String,
        title: String,
        body: String,
        triggerAtMs: Long,
    ) {
        ensureNotificationChannel(context)
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(appCtx, FarmReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_ALARM_CODE, alarmCode)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appCtx,
            alarmCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val safeTriggerMs = maxOf(triggerAtMs, System.currentTimeMillis() + 5_000L)
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTriggerMs,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTriggerMs,
                    pendingIntent,
                )
            }
        }
    }

    fun cancelFarmReminder(context: Context, notificationId: String?) {
        if (notificationId.isNullOrBlank()) return
        val appCtx = context.applicationContext
        if (notificationId.startsWith("v2|")) {
            val meta = parseMeta(notificationId, fallbackIsSpray = false)
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val intent = Intent(appCtx, FarmReminderReceiver::class.java).apply {
                action = ACTION_FIRE_REMINDER
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appCtx,
                meta.alarmCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
            return
        }
        // Legacy WorkManager UUID cleanup
        runCatching {
            val uuid = UUID.fromString(notificationId)
            WorkManager.getInstance(appCtx).cancelWorkById(uuid)
        }
    }
}
