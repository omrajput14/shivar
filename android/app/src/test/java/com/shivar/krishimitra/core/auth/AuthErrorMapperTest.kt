package com.shivar.krishimitra.core.auth

import com.shivar.krishimitra.core.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthErrorMapperTest {
    @Test
    fun userFirstNameAndInitialsDerivedCleanly() {
        val full = ShivarUser("u1", "Om Rajput", "om@example.com")
        assertEquals("Om", full.firstName)
        assertEquals("OR", full.initials)

        val single = ShivarUser("u2", "Ramesh", "ramesh@example.com")
        assertEquals("Ramesh", single.firstName)
        assertEquals("RA", single.initials)

        val blankName = ShivarUser("u3", "   ", "shetkari@example.com")
        assertEquals("shetkari", blankName.firstName)
        assertEquals("SH", blankName.initials)
    }

    @Test
    fun allFailureKindsHaveLocalizedMessages() {
        AuthFailureKind.entries.forEach { kind ->
            AppLanguage.entries.forEach { lang ->
                val msg = AuthErrorMapper.localizedMessage(kind, lang)
                assertTrue("Empty message for $kind / $lang", msg.isNotBlank())
            }
        }
    }
}
