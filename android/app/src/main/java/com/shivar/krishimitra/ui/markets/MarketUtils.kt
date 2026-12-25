package com.shivar.krishimitra.ui.markets

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.data.model.normalizeQuery
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class RegionalFilter {
    ALL,
    MAHARASHTRA,
    JALGAON_NASHIK,
    MP_BURHANPUR;

    fun label(lang: AppLanguage): String {
        val strings = AppStrings.forLang(lang)
        return when (this) {
            ALL -> strings.allStatesShort
            MAHARASHTRA -> strings.regionStateLabel("Maharashtra")
            JALGAON_NASHIK -> when (lang) {
                AppLanguage.MR -> "जळगाव / नाशिक"
                AppLanguage.HI -> "जलगांव / नाशिक"
                AppLanguage.EN -> "Jalgaon / Nashik"
            }
            MP_BURHANPUR -> when (lang) {
                AppLanguage.MR -> "म.प्र. / बुऱ्हाणपूर"
                AppLanguage.HI -> "म.प्र. / बुरहानपुर"
                AppLanguage.EN -> "MP / Burhanpur"
            }
        }
    }
}

private val JALGAON_NASHIK_KEYWORDS = listOf(
    "jalgaon", "जळगाव", "जलगांव",
    "nashik", "नाशिक",
    "lasalgaon", "लासलगाव", "लासलगांव",
    "yawal", "यावल",
    "chalisgaon", "चाळीसगाव", "चालीसगांव",
    "raver", "रावेर",
    "bhusawal", "भुसावळ", "भुसावल",
    "pachora", "पाचोरा",
    "jamner", "जामनेर",
    "pimpalgaon", "पिंपळगाव", "पिंपलगांव",
    "malegaon", "मालेगाव", "मालेगांव",
    "chopda", "चोपडा",
    "amalner", "अमळनेर", "अमलनेर",
    "parola", "पारोळा", "पारोला",
    "dharangaon", "धरणगाव", "धरणगांव",
    "yeola", "येवला",
    "kalwan", "कळवण",
    "satana", "सटाणा",
    "niphad", "निफाड",
    "sinnar", "सिन्नर",
    "dindori", "दिंडोरी",
)

fun matchesRegionalFilter(record: MandiRecord, filter: RegionalFilter): Boolean {
    return when (filter) {
        RegionalFilter.ALL -> true
        RegionalFilter.MAHARASHTRA -> record.state.equals("Maharashtra", ignoreCase = true) ||
            record.stateEn.equals("Maharashtra", ignoreCase = true)
        RegionalFilter.JALGAON_NASHIK -> {
            val hay = listOfNotNull(
                record.district,
                record.market,
                record.marketEn,
                record.marketHi,
                record.marketMr,
            ).joinToString(" ").lowercase()
            JALGAON_NASHIK_KEYWORDS.any { hay.contains(it) }
        }
        RegionalFilter.MP_BURHANPUR -> {
            record.state.equals("Madhya Pradesh", ignoreCase = true) ||
                record.stateEn.equals("Madhya Pradesh", ignoreCase = true) ||
                record.marketEn.lowercase().contains("burhanpur") ||
                record.market.lowercase().contains("burhanpur") ||
                record.marketMr.contains("बुऱ्हाणपूर") ||
                record.marketHi.contains("बुरहानपुर")
        }
    }
}

fun matchesSearchQuery(record: MandiRecord, rawQuery: String): Boolean {
    val q = normalizeQuery(rawQuery)
    if (q.isEmpty()) return true
    val hay = listOfNotNull(
        record.market,
        record.marketEn,
        record.marketHi,
        record.marketMr,
        record.district,
        record.state,
        record.stateEn,
        record.stateHi,
        record.stateMr,
        record.variety,
        record.varietyKey,
        record.varietyEn,
        record.varietyHi,
        record.varietyMr,
    ).joinToString(" ") { normalizeQuery(it) }
    return hay.contains(q)
}

data class TransportNetEstimate(
    val loadQtl: Int,
    val grossTotalInr: Double,
    val transportCostInr: Double,
    val transportPerQtlInr: Double,
    val netPerQtlInr: Double,
    val netTotalInr: Double,
)

/**
 * Estimates net take-home rate after round-trip tempo transport from Wade village.
 * Defaults to ₹22/km (typical Jalgaon light commercial tempo rate).
 */
fun estimateTransportNetRate(
    modalInrPerQtl: Double,
    distanceKm: Double,
    loadQtl: Int,
    ratePerKmInr: Double = 22.0,
): TransportNetEstimate {
    val safeLoad = loadQtl.coerceAtLeast(1)
    val safeDist = distanceKm.coerceAtLeast(0.0)
    val safeRate = ratePerKmInr.coerceAtLeast(0.0)
    val roundTripCost = safeDist * 2.0 * safeRate
    val perQtlTransport = roundTripCost / safeLoad
    val grossTotal = modalInrPerQtl.coerceAtLeast(0.0) * safeLoad
    val netPerQtl = (modalInrPerQtl - perQtlTransport).coerceAtLeast(0.0)
    val netTotal = (grossTotal - roundTripCost).coerceAtLeast(0.0)
    return TransportNetEstimate(
        loadQtl = safeLoad,
        grossTotalInr = grossTotal,
        transportCostInr = roundTripCost,
        transportPerQtlInr = perQtlTransport,
        netPerQtlInr = netPerQtl,
        netTotalInr = netTotal,
    )
}

