package com.shivar.krishimitra.ui.assistant

import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.ChatAssistantResponse
import com.shivar.krishimitra.data.model.ChatLiveCard
import com.shivar.krishimitra.data.model.ChatSuggestedAction
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.FarmContextPayload
import com.shivar.krishimitra.data.model.GovtScheme
import com.shivar.krishimitra.data.model.KnowledgeArticle
import com.shivar.krishimitra.data.model.MandiResponse
import com.shivar.krishimitra.data.model.SoilRainfallResponse
import com.shivar.krishimitra.data.model.SourceCitation
import com.shivar.krishimitra.data.model.WeatherResponse
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.ui.knowledge.OfflineKnowledgeSearch
import com.shivar.krishimitra.ui.schemes.SchemeFilter
import kotlin.math.roundToInt

/**
 * Pure Kotlin offline companion engine that synthesizes helpful, grounded replies
 * from local Room caches whenever mobile connectivity is unavailable.
 */
object ChatOfflineEngine {
    private val weatherKeywords = listOf(
        "weather", "spray", "rain", "wind", "forecast",
        "हवामान", "पाऊस", "वारा", "फवारणी", "मौसम", "बारिश", "हवा", "छिड़काव",
    )
    private val mandiKeywords = listOf(
        "mandi", "market", "rate", "price", "bhav", "sell", "profit",
        "बाजार", "भाव", "दर", "मंडी", "विक्री", "नफा", "मुनाफा",
    )
    private val schemeKeywords = listOf(
        "scheme", "yojana", "subsidy", "insurance", "loan", "solar", "kcc", "shettale",
        "pm-kisan", "pm kisan", "namo", "mahadbt", "pmfby", "kusum",
        "योजना", "अनुदान", "सब्सिडी", "विमा", "बीमा", "कर्ज", "शेततळे", "सोलर", "सौर",
        "कुसुम", "नमो", "महाडीबीटी", "पीएम-किसान", "पीएम किसान", "सन्मान",
    )
    private val soilKeywords = listOf(
        "soil", "moisture", "ph", "vertisol", "rainfall",
        "माती", "ओलावा", "सामू", "काळी माती", "मिट्टी", "नमी",
    )

