package com.shivar.krishimitra.core.i18n

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LanguageStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANG, AppLanguage.MR.code))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        if (_language.value == lang) return
        _language.value = lang
        prefs.edit().putString(KEY_LANG, lang.code).apply()
    }

    fun getSelectedCrop(): String = prefs.getString(KEY_CROP, "banana") ?: "banana"

    fun setSelectedCrop(crop: String) {
        prefs.edit().putString(KEY_CROP, crop).apply()
    }

    companion object {
        private const val PREFS_NAME = "shivar_prefs"
        private const val KEY_LANG = "km_lang_v1"
        private const val KEY_CROP = "km_crop_v1"
    }
}
