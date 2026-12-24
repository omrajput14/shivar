package com.shivar.krishimitra.core.i18n

import java.util.Locale

enum class AppLanguage(
    val code: String,
    val label: String,
    val compactLabel: String,
    val locale: Locale,
) {
    MR("mr", "मराठी", "मराठी", Locale("mr", "IN")),
    HI("hi", "हिंदी", "हिं", Locale("hi", "IN")),
    EN("en", "EN", "EN", Locale("en", "IN"));

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MR
    }
}