fun formatTrendBadge(value: Double): String {
    val rounded = if (abs(value - value.roundToInt()) < 0.05) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
    return if (value > 0) "+$rounded%" else "$rounded%"
}

fun formatPerKg(modal: Double): String = String.format(Locale.US, "₹%.1f/kg", modal / 100.0)

fun formatCachedTimestamp(fetchedAt: Long?, lang: AppLanguage): String? {
    if (fetchedAt == null || fetchedAt <= 0L) return null
    val fmt = SimpleDateFormat("d MMM, h:mm a", lang.locale)
    return fmt.format(Date(fetchedAt))
}

fun formatMarketShareMessage(
    record: MandiRecord,
    crop: CropType,
    lang: AppLanguage,
): String {
    val strings = AppStrings.forLang(lang)
    val marketName = record.localizedMarket(lang)
    val stateName = record.localizedState(lang)
    val varietyName = record.localizedVariety(lang)
    val perKg = String.format(Locale.US, "%.2f", record.modal / 100.0)

    return buildList {
        add("${strings.shareTitle} — ${strings.cropLabel(crop)}")
        add("$marketName ($stateName) — $varietyName")
        add("${strings.modal}: ${formatInr(record.modal)}/qtl (₹$perKg/kg)")
        add("${strings.min}–${strings.max}: ${formatInr(record.min)}–${formatInr(record.max)}")
        if (record.arrival != null) {
            add("${strings.arrival}: ${record.arrival.roundToInt()} ${strings.qtl}")
        }
        if (record.distanceKm != null) {
            add("${strings.distance}: ${strings.approx} ${record.distanceKm.roundToInt()} km")
        }
        if (record.date.isNotBlank()) {
            add("${strings.updated}: ${record.date}")
        }
        add("KrishiMitra")
    }.joinToString("\n")
}

fun formatMarketVoiceText(
    record: MandiRecord,
    crop: CropType,
    lang: AppLanguage,
): String {
    val strings = AppStrings.forLang(lang)
    val marketName = record.localizedMarket(lang)
    val varietyName = record.localizedVariety(lang)
    val cropLabel = strings.cropLabel(crop)
    val modal = record.modal.roundToInt()
    val perKg = String.format(Locale.US, "%.1f", record.modal / 100.0)
    val distPart = record.distanceKm?.roundToInt()?.let { dist ->
        when (lang) {
            AppLanguage.EN -> " Distance from Wade is about $dist kilometers."
            AppLanguage.HI -> " वाडे से दूरी लगभग $dist किलोमीटर है।"
            AppLanguage.MR -> " वाडे पासून अंतर अंदाजे $dist किलोमीटर आहे."
        }
    }.orEmpty()

    return when (lang) {
        AppLanguage.EN -> "$cropLabel rate at $marketName, $varietyName. Common price $modal rupees per quintal, $perKg rupees per kg. Range ${record.min.roundToInt()} to ${record.max.roundToInt()} rupees.$distPart"
        AppLanguage.HI -> "$marketName मंडी, $cropLabel ($varietyName). आम भाव $modal रुपये प्रति क्विंटल, यानी $perKg रुपये प्रति किलो। न्यूनतम ${record.min.roundToInt()} से अधिकतम ${record.max.roundToInt()} रुपये।$distPart"
        AppLanguage.MR -> "$marketName बाजार, $cropLabel ($varietyName). सर्वसाधारण भाव $modal रुपये प्रति क्विंटल, म्हणजेच $perKg रुपये प्रति किलो. किमान ${record.min.roundToInt()} ते कमाल ${record.max.roundToInt()} रुपये.$distPart"
    }
}

fun shareMarketToWhatsApp(context: Context, message: String) {
    val waIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
        setPackage("com.whatsapp")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(waIntent)
    } catch (_: Exception) {
        val fallback = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            },
            null,
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

fun openMarketInMaps(context: Context, record: MandiRecord, lang: AppLanguage) {
    val marketName = record.localizedMarket(lang)
    val stateName = record.localizedState(lang)
    val label = URLEncoder.encode("$marketName, $stateName", "UTF-8")

    val geoUri = if (record.lat != null && record.lon != null) {
        Uri.parse("geo:${record.lat},${record.lon}?q=${record.lat},${record.lon}($label)")
    } else {
        Uri.parse("geo:0,0?q=$label")
    }

    val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(mapsIntent)
    } catch (_: Exception) {
        val genericGeo = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(genericGeo)
        } catch (_: Exception) {
            val webUrl = if (record.lat != null && record.lon != null) {
                "https://www.google.com/maps/search/?api=1&query=${record.lat},${record.lon}"
            } else {
                "https://www.google.com/maps/search/?api=1&query=$label"
            }
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        }
    }
}
