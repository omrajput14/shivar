package com.shivar.krishimitra.ui.auth

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.shivar.krishimitra.R
import com.shivar.krishimitra.core.auth.ShivarAuthManager
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.components.ShivarLogoMark
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import com.shivar.krishimitra.ui.theme.rememberReducedMotion
import com.shivar.krishimitra.ui.theme.shivarPressScale
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val imageRes: Int,
    val titleEn: String,
    val titleMr: String,
    val titleHi: String,
    val subEn: String,
    val subMr: String,
    val subHi: String,
)

private val ONBOARDING_SLIDES = listOf(
    OnboardingSlide(
        imageRes = R.drawable.onboard_mandi,
        titleEn = "LIVE MANDI RATES.\nZERO WAITING.",
        titleMr = "थेट बाजारभाव.\nदररोज वेळेवर.",
        titleHi = "लाइव मंडी भाव.\nहर दिन समय पर.",
        subEn = "Wade · Chalisgaon · Lasalgaon · Burhanpur",
        subMr = "वाडे · चाळीसगाव · लासलगाव · बुरहानपूर",
        subHi = "वाडे · चालीसगांव · लासलगांव · बुरहानपुर",
    ),
    OnboardingSlide(
        imageRes = R.drawable.onboard_scanner,
        titleEn = "SCAN LEAVES.\nKNOW THE CURE.",
        titleMr = "पाने तपासा.\nअचूक उपाय मिळवा.",
        titleHi = "पत्ते जांचें.\nसही इलाज पाएं.",
        subEn = "ICAR-backed crop doctor & 7-day spray window",
        subMr = "ICAR आधारित रोगनिदान आणि ७ दिवसांचा फवारणी सल्ला",
        subHi = "ICAR आधारित रोग जांच और 7 दिन की छिड़काव सलाह",
    ),
    OnboardingSlide(
        imageRes = R.drawable.onboard_farm_world,
        titleEn = "ONE COMPANION FOR\nYOUR ENTIRE FARM.",
        titleMr = "तुमच्या संपूर्ण शेतीसाठी\nएकच साथीदार.",
        titleHi = "आपकी पूरी खेती का\nएक सच्चा साथी.",
        subEn = "Rates, weather, crop AI, diary & govt schemes",
        subMr = "बाजारभाव, हवामान, पीक AI, खर्च वही आणि योजना",
        subHi = "मंडी भाव, मौसम, फसल AI, खर्च डायरी और योजनाएं",
    ),
)

/**
 * Wise-inspired 3-slide tactile onboarding + crisp Stripe-clarity Google Sign-In.
 * Pure #FFFFFF white canvas (Light) / #0D140C (Dark), 3.dp progress bar,
 * bespoke painterly 3D sculptures, ultra-bold display headlines, and #9FE870 pill CTAs.
 */
