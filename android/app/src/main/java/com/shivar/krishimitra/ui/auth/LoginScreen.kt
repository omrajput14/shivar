package com.shivar.krishimitra.ui.auth

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.auth.ShivarAuthManager
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Exact /animate motion curves (never weak built-in EaseOut or ease-in on entrances)
private val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
private val EaseInOutStrong = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    authManager: ShivarAuthManager,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val view = LocalView.current
    val wasDark = colors.isDark

    // Keep status bar icons crisp white over the dark dawn horizon in both Light & Dark modes
    DisposableEffect(view, wasDark) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars ?: !wasDark
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLight
        }
    }

    var signingIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val isConfigured = remember(authManager) { authManager.isFirebaseConfigured }

    // GPU-only staggered entrance values (rare/first-time screen)
    val markAlpha = remember { Animatable(0f) }
    val markScale = remember { Animatable(if (reducedMotion) 1f else 0.94f) }
    val markDraw = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 14.dp.toPx() }) }
    val chipsAlpha = remember { Animatable(0f) }
    val chipsOffsetPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 10.dp.toPx() }) }
    val sheetAlpha = remember { Animatable(0f) }
    val sheetOffsetPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 26.dp.toPx() }) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            launch { markAlpha.animateTo(1f, tween(180, easing = EaseOutStrong)) }
            launch { titleAlpha.animateTo(1f, tween(180, easing = EaseOutStrong)) }
            launch { chipsAlpha.animateTo(1f, tween(180, easing = EaseOutStrong)) }
            launch { sheetAlpha.animateTo(1f, tween(180, easing = EaseOutStrong)) }
        } else {
            launch { markAlpha.animateTo(1f, tween(220, easing = EaseOutStrong)) }
            launch { markScale.animateTo(1f, tween(260, easing = EaseOutStrong)) }
            launch { markDraw.animateTo(1f, tween(440, easing = EaseOutStrong)) }
            delay(55)
            launch { titleAlpha.animateTo(1f, tween(240, easing = EaseOutStrong)) }
            launch { titleOffsetPx.animateTo(0f, tween(260, easing = EaseOutStrong)) }
            delay(55)
            launch { chipsAlpha.animateTo(1f, tween(220, easing = EaseOutStrong)) }
            launch { chipsOffsetPx.animateTo(0f, tween(240, easing = EaseOutStrong)) }
            delay(55)
            launch { sheetAlpha.animateTo(1f, tween(240, easing = EaseOutStrong)) }
            launch { sheetOffsetPx.animateTo(0f, tween(280, easing = EaseOutStrong)) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1B12)),
    ) {
        // Full-bleed botanical dawn horizon backdrop
        BotanicalHorizonBackdrop(
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Horizon Stage (~56% height)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp)
                    .padding(top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Bar: Frosted location chip + smooth language switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = Color.White.copy(alpha = 0.11f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = strings.subtitle,
                                color = Color.White.copy(alpha = 0.94f),
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppLanguage.entries.forEach { code ->
                            val active = code == lang
                            val pillBg by animateColorAsState(
                                targetValue = if (active) Color.White else Color.Transparent,
                                animationSpec = tween(180, easing = EaseInOutStrong),
                                label = "langPillBg",
                            )
                            val pillText by animateColorAsState(
                                targetValue = if (active) Color(0xFF0F2318) else Color.White.copy(alpha = 0.78f),
                                animationSpec = tween(180, easing = EaseInOutStrong),
                                label = "langPillText",
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 32.dp)
                                    .widthIn(min = 38.dp)
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .background(pillBg)
                                    .semantics { selected = active }
                                    .clickable(role = Role.Tab) {
                                        if (!active) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onLangChange(code)
                                        }
                                    }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = code.compactLabel,
                                    color = pillText,
                                    fontFamily = fontFamilyFor(code),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }
                    }
                }

                // Editorial Brand Centerpiece directly on the dawn horizon
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Animated Shivar Mark with subtle emerald halo ring
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = markAlpha.value
                                scaleX = markScale.value
                                scaleY = markScale.value
                            }
                            .size(84.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedShivarMark(
                            progress = markDraw.value,
                            sizeDp = 68,
                        )
                    }

                    // Display Title & 1-line tagline
                    Column(
                        modifier = Modifier.graphicsLayer {
                            alpha = titleAlpha.value
                            translationY = titleOffsetPx.value
                        },
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AnimatedContent(
                            targetState = lang,
                            transitionSpec = {
                                fadeIn(tween(180, easing = EaseOutStrong)) togetherWith
                                    fadeOut(tween(120, easing = EaseOutStrong))
                            },
                            label = "heroBrandCrossfade",
                        ) { activeLang ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = when (activeLang) {
                                        AppLanguage.MR -> "शिवार"
                                        AppLanguage.HI -> "शिवार"
                                        AppLanguage.EN -> "Shivar"
                                    },
                                    color = Color.White,
                                    fontFamily = fontFamilyFor(activeLang),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 40.sp,
                                    lineHeight = 46.sp,
                                    letterSpacing = if (activeLang == AppLanguage.EN) (-0.9).sp else 0.sp,
                                )
                                Text(
                                    text = when (activeLang) {
                                        AppLanguage.MR -> "तुमच्या शेताचा खरा साथीदार · कृषी मित्र"
                                        AppLanguage.HI -> "आपके खेत का सच्चा साथी · कृषि मित्र"
                                        AppLanguage.EN -> "Your field's daily companion · KrishiMitra"
                                    },
                                    color = Color.White.copy(alpha = 0.86f),
                                    fontFamily = fontFamilyFor(activeLang),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.5.sp,
                                    lineHeight = 22.sp,
                                )
                            }
                        }
                    }

                    // Compact scannable capability chips
                    FlowRow(
                        modifier = Modifier.graphicsLayer {
                            alpha = chipsAlpha.value
                            translationY = chipsOffsetPx.value
                        },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HorizonPill(
                            icon = Icons.Rounded.BarChart,
                            label = when (lang) {
                                AppLanguage.MR -> "बाजारभाव"
                                AppLanguage.HI -> "मंडी भाव"
                                AppLanguage.EN -> "Live Rates"
                            },
                            lang = lang,
                        )
                        HorizonPill(
                            icon = Icons.Rounded.WbSunny,
                            label = when (lang) {
                                AppLanguage.MR -> "हवामान"
                                AppLanguage.HI -> "मौसम"
                                AppLanguage.EN -> "Weather"
                            },
                            lang = lang,
                        )
                        HorizonPill(
                            icon = Icons.Rounded.AutoAwesome,
                            label = when (lang) {
                                AppLanguage.MR -> "कृषी मित्र AI"
                                AppLanguage.HI -> "कृषि मित्र AI"
                                AppLanguage.EN -> "KrishiMitra AI"
                            },
                            lang = lang,
                        )
                        HorizonPill(
                            icon = Icons.Rounded.AccountBalance,
                            label = when (lang) {
                                AppLanguage.MR -> "योजना"
                                AppLanguage.HI -> "योजनाएं"
                                AppLanguage.EN -> "Schemes"
                            },
                            lang = lang,
                        )
                    }
                }
            }

            // Anchored Bottom Auth Sheet (Warm Harvest Cream / Pine Night)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = sheetAlpha.value
                        translationY = sheetOffsetPx.value
                    }
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.45f),
                    ),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = colors.bg,
                border = BorderStroke(
                    width = 0.5.dp,
                    color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f),
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                        .padding(top = 24.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Subtle handle indicator
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .background(colors.border),
                    )

                    AnimatedContent(
                        targetState = lang,
                        transitionSpec = {
                            fadeIn(tween(180, easing = EaseOutStrong)) togetherWith
                                fadeOut(tween(120, easing = EaseOutStrong))
                        },
                        label = "sheetTextCrossfade",
                        modifier = Modifier.fillMaxWidth(),
                    ) { activeLang ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = when (activeLang) {
                                    AppLanguage.MR -> "सुरू करण्यासाठी लॉगिन करा"
                                    AppLanguage.HI -> "शुरू करने के लिए लॉगिन करें"
                                    AppLanguage.EN -> "Sign in to your farm"
                                },
                                color = colors.text,
                                fontFamily = fontFamilyFor(activeLang),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                lineHeight = 28.sp,
                                letterSpacing = if (activeLang == AppLanguage.EN) (-0.4).sp else 0.sp,
                            )
                            Text(
                                text = when (activeLang) {
                                    AppLanguage.MR -> "थेट बाजारभाव, हवामान, फोटो रोगनिदान आणि तुमचे प्लॉट्स एकाच ठिकाणी."
                                    AppLanguage.HI -> "लाइव मंडी भाव, मौसम, फोटो रोग जांच और आपके प्लॉट एक ही जगह।"
                                    AppLanguage.EN -> "Live mandi rates, spray weather, plant scans, and your plots in one place."
                                },
                                color = colors.textMuted,
                                fontFamily = fontFamilyFor(activeLang),
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                            )
                        }
                    }

                    // Compact setup notice only when Firebase isn't configured yet
                    if (!isConfigured) {
                        Surface(
                            shape = RoundedCornerShape(ShivarRadius.input),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = colors.warn,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "Firebase सेटअप बाकी: android/app/google-services.json जोडा."
                                        AppLanguage.HI -> "Firebase सेटअप बाकी: android/app/google-services.json जोड़ें।"
                                        AppLanguage.EN -> "Setup pending: add android/app/google-services.json to enable login."
                                    },
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                )
                            }
                        }
                    }

                    // Symmetric animated error banner
                    AnimatedVisibility(
                        visible = errorMessage != null,
                        enter = slideInVertically(tween(180, easing = EaseOutStrong)) { if (reducedMotion) 0 else it / 4 } +
                            fadeIn(tween(180, easing = EaseOutStrong)),
                        exit = slideOutVertically(tween(150, easing = EaseOutStrong)) { if (reducedMotion) 0 else it / 4 } +
                            fadeOut(tween(150, easing = EaseOutStrong)),
                    ) {
                        errorMessage?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(ShivarRadius.input),
                                color = colors.negBg,
                                border = BorderStroke(1.dp, colors.neg.copy(alpha = 0.28f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = colors.neg,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(17.dp),
                                    )
                                    Text(
                                        text = err,
                                        color = colors.neg,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Tactile GPU-scaled Continue with Google CTA
                    val interaction = remember { MutableInteractionSource() }
                    val isPressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
                        animationSpec = tween(120, easing = EaseOutStrong),
                        label = "googleBtnPress",
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .shadow(
                                elevation = if (colors.isDark) 4.dp else 8.dp,
                                shape = RoundedCornerShape(ShivarRadius.pill),
                                ambientColor = Color.Black.copy(alpha = 0.14f),
                                spotColor = Color.Black.copy(alpha = 0.14f),
                            )
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                enabled = !signingIn,
                                role = Role.Button,
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                errorMessage = null
                                signingIn = true
                                scope.launch {
                                    val res = authManager.signInWithGoogle(context, lang)
                                    signingIn = false
                                    res.onFailure { err ->
                                        errorMessage = err.message
                                    }
                                }
                            },
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = if (colors.isDark) Color(0xFF1A2D21) else Color.White,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (colors.isDark) Color.White.copy(alpha = 0.16f) else colors.border,
                        ),
                    ) {
                        AnimatedContent(
                            targetState = signingIn,
                            transitionSpec = {
                                fadeIn(tween(180, easing = EaseOutStrong)) togetherWith
                                    fadeOut(tween(120, easing = EaseOutStrong))
                            },
                            label = "ctaContent",
                            modifier = Modifier.fillMaxSize(),
                        ) { loading ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                if (loading) {
                                    CircularProgressIndicator(
                                        color = colors.accent,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.MR -> "खाते जोडत आहे..."
                                            AppLanguage.HI -> "खाता जुड़ रहा है..."
                                            AppLanguage.EN -> "Signing in..."
                                        },
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    )
                                } else {
                                    GoogleGMark(modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.MR -> "Google ने सुरू ठेवा"
                                            AppLanguage.HI -> "Google से जारी रखें"
                                            AppLanguage.EN -> "Continue with Google"
                                        },
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Minimal trust line
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "१००% मोफत व ओपन-सोर्स · Google द्वारे सुरक्षित"
                                AppLanguage.HI -> "100% मुफ़्त व ओपन-सोर्स · Google द्वारा सुरक्षित"
                                AppLanguage.EN -> "100% free & open-source · Secured by Google"
                            },
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizonPill(
    icon: ImageVector,
    label: String,
    lang: AppLanguage,
) {
    Surface(
        shape = RoundedCornerShape(ShivarRadius.pill),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF4ADE80),
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.94f),
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
        }
    }
}