    fun buildOfflineResponse(
        query: String,
        hasImage: Boolean,
        lang: AppLanguage,
        articles: List<KnowledgeArticle>,
        schemes: List<GovtScheme>,
        weather: WeatherResponse? = null,
        mandiByCrop: Map<CropType, MandiResponse> = emptyMap(),
        soil: SoilRainfallResponse? = null,
        farmContext: FarmContextPayload = FarmContextPayload(),
    ): ChatAssistantResponse {
        val clean = query.trim()
        val low = clean.lowercase()

        if (hasImage && clean.isEmpty()) {
            return ChatAssistantResponse(
                message = clean,
                lang = lang.code,
                answer = when (lang) {
                    AppLanguage.MR -> "फोटो तपासण्यासाठी इंटरनेट कनेक्शन आवश्यक आहे. सध्या तुम्ही ऑफलाइन आहात — नेटवर्क आल्यावर फोटो पुन्हा पाठवा किंवा रोग/पीक लिहून ऑफलाइन मार्गदर्शिका पहा."
                    AppLanguage.HI -> "फोटो जांचने के लिए इंटरनेट कनेक्शन आवश्यक है। अभी आप ऑफ़लाइन हैं — नेटवर्क आने पर फोटो दोबारा भेजें या ऑफ़लाइन गाइड देखें।"
                    AppLanguage.EN -> "Internet connection is required to analyze plant photos. You are currently offline — retry once connected or search your saved offline guides."
                },
                usedSources = listOf("offline"),
                retrievalMode = "offline",
            )
        }

        val wantsWeather = weatherKeywords.any { low.contains(it) }
        val wantsMandi = mandiKeywords.any { low.contains(it) }
        val wantsScheme = schemeKeywords.any { low.contains(it) }
        val wantsSoil = soilKeywords.any { low.contains(it) }

        val liveCards = mutableListOf<ChatLiveCard>()
        val usedSources = mutableListOf("offline")
        val actions = mutableListOf<ChatSuggestedAction>()
        val citations = mutableListOf<SourceCitation>()
        val steps = mutableListOf<String>()

        // Cached weather
        if (wantsWeather && weather != null && weather.days.isNotEmpty()) {
            val today = weather.days.first()
            val safe = today.isSpraySafe
            val badge = when (lang) {
                AppLanguage.MR -> if (safe) "फवारणी योग्य" else "फवारणी टाळा"
                AppLanguage.HI -> if (safe) "छिड़काव योग्य" else "छिड़काव टालें"
                AppLanguage.EN -> if (safe) "Safe to Spray" else "Avoid Spray"
            }
            liveCards += ChatLiveCard(
                kind = "weather",
                title = when (lang) {
                    AppLanguage.MR -> "जतन केलेले हवामान"
                    AppLanguage.HI -> "सेव किया मौसम"
                    AppLanguage.EN -> "Cached Weather"
                },
                value = "${today.tempMax.roundToInt()}°C · $badge",
                subtitle = "${today.tempMin.roundToInt()}–${today.tempMax.roundToInt()}°C · Rain ${today.rainProbPct}%",
                tone = if (safe) "positive" else "warning",
            )
            usedSources += "weather"
        }

        // Cached mandi
        if (wantsMandi && mandiByCrop.isNotEmpty()) {
            val preferredCrop = detectCropType(low)
                ?: farmContext.preferredCrop?.let { runCatching { CropType.fromWire(it) }.getOrNull() }
                ?: CropType.BANANA
            val resp = mandiByCrop[preferredCrop] ?: mandiByCrop.values.firstOrNull()
            val top = resp?.records?.firstOrNull { !it.stale && it.modal > 0 } ?: resp?.records?.firstOrNull()
            if (top != null) {
                liveCards += ChatLiveCard(
                    kind = "mandi",
                    title = top.localizedMarket(lang),
                    value = "${formatInr(top.modal)}/qtl",
                    subtitle = "${formatInr(top.min)}–${formatInr(top.max)}",
                    tone = "neutral",
                )
                usedSources += "mandi"
                actions += ChatSuggestedAction(
                    type = "open_markets",
                    label = when (lang) {
                        AppLanguage.MR -> "बाजारभाव पहा"
                        AppLanguage.HI -> "बाज़ार भाव देखें"
                        AppLanguage.EN -> "Open Markets"
                    },
                    crop = preferredCrop.wireName,
                )
            }
        }

        // Cached soil
        if (wantsSoil && soil != null) {
            liveCards += ChatLiveCard(
                kind = "soil",
                title = soil.region.ifBlank { soil.soil.region.ifBlank { "Chalisgaon Soil" } },
                value = soil.soilMoisturePct?.let { "$it%" } ?: "pH ${soil.soil.phRange}",
                subtitle = "pH ${soil.soil.phRange} · 30d ${soil.rain30dMm} mm",
                tone = if (soil.moistureStatus == "optimal") "positive" else "warning",
            )
            usedSources += "soil"
        }

        // Cached scheme match
        val schemeHits = if (wantsScheme) {
            SchemeFilter.filter(schemes, "all", clean).ifEmpty {
                schemes.filter { s ->
                    s.tags.any { tag -> low.contains(tag.lowercase()) }
                }
            }.take(2)
        } else {
            emptyList()
        }
        if (schemeHits.isNotEmpty()) {
            val s = schemeHits.first()
            usedSources += "schemes"
            citations += schemeHits.map {
                SourceCitation(
                    docId = "scheme-${it.id}",
                    sourceOrg = if (it.level == "Maharashtra") "Govt of Maharashtra" else "Govt of India",
                    sourceTitle = it.name,
                    title = "${it.name} (${it.benefitBadge})",
                    crop = "general",
                    topic = "scheme_${it.category}",
                    snippet = it.summary,
                    url = it.portalUrl,
                )
            }
            steps += s.applySteps.take(3)
            actions += ChatSuggestedAction(
                type = "open_schemes",
                label = when (lang) {
                    AppLanguage.MR -> "योजना उघडा"
                    AppLanguage.HI -> "योजना खोलें"
                    AppLanguage.EN -> "View Scheme"
                },
                schemeId = s.id,
            )
        }

        // Cached knowledge guide match
        val guideHits = OfflineKnowledgeSearch.filterArticles(articles, null, clean).take(2)
        if (guideHits.isNotEmpty()) {
            val g = guideHits.first()
            usedSources += "rag"
            citations += guideHits.map {
                SourceCitation(
                    docId = it.id,
                    sourceOrg = it.sourceOrg,
                    sourceTitle = it.sourceTitle,
                    title = it.title,
                    crop = it.crop,
                    topic = it.topic,
                    snippet = it.summary,
                    url = it.url,
                )
            }
            if (steps.isEmpty()) steps += g.actions.take(3)
        }

        val answer = buildString {
            when {
                schemeHits.isNotEmpty() -> {
                    val s = schemeHits.first()
                    append(
                        when (lang) {
                            AppLanguage.MR -> "ऑफलाइन सेव्ह माहिती नुसार: ${s.name} (${s.benefitBadge}). ${s.summary}"
                            AppLanguage.HI -> "ऑफ़लाइन सेव जानकारी अनुसार: ${s.name} (${s.benefitBadge})। ${s.summary}"
                            AppLanguage.EN -> "From saved offline schemes: ${s.name} (${s.benefitBadge}). ${s.summary}"
                        },
                    )
                }
                guideHits.isNotEmpty() -> {
                    val g = guideHits.first()
                    append(
                        when (lang) {
                            AppLanguage.MR -> "ऑफलाइन मार्गदर्शिकेनुसार (${g.sourceOrg}): ${g.summary}"
                            AppLanguage.HI -> "ऑफ़लाइन गाइड अनुसार (${g.sourceOrg}): ${g.summary}"
                            AppLanguage.EN -> "From your saved offline guide (${g.sourceOrg}): ${g.summary}"
                        },
                    )
                }
                liveCards.isNotEmpty() -> {
                    append(
                        when (lang) {
                            AppLanguage.MR -> "सध्या तुम्ही ऑफलाइन आहात. फोनवर सेव्ह केलेली शेतीची ताजी माहिती खाली दिली आहे."
                            AppLanguage.HI -> "अभी आप ऑफ़लाइन हैं। फोन में सेव की गई जानकारी नीचे दी गई है।"
                            AppLanguage.EN -> "You are currently offline. Showing the latest data cached on your phone below."
                        },
                    )
                }
                else -> {
                    append(
                        when (lang) {
                            AppLanguage.MR -> "सध्या इंटरनेट बंद आहे आणि या प्रश्नाशी जुळणारी सेव्ह मार्गदर्शिका सापडली नाही. कृपया 'मार्गदर्शिका' विभाग पहा किंवा नेटवर्क आल्यावर पुन्हा विचारा."
                            AppLanguage.HI -> "अभी इंटरनेट बंद है और इस प्रश्न से मिलती सेव गाइड नहीं मिली। कृपया 'गाइड' देखें या नेटवर्क आने पर फिर पूछें।"
                            AppLanguage.EN -> "You are currently offline and no saved guide matched this query. Browse Offline Guides or retry once online."
                        },
                    )
                }
            }
            if (hasImage) {
                append(
                    when (lang) {
                        AppLanguage.MR -> " (फोटो तपासण्यासाठी इंटरनेट सुरू करा.)"
                        AppLanguage.HI -> " (फोटो जांचने के लिए इंटरनेट चालू करें।)"
                        AppLanguage.EN -> " (Go online to analyze the attached photo.)"
                    },
                )
            }
        }

        val safety = guideHits.firstOrNull()?.dosageNote ?: when (lang) {
            AppLanguage.MR -> "इंटरनेट सुरू झाल्यावर अधिक सविस्तर व ताज्या माहितीसाठी पुन्हा विचारा."
            AppLanguage.HI -> "इंटरनेट चालू होने पर अधिक विस्तृत व ताज़ा जानकारी हेतु फिर पूछें।"
            AppLanguage.EN -> "Ask again when online for live farm reasoning and fresh updates."
        }

        return ChatAssistantResponse(
            message = clean,
            lang = lang.code,
            answer = answer,
            actionSteps = steps,
            safetyNote = safety,
            liveCards = liveCards,
            suggestedActions = actions.take(3),
            citations = citations.take(3),
            usedSources = usedSources.distinct(),
            retrievalMode = "offline",
        )
    }