@Composable
fun LoginScreen(
    authManager: ShivarAuthManager,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
) {
    val colors = LocalShivarColors.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val view = LocalView.current
    val fontScale = LocalDensity.current.fontScale
    val isLargeFont = fontScale > 1.35f
    val isDark = colors.isDark

    // Status bar icons match the crisp white (Light) or deep forest (Dark) background
    DisposableEffect(view, isDark) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars ?: !isDark
        controller?.isAppearanceLightStatusBars = !isDark
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLight
        }
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { ONBOARDING_SLIDES.size })
    var signingIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val isConfigured = remember(authManager) { authManager.isFirebaseConfigured }

    val progressTarget = (pagerState.currentPage + 1f) / ONBOARDING_SLIDES.size.toFloat()
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 260,
            easing = ShivarMotion.EaseOut,
        ),
        label = "onboardingProgress",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Chrome: Monochrome mark + trilingual switcher + 3.dp progress bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShivarLogoMark(
                        sizeDp = 28,
                        containerColor = colors.brightAccent,
                        inkColor = colors.onBrightAccent,
                        cornerRadiusFraction = 0.28f,
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.MR, AppLanguage.HI -> "शिवार"
                            AppLanguage.EN -> "Shivar"
                        },
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        letterSpacing = if (lang == AppLanguage.EN) (-0.4).sp else 0.sp,
                    )
                }

                // Compact trilingual segmented pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(colors.surfaceSubtle)
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppLanguage.entries.forEach { code ->
                        val active = code == lang
                        val pillBg by animateColorAsState(
                            targetValue = if (active) {
                                if (isDark) colors.obsidianSoft else colors.surface
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(180, easing = ShivarMotion.EaseInOut),
                            label = "onboardLangBg",
                        )
                        val pillText by animateColorAsState(
                            targetValue = if (active) colors.text else colors.textMuted,
                            animationSpec = tween(180, easing = ShivarMotion.EaseInOut),
                            label = "onboardLangText",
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

            // 3.dp Wise-style progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(colors.border),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(if (isDark) colors.brightAccent else colors.obsidian),
                )
            }
        }

        // Center Stage: 3-slide HorizontalPager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            val slide = ONBOARDING_SLIDES[page]
            val headline = when (lang) {
                AppLanguage.MR -> slide.titleMr
                AppLanguage.HI -> slide.titleHi
                AppLanguage.EN -> slide.titleEn
            }
            val subline = when (lang) {
                AppLanguage.MR -> slide.subMr
                AppLanguage.HI -> slide.subHi
                AppLanguage.EN -> slide.subEn
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Crisp container in dark mode so white-backed painterly sculptures stay intentional
                val artSize = if (isLargeFont) 168.dp else 256.dp
                Box(
                    modifier = if (isDark) {
                        Modifier
                            .size(if (isLargeFont) 168.dp else 252.dp)
                            .clip(RoundedCornerShape(36.dp))
                            .background(Color.White)
                            .border(1.dp, colors.border, RoundedCornerShape(36.dp))
                            .padding(10.dp)
                    } else {
                        Modifier.size(artSize)
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = slide.imageRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(modifier = Modifier.height(if (isLargeFont) 18.dp else 32.dp))

                AnimatedContent(
                    targetState = lang,
                    transitionSpec = {
                        fadeIn(tween(160, easing = ShivarMotion.EaseOut)) togetherWith
                            fadeOut(tween(120, easing = ShivarMotion.EaseOut))
                    },
                    label = "slideTextCrossfade",
                ) { activeLang ->
                    val activeHeadline = when (activeLang) {
                        AppLanguage.MR -> slide.titleMr
                        AppLanguage.HI -> slide.titleHi
                        AppLanguage.EN -> slide.titleEn
                    }
                    val activeSub = when (activeLang) {
                        AppLanguage.MR -> slide.subMr
                        AppLanguage.HI -> slide.subHi
                        AppLanguage.EN -> slide.subEn
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = activeHeadline,
                            color = colors.text,
                            fontFamily = fontFamilyFor(activeLang),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (activeLang == AppLanguage.EN) 30.sp else 28.sp,
                            lineHeight = if (activeLang == AppLanguage.EN) 33.sp else 36.sp,
                            letterSpacing = if (activeLang == AppLanguage.EN) (-0.9).sp else 0.sp,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = activeSub,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(activeLang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        // Bottom Thumb-Zone Action Stack
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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

            AnimatedVisibility(
                visible = errorMessage != null,
                enter = slideInVertically(tween(180, easing = ShivarMotion.EaseOut)) { if (reducedMotion) 0 else it / 4 } +
                    fadeIn(tween(180, easing = ShivarMotion.EaseOut)),
                exit = slideOutVertically(tween(150, easing = ShivarMotion.EaseOut)) { if (reducedMotion) 0 else it / 4 } +
                    fadeOut(tween(150, easing = ShivarMotion.EaseOut)),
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

            val isFinalSlide = pagerState.currentPage == ONBOARDING_SLIDES.lastIndex
            if (!isFinalSlide) {
                val continueInteraction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .shivarPressScale(enabled = true, interactionSource = continueInteraction)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable(
                            interactionSource = continueInteraction,
                            indication = null,
                            role = Role.Button,
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = pagerState.currentPage + 1,
                                    animationSpec = tween(
                                        durationMillis = if (reducedMotion) 0 else 280,
                                        easing = ShivarMotion.EaseOut,
                                    ),
                                )
                            }
                        },
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.brightAccent,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "पुढे चला"
                                AppLanguage.HI -> "आगे बढ़ें"
                                AppLanguage.EN -> "Continue"
                            },
                            color = colors.onBrightAccent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = ONBOARDING_SLIDES.lastIndex,
                                    animationSpec = tween(
                                        durationMillis = if (reducedMotion) 0 else 260,
                                        easing = ShivarMotion.EaseOut,
                                    ),
                                )
                            }
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "थेट लॉगिन करा"
                            AppLanguage.HI -> "सीधे लॉगिन करें"
                            AppLanguage.EN -> "Skip to sign in"
                        },
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        textDecoration = TextDecoration.Underline,
                    )
                }
            } else {
                // Final Slide: Crisp Solid Carbon (Light) / Bright Leaf (Dark) Google Sign-In Pill
                val googleInteraction = remember { MutableInteractionSource() }
                val ctaBg = if (isDark) colors.brightAccent else Color(0xFF0E0F0C)
                val ctaFg = if (isDark) colors.onBrightAccent else Color.White

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .shivarPressScale(enabled = !signingIn, interactionSource = googleInteraction)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable(
                            interactionSource = googleInteraction,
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
                    color = ctaBg,
                ) {
                    AnimatedContent(
                        targetState = signingIn,
                        transitionSpec = {
                            fadeIn(tween(180, easing = ShivarMotion.EaseOut)) togetherWith
                                fadeOut(tween(120, easing = ShivarMotion.EaseOut))
                        },
                        label = "ctaContent",
                        modifier = Modifier.fillMaxWidth(),
                    ) { loading ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    color = ctaFg,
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
                                    color = ctaFg,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                )
                            } else {
                                GoogleGMark(modifier = Modifier.size(21.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "Google ने सुरू ठेवा"
                                        AppLanguage.HI -> "Google से जारी रखें"
                                        AppLanguage.EN -> "Continue with Google"
                                    },
                                    color = ctaFg,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.heightIn(min = 36.dp),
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
