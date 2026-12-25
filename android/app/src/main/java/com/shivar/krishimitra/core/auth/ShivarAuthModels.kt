package com.shivar.krishimitra.core.auth

import androidx.compose.runtime.staticCompositionLocalOf
import com.shivar.krishimitra.core.i18n.AppLanguage

data class ShivarUser(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String? = null,
) {
    val firstName: String
        get() {
            val clean = displayName.trim()
            if (clean.isNotEmpty()) {
                return clean.split(Regex("\\s+")).first()
            }
            val emailPrefix = email.substringBefore("@").trim()
            return emailPrefix.ifBlank { "Farmer" }
        }

    val initials: String
        get() {
            val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                return "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            }
            if (parts.size == 1) {
                return parts[0].take(2).uppercase()
            }
            val mail = email.substringBefore("@").trim()
            return mail.take(2).uppercase().ifBlank { "KM" }
        }
}

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val user: ShivarUser) : AuthState
}

enum class AuthFailureKind {
    CANCELLED,
    NOT_CONFIGURED,
    NO_GOOGLE_ACCOUNT,
    NETWORK,
    UNKNOWN,
}

object AuthErrorMapper {
    fun localizedMessage(kind: AuthFailureKind, lang: AppLanguage): String = when (kind) {
        AuthFailureKind.CANCELLED -> when (lang) {
            AppLanguage.MR -> "लॉगिन रद्द केले. पुन्हा प्रयत्न करण्यासाठी 'Google ने सुरू ठेवा' वर टॅप करा."
            AppLanguage.HI -> "लॉगिन रद्द हुआ। फिर से प्रयास करने के लिए 'Google से जारी रखें' टैप करें।"
            AppLanguage.EN -> "Sign-in was cancelled. Tap Continue with Google to try again."
        }
        AuthFailureKind.NOT_CONFIGURED -> when (lang) {
            AppLanguage.MR -> "Firebase Google लॉगिन अद्याप सेट नाही. कृपया android/app/google-services.json फाइल जोडा (docs/FIREBASE_AUTH_SETUP.md पहा)."
            AppLanguage.HI -> "Firebase Google लॉगिन अभी सेट नहीं है। कृपया android/app/google-services.json जोड़ें (docs/FIREBASE_AUTH_SETUP.md देखें)।"
            AppLanguage.EN -> "Firebase Google Sign-In is not configured yet. Place google-services.json in android/app/ (see docs/FIREBASE_AUTH_SETUP.md)."
        }
        AuthFailureKind.NO_GOOGLE_ACCOUNT -> when (lang) {
            AppLanguage.MR -> "या फोनवर Google खाते सापडले नाही. कृपया फोन सेटिंग्जमध्ये Google खाते जोडा."
            AppLanguage.HI -> "इस फोन पर कोई Google खाता नहीं मिला। कृपया सेटिंग्स में Google खाता जोड़ें।"
            AppLanguage.EN -> "No Google account found on this device. Add one in Settings and try again."
        }
        AuthFailureKind.NETWORK -> when (lang) {
            AppLanguage.MR -> "इंटरनेट कनेक्शन नाही. नेटवर्क तपासून पुन्हा प्रयत्न करा."
            AppLanguage.HI -> "इंटरनेट कनेक्शन नहीं है। नेटवर्क जांचकर फिर प्रयास करें।"
            AppLanguage.EN -> "No internet connection. Check your signal and try again."
        }
        AuthFailureKind.UNKNOWN -> when (lang) {
            AppLanguage.MR -> "लॉगिन करताना अडचण आली. कृपया थोड्या वेळाने पुन्हा प्रयत्न करा."
            AppLanguage.HI -> "लॉगिन करते समय समस्या आई। कृपया थोड़ी देर बाद फिर प्रयास करें।"
            AppLanguage.EN -> "Could not sign in with Google right now. Please try again."
        }
    }
}

val LocalShivarUser = staticCompositionLocalOf<ShivarUser?> { null }
val LocalOnOpenAccount = staticCompositionLocalOf<(() -> Unit)?> { null }
