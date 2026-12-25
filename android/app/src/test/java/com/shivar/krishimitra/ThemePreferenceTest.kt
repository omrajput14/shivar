package com.shivar.krishimitra

import com.shivar.krishimitra.core.theme.ThemePreference
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemePreferenceTest {
    @Test
    fun fromKeyParsesValidValues() {
        assertEquals(ThemePreference.LIGHT, ThemePreference.fromKey("light"))
        assertEquals(ThemePreference.DARK, ThemePreference.fromKey("DARK"))
        assertEquals(ThemePreference.SYSTEM, ThemePreference.fromKey("system"))
        assertEquals(ThemePreference.LIGHT, ThemePreference.fromKey("  light  "))
    }

    @Test
    fun fromKeyDefaultsToSystemForUnknownOrNull() {
        assertEquals(ThemePreference.SYSTEM, ThemePreference.fromKey(null))
        assertEquals(ThemePreference.SYSTEM, ThemePreference.fromKey(""))
        assertEquals(ThemePreference.SYSTEM, ThemePreference.fromKey("sepia"))
    }
}
