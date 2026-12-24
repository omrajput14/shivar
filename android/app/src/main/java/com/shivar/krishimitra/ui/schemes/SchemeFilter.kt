package com.shivar.krishimitra.ui.schemes

import com.shivar.krishimitra.data.model.GovtScheme
import com.shivar.krishimitra.data.model.normalizeQuery

object SchemeFilter {
    fun filter(
        schemes: List<GovtScheme>,
        category: String,
        query: String,
    ): List<GovtScheme> {
        val cat = category.trim().lowercase().takeIf { it.isNotEmpty() && it != "all" }
        val byCat = if (cat == null) {
            schemes
        } else {
            schemes.filter { it.category.equals(cat, ignoreCase = true) }
        }

        val clean = query.trim()
        if (clean.isEmpty()) return byCat

        val tokens = clean.split(Regex("\\s+"))
            .map { normalizeQuery(it) }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return byCat

        return byCat.filter { s ->
            val blob = normalizeQuery(
                "${s.name} ${s.summary} ${s.benefitBadge} ${s.level} ${s.category} ${s.tags.joinToString(" ")}",
            )
            tokens.all { blob.contains(it) }
        }
    }
}
