package com.shivar.krishimitra.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.R
import com.shivar.krishimitra.core.i18n.AppLanguage

val LexendFontFamily = FontFamily(
    Font(R.font.lexend_regular, FontWeight.Normal),
    Font(R.font.lexend_medium, FontWeight.Medium),
    Font(R.font.lexend_semibold, FontWeight.SemiBold),
    Font(R.font.lexend_bold, FontWeight.Bold),
    Font(R.font.lexend_extrabold, FontWeight.ExtraBold),
)

val NotoDevanagariFontFamily = FontFamily(
    Font(R.font.noto_devanagari_regular, FontWeight.Normal),
    Font(R.font.noto_devanagari_medium, FontWeight.Medium),
    Font(R.font.noto_devanagari_semibold, FontWeight.SemiBold),
    Font(R.font.noto_devanagari_bold, FontWeight.Bold),
    Font(R.font.noto_devanagari_bold, FontWeight.ExtraBold),
)

fun fontFamilyFor(lang: AppLanguage): FontFamily = when (lang) {
    AppLanguage.MR, AppLanguage.HI -> NotoDevanagariFontFamily
    AppLanguage.EN -> LexendFontFamily
}

fun shivarTypography(lang: AppLanguage): Typography {
    val family = fontFamilyFor(lang)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 38.sp,
            lineHeight = 40.sp,
            letterSpacing = if (lang == AppLanguage.EN) (-1.1).sp else 0.sp,
        ),
        displaySmall = TextStyle(
            fontFamily = LexendFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.9).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 31.sp,
            letterSpacing = if (lang == AppLanguage.EN) (-0.6).sp else 0.sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 21.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        ),
    )
}