    private fun detectCropType(low: String): CropType? = when {
        low.contains("banana") || low.contains("केळ") || low.contains("केल") -> CropType.BANANA
        low.contains("cotton") || low.contains("काप") || low.contains("कपास") -> CropType.COTTON
        low.contains("maize") || low.contains("corn") || low.contains("मक") -> CropType.MAIZE
        low.contains("bajra") || low.contains("millet") || low.contains("बाजर") -> CropType.BAJRA
        low.contains("jowar") || low.contains("sorghum") || low.contains("dadar") || low.contains("ज्वार") || low.contains("दादर") -> CropType.JOWAR
        low.contains("soybean") || low.contains("soyabean") || low.contains("सोयाबीन") -> CropType.SOYBEAN
        low.contains("gram") || low.contains("chickpea") || low.contains("harbhara") || low.contains("chana") || low.contains("हरभर") || low.contains("चना") -> CropType.GRAM
        low.contains("wheat") || low.contains("lokwan") || low.contains("गहू") || low.contains("गव्हा") || low.contains("गेहूं") -> CropType.WHEAT
        low.contains("tur") || low.contains("arhar") || low.contains("तूर") || low.contains("तुरी") || low.contains("तुअर") || low.contains("अरहर") -> CropType.TUR
        low.contains("brinjal") || low.contains("eggplant") || low.contains("bharit") || low.contains("वांग") || low.contains("भरीत") || low.contains("बैंगन") -> CropType.BRINJAL
        low.contains("onion") || low.contains("कांद") || low.contains("प्याज") -> CropType.ONION
        low.contains("tomato") || low.contains("टोम") || low.contains("टमाट") -> CropType.TOMATO
        else -> null
    }
}