/**
 * Full-bleed botanical dawn horizon backdrop echoing Shivar's terraced Jalgaon fields.
 */
@Composable
private fun BotanicalHorizonBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Deep pine dawn sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A1A11),
                    0.35f to Color(0xFF10301E),
                    0.62f to Color(0xFF164228),
                    1.0f to Color(0xFF0A1A11),
                ),
            ),
        )

        // Subtle warm harvest sunrise glow behind the horizon ridge
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF59E0B).copy(alpha = 0.22f),
                    Color(0xFF4ADE80).copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.78f, h * 0.24f),
                radius = w * 0.78f,
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.78f, h * 0.24f),
        )

        // Back rolling field ridge
        val backHill = Path().apply {
            moveTo(0f, h * 0.44f)
            cubicTo(w * 0.28f, h * 0.36f, w * 0.62f, h * 0.50f, w, h * 0.39f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backHill, color = Color(0xFF133A23).copy(alpha = 0.82f))

        // Subtle golden dawn hairline along the back ridge
        val ridgeLine = Path().apply {
            moveTo(0f, h * 0.44f)
            cubicTo(w * 0.28f, h * 0.36f, w * 0.62f, h * 0.50f, w, h * 0.39f)
        }
        drawPath(
            ridgeLine,
            color = Color(0xFFFCD34D).copy(alpha = 0.20f),
            style = Stroke(width = 2.5f, cap = StrokeCap.Round),
        )

        // Mid contoured crop furrow lines
        val midHill = Path().apply {
            moveTo(0f, h * 0.52f)
            cubicTo(w * 0.36f, h * 0.46f, w * 0.70f, h * 0.58f, w, h * 0.48f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(midHill, color = Color(0xFF0E291A).copy(alpha = 0.90f))

        for (i in 0..2) {
            val yOff = h * (0.485f + i * 0.032f)
            val furrow = Path().apply {
                moveTo(0f, yOff + h * 0.025f)
                cubicTo(w * 0.34f, yOff - h * 0.025f, w * 0.68f, yOff + h * 0.055f, w, yOff - h * 0.01f)
            }
            drawPath(
                furrow,
                color = Color(0xFF4ADE80).copy(alpha = 0.14f - i * 0.03f),
                style = Stroke(width = 2f, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Progressive-draw Shivar furrow emblem for the rare/first-time login stage.
 */
@Composable
private fun AnimatedShivarMark(
    progress: Float,
    sizeDp: Int = 68,
) {
    val colors = LocalShivarColors.current
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = colors.accent,
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f),
        )

        fun drawTrimmed(path: Path, color: Color, width: Float) {
            val pm = PathMeasure()
            pm.setPath(path, false)
            val dst = Path()
            pm.getSegment(0f, pm.length * progress.coerceIn(0f, 1f), dst, true)
            drawPath(dst, color = color, style = Stroke(width = width, cap = StrokeCap.Round))
        }

        val lower = Path().apply {
            moveTo(w * 0.25f, h * 0.69f)
            cubicTo(w * 0.36f, h * 0.59f, w * 0.48f, h * 0.55f, w * 0.75f, h * 0.55f)
        }
        val middle = Path().apply {
            moveTo(w * 0.25f, h * 0.52f)
            cubicTo(w * 0.36f, h * 0.42f, w * 0.48f, h * 0.38f, w * 0.75f, h * 0.38f)
        }
        val top = Path().apply {
            moveTo(w * 0.34f, h * 0.34f)
            cubicTo(w * 0.42f, h * 0.29f, w * 0.52f, h * 0.26f, w * 0.66f, h * 0.26f)
        }

        drawTrimmed(lower, Color.White.copy(alpha = 0.62f), w * 0.075f)
        drawTrimmed(middle, Color.White, w * 0.075f)
        drawTrimmed(top, Color(0xFFFCD34D), w * 0.068f)
    }
}

/** Crisp 4-color Google "G" emblem drawn natively on Compose Canvas. */
@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.width * 0.21f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -15f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 225f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width * 0.96f, size.height * 0.50f),
            strokeWidth = stroke * 0.95f,
            cap = StrokeCap.Butt,
        )
    }
}
