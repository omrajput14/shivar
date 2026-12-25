package com.shivar.krishimitra.core.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemePreference(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(raw: String?): ThemePreference = when (raw?.trim()?.lowercase()) {
            LIGHT.key -> LIGHT
            DARK.key -> DARK
            else -> SYSTEM
        }
    }
}

class ThemeStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preference = MutableStateFlow(
        ThemePreference.fromKey(prefs.getString(KEY_THEME, ThemePreference.SYSTEM.key))
    )
    val preference: StateFlow<ThemePreference> = _preference.asStateFlow()

    fun setPreference(pref: ThemePreference) {
        if (_preference.value == pref) return
        _preference.value = pref
        prefs.edit().putString(KEY_THEME, pref.key).apply()
    }

    companion object {
        private const val PREFS_NAME = "shivar_prefs"
        private const val KEY_THEME = "km_theme_v1"
    }
}
