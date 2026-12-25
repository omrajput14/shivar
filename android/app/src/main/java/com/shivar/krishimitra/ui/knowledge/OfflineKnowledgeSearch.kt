package com.shivar.krishimitra.ui.knowledge

import com.shivar.krishimitra.data.model.KnowledgeArticle
import com.shivar.krishimitra.data.model.normalizeQuery

object OfflineKnowledgeSearch {
    private val termAliases = mapOf(
        "केळी" to listOf("banana", "sigatoka"),
        "केला" to listOf("banana"),
        "कांदा" to listOf("onion"),
        "प्याज" to listOf("onion"),
        "टोमॅटो" to listOf("tomato"),
        "टमाटर" to listOf("tomato"),
        "कापूस" to listOf("cotton"),
        "कपास" to listOf("cotton"),
        "मका" to listOf("maize", "corn"),
        "मक्का" to listOf("maize", "corn"),
        "सोयाबीन" to listOf("soybean"),
        "हरभरा" to listOf("gram", "chickpea"),
        "चना" to listOf("gram", "chickpea"),
        "डाळिंब" to listOf("pomegranate"),
        "अनार" to listOf("pomegranate"),
        "करपा" to listOf("sigatoka", "blight", "blotch"),
        "फुलकिडे" to listOf("thrips"),
        "बोंडअळी" to listOf("bollworm"),
        "लष्करी" to listOf("armyworm"),
        "लाल्या" to listOf("reddening", "magnesium"),
        "तेल्या" to listOf("telya", "bacterial blight"),
        "तण" to listOf("weed", "herbicide"),
        "ठिबक" to listOf("drip", "clogging", "emitter"),
    )

    fun filterArticles(
        articles: List<KnowledgeArticle>,
        cropFilter: String?,
        query: String,
    ): List<KnowledgeArticle> {
        val normCrop = cropFilter?.trim()?.lowercase()?.takeIf { it.isNotEmpty() && it != "all" }
        val base = if (normCrop == null) {
            articles
        } else {
            articles.filter { it.crop.equals(normCrop, ignoreCase = true) }
        }

        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return base

        val rawTokens = cleanQuery.split(Regex("\\s+"))
            .map { normalizeQuery(it) }
            .filter { it.isNotEmpty() }
        val expandedTokens = buildSet {
            addAll(rawTokens)
            val lower = cleanQuery.lowercase()
            termAliases.forEach { (k, vals) ->
                if (lower.contains(k)) {
                    vals.forEach { add(normalizeQuery(it)) }
                }
            }
        }

        val scored = base.mapNotNull { article ->
            val titleNorm = normalizeQuery(article.title)
            val tagsNorm = normalizeQuery(article.tags.joinToString(" "))
            val bodyNorm = normalizeQuery(
                "${article.summary} ${article.sourceOrg} ${article.topic} ${article.actions.joinToString(" ")}",
            )
            var score = 0
            expandedTokens.forEach { tok ->
                if (tok.isNotEmpty()) {
                    if (titleNorm.contains(tok)) score += 4
                    if (tagsNorm.contains(tok)) score += 3
                    if (bodyNorm.contains(tok)) score += 1
                }
            }
            if (score > 0) article to score else null
        }
        return scored.sortedByDescending { it.second }.map { it.first }
    }
}
