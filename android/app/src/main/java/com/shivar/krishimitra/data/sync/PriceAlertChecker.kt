package com.shivar.krishimitra.data.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.shivar.krishimitra.MainActivity
import com.shivar.krishimitra.R
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.PriceAlert
import com.shivar.krishimitra.data.model.formatInr

data class PriceAlertHit(
    val alert: PriceAlert,
    val record: MandiRecord,
)

object PriceAlertChecker {
    const val CHANNEL_ID = "shivar_price_alerts"
    private const val CHANNEL_NAME = "Mandi Price Alerts"
    const val DEFAULT_COOLDOWN_MS = 20L * 3600_000L

    /**
     * Evaluates enabled price alerts against non-stale mandi records.
     * Pure function for easy unit testing.
     */
    fun evaluateMatches(
        alerts: List<PriceAlert>,
        crop: CropType,
        records: List<MandiRecord>,
        nowMs: Long = System.currentTimeMillis(),
        cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    ): List<PriceAlertHit> {
        val eligibleAlerts = alerts.filter { alert ->
            alert.enabled &&
                alert.crop == crop &&
                (alert.lastTriggeredAt == null || (nowMs - alert.lastTriggeredAt) >= cooldownMs)
        }
        if (eligibleAlerts.isEmpty() || records.isEmpty()) return emptyList()

        val freshRecords = records.filter { !it.stale && it.modal > 0.0 }
        if (freshRecords.isEmpty()) return emptyList()

        val hits = mutableListOf<PriceAlertHit>()
        for (alert in eligibleAlerts) {
            val isWildcard = alert.marketEn.trim() == "*"
            val matching = freshRecords.filter { rec ->
                if (rec.modal < alert.targetModalInr) return@filter false
                if (isWildcard) return@filter true
                val marketMatches = rec.marketEn.equals(alert.marketEn, ignoreCase = true) ||
                    rec.market.equals(alert.marketEn, ignoreCase = true)
                if (!marketMatches) return@filter false
                if (alert.state.isNotBlank() && rec.state.isNotBlank()) {
                    rec.state.equals(alert.state, ignoreCase = true) ||
                        rec.stateEn.equals(alert.state, ignoreCase = true)
                } else {
                    true
                }
            }
            val best = matching.maxByOrNull { it.modal } ?: continue
            hits.add(PriceAlertHit(alert = alert, record = best))
        }
        return hits
    }

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Alerts when mandi rates reach your target price"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun notifyHits(
        context: Context,
        hits: List<PriceAlertHit>,
        lang: AppLanguage,
    ) {
        if (hits.isEmpty()) return
        ensureNotificationChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val strings = AppStrings.forLang(lang)
        val manager = NotificationManagerCompat.from(context)

        hits.forEach { hit ->
            val marketName = hit.record.localizedMarket(lang)
            val cropName = strings.cropLabel(hit.alert.crop)
            val priceStr = formatInr(hit.record.modal)
            val targetStr = formatInr(hit.alert.targetModalInr)

            val title = when (lang) {
                AppLanguage.MR -> "भाव अलर्ट: $marketName $cropName $priceStr/qtl!"
                AppLanguage.HI -> "भाव अलर्ट: $marketName $cropName $priceStr/qtl!"
                AppLanguage.EN -> "Price Alert: $marketName $cropName $priceStr/qtl!"
            }
            val body = when (lang) {
                AppLanguage.MR -> "तुमचे लक्ष्य $targetStr/qtl पूर्ण झाले आहे."
                AppLanguage.HI -> "आपका लक्ष्य $targetStr/qtl पूरा हो गया है।"
                AppLanguage.EN -> "Your target of $targetStr/qtl has been reached."
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                hit.alert.id.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            runCatching {
                manager.notify(hit.alert.id.hashCode(), notification)
            }
        }
    }
}
