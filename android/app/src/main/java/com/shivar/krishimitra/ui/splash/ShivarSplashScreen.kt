package com.shivar.krishimitra.ui.splash

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.components.ShivarLogoMark
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import com.shivar.krishimitra.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Confident, tightened cold-start launch reveal (~650ms) built around
 * "The Sculpted Shivar Monogram":
 *  - Frame 0 is immediately legible (never a blank frame)
 *  - Two contoured field ribbons converge symmetrically along the furrow
 *  - Harvest Gold seed point settles into the negative-space pocket
 *  - Clean Shivar / शिवार wordmark rises gently (`8.dp -> 0`)
 *
 * Strictly obeys `better-motion`: strong ease-out, GPU-only graphicsLayer,
 * concentric radii (outer 32.dp = inner 22.dp + 10.dp padding), reduced motion.
 */
@Composable
fun ShivarSplashScreen(
    lang: AppLanguage,
    onFinished: () -> Unit,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val reducedMotion = rememberReducedMotion()

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prev = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (prev != null) {
                controller.isAppearanceLightStatusBars = prev
            }
        }
    }

    val markAlpha = remember { Animatable(0.94f) }
    val markScale = remember { Animatable(if (reducedMotion) 1f else 0.96f) }
    val lockProgress = remember { Animatable(if (reducedMotion) 1f else 0.30f) }
    val seedProgress = remember { Animatable(if (reducedMotion) 1f else 0.20f) }
    val wordAlpha = remember { Animatable(if (reducedMotion) 1f else 0.35f) }
    val wordOffsetPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 8.dp.toPx() }) }
    val footerAlpha = remember { Animatable(if (reducedMotion) 1f else 0.35f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            launch { markAlpha.animateTo(1f, tween(180, easing = ShivarMotion.EaseOut)) }
            delay(260)
            onFinished()
        } else {
            // 0–280ms: Monogram settles and terraced field ribbons converge
            launch { markAlpha.animateTo(1f, tween(200, easing = ShivarMotion.EaseOut)) }
            launch { markScale.animateTo(1f, tween(260, easing = ShivarMotion.EaseOut)) }
            launch { lockProgress.animateTo(1f, tween(280, easing = ShivarMotion.EaseOut)) }

            // 100ms delay: Harvest Gold seed point + wordmark lock in cleanly
            delay(100)
            launch { seedProgress.animateTo(1f, tween(200, easing = ShivarMotion.EaseOut)) }
            launch { wordAlpha.animateTo(1f, tween(220, easing = ShivarMotion.EaseOut)) }
            launch { wordOffsetPx.animateTo(0f, tween(220, easing = ShivarMotion.EaseOut)) }
            launch { footerAlpha.animateTo(1f, tween(200, easing = ShivarMotion.EaseOut)) }

            delay(320)
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF08150E)),
        contentAlignment = Alignment.Center,
    ) {
        // Minimal Botanical Obsidian gradient with subtle ambient crown glow (no noisy contours)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF08150E),
                        0.5f to Color(0xFF0F2418),
                        1.0f to Color(0xFF08150E),
                    ),
                ),
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4ADE80).copy(alpha = 0.08f * lockProgress.value),
                        Color(0xFFFBBF24).copy(alpha = 0.03f * seedProgress.value),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.50f, h * 0.45f),
                    radius = w * 0.62f,
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.50f, h * 0.45f),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            // Concentric housing: outer 32.dp = inner 22.dp (96 * 0.23) + 10.dp padding
            Surface(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = markAlpha.value
                        scaleX = markScale.value
                        scaleY = markScale.value
                    }
                    .size(116.dp),
                shape = RoundedCornerShape(32.dp),
                color = Color.White.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ShivarLogoMark(
                        sizeDp = 96,
                        cornerRadiusFraction = 0.23f,
                        lockProgress = lockProgress.value,
                        seedProgress = seedProgress.value,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = wordAlpha.value
                    translationY = wordOffsetPx.value
                },
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "शिवार"
                        AppLanguage.HI -> "शिवार"
                        AppLanguage.EN -> "Shivar"
                    },
                    color = Color(0xFFF7F4EC),
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    letterSpacing = if (lang == AppLanguage.EN) (-0.8).sp else 0.sp,
                )
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "कृषी मित्र · तुमचा शेती साथीदार"
                        AppLanguage.HI -> "कृषि मित्र · आपका खेती साथी"
                        AppLanguage.EN -> "KrishiMitra · Farm Companion"
                    },
                    color = Color(0xFFA1B8AA),
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                )
            }
        }

        Text(
            text = when (lang) {
                AppLanguage.MR -> "वाडे · चाळीसगाव · जळगाव"
                AppLanguage.HI -> "वाडे · चालीसगांव · जलगांव"
                AppLanguage.EN -> "Wade · Chalisgaon · Jalgaon"
            },
            color = Color(0xFFF7F4EC).copy(alpha = 0.48f),
            fontFamily = fontFamilyFor(lang),
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .graphicsLayer { alpha = footerAlpha.value },
        )
    }
}
