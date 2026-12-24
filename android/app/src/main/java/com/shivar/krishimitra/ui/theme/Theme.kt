package com.shivar.krishimitra.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.shivar.krishimitra.core.i18n.AppLanguage

object ShivarRadius {
    val hero = 24.dp
    val xl = 20.dp
    val card = 16.dp
    val input = 12.dp
    val tag = 8.dp
    val pill = 9999.dp
}

object ShivarSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val dockClearance = 112.dp
}

private val ShivarShapes = Shapes(
    extraSmall = RoundedCornerShape(ShivarRadius.tag),
    small = RoundedCornerShape(ShivarRadius.input),
    medium = RoundedCornerShape(ShivarRadius.card),
    large = RoundedCornerShape(ShivarRadius.xl),
    extraLarge = RoundedCornerShape(ShivarRadius.hero),
)

val LocalShivarColors = staticCompositionLocalOf<ShivarColors> { LightShivarColors }

@Composable
fun ShivarTheme(
    lang: AppLanguage = AppLanguage.MR,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkShivarColors else LightShivarColors

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentTint,
            onPrimaryContainer = colors.positive,
            secondary = colors.amber,
            onSecondary = colors.obsidian,
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceSubtle,
            onSurfaceVariant = colors.textMuted,
            outline = colors.border,
            error = colors.neg,
            onError = colors.onAccent,
            errorContainer = colors.negBg,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentTint,
            onPrimaryContainer = colors.accentDark,
            secondary = colors.amber,
            onSecondary = colors.onAccent,
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceSubtle,
            onSurfaceVariant = colors.textMuted,
            outline = colors.border,
            error = colors.neg,
            onError = colors.onAccent,
            errorContainer = colors.negBg,
        )
    }

    CompositionLocalProvider(LocalShivarColors provides colors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = shivarTypography(lang),
            shapes = ShivarShapes,
            content = content,
        )
    }
}
