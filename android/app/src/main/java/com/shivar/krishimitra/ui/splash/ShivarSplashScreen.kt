package com.shivar.krishimitra.ui.splash

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.components.ShivarLogoMark
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/**
 * Choreographed cold-start launch sequence (~1.15s) grounded in Shivar's identity:
 *  1) Terraced soil furrows sweep across
 *  2) Botanical twin sprout leaves unfurl upward
 *  3) Warm golden harvest sun rises with soft dawn halo
 *  4) Shivar / शिवार wordmark & location tagline settle cleanly
 *
 * Strictly obeys /animate rules: strong ease-out, GPU graphicsLayer transforms,
 * never scale(0), and reduced-motion support.
 */
@Composable
fun ShivarSplashScreen(
    lang: AppLanguage,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val view = LocalView.current

    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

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

    val markAlpha = remember { Animatable(0.92f) }
    val markScale = remember { Animatable(if (reducedMotion) 1f else 0.94f) }
    val furrowProgress = remember { Animatable(if (reducedMotion) 1f else 0.25f) }
    val sproutProgress = remember { Animatable(if (reducedMotion) 1f else 0.15f) }
    val sunProgress = remember { Animatable(if (reducedMotion) 1f else 0.1f) }
    val wordAlpha = remember { Animatable(if (reducedMotion) 1f else 0.35f) }
    val wordOffsetPx = remember { Animatable(if (reducedMotion) 0f else with(density) { 10.dp.toPx() }) }
    val footerAlpha = remember { Animatable(if (reducedMotion) 1f else 0.35f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            launch { markAlpha.animateTo(1f, tween(180, easing = EaseOutStrong)) }
            delay(520)
            onFinished()
        } else {
            // 1) Emblem settles + soil furrows sweep cleanly from frame 0
            launch { markAlpha.animateTo(1f, tween(220, easing = EaseOutStrong)) }
            launch { markScale.animateTo(1f, tween(320, easing = EaseOutStrong)) }
            launch { furrowProgress.animateTo(1f, tween(360, easing = EaseOutStrong)) }

            // 2) Twin sprout leaves unfurl upward
            delay(140)
            launch { sproutProgress.animateTo(1f, tween(380, easing = EaseOutStrong)) }

            // 3) Golden harvest sun rises behind crown
            delay(180)
            launch { sunProgress.animateTo(1f, tween(360, easing = EaseOutStrong)) }

            // 4) Wordmark & subtitle settle sharply
            delay(120)
            launch { wordAlpha.animateTo(1f, tween(260, easing = EaseOutStrong)) }
            launch { wordOffsetPx.animateTo(0f, tween(280, easing = EaseOutStrong)) }
            launch { footerAlpha.animateTo(1f, tween(260, easing = EaseOutStrong)) }

            delay(620)
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1B12)),
        contentAlignment = Alignment.Center,
    ) {
        // Soft dawn horizon backdrop behind the emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF08160F),
                        0.46f to Color(0xFF10301E),
                        0.72f to Color(0xFF153E26),
                        1.0f to Color(0xFF08160F),
                    ),
                ),
            )

            // Warm sunrise glow rising with sunProgress
            val glowAlpha = 0.08f + 0.16f * sunProgress.value
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF59E0B).copy(alpha = glowAlpha),
                        Color(0xFF4ADE80).copy(alpha = 0.09f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.50f, h * 0.44f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.50f, h * 0.44f),
            )

            // Subtle sweeping field contours along bottom edge
            val hill = Path().apply {
                moveTo(0f, h * 0.79f)
                cubicTo(w * 0.30f, h * 0.73f, w * 0.68f, h * 0.85f, w, h * 0.77f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill, color = Color(0xFF0E291A).copy(alpha = 0.88f))

            val contour = Path().apply {
                moveTo(0f, h * 0.79f)
                cubicTo(w * 0.30f, h * 0.73f, w * 0.68f, h * 0.85f, w, h * 0.77f)
            }
            drawPath(
                contour,
                color = Color(0xFFFCD34D).copy(alpha = 0.16f * furrowProgress.value),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            // Soft outer halo cradling the Dawn Sprout emblem
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = markAlpha.value
                        scaleX = markScale.value
                        scaleY = markScale.value
                    }
                    .size(124.dp)
                    .clip(RoundedCornerShape(36.dp))
                    .background(Color.White.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center,
            ) {
                ShivarLogoMark(
                    sizeDp = 104,
                    furrowProgress = furrowProgress.value,
                    sproutProgress = sproutProgress.value,
                    sunProgress = sunProgress.value,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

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
                    color = Color.White,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    letterSpacing = if (lang == AppLanguage.EN) (-0.8).sp else 0.sp,
                )
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "कृषी मित्र · तुमचा शेती साथीदार"
                        AppLanguage.HI -> "कृषि मित्र · आपका खेती साथी"
                        AppLanguage.EN -> "KrishiMitra · Farm Companion"
                    },
                    color = Color(0xFF86EFAC).copy(alpha = 0.88f),
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                )
            }
        }

        Text(
            text = when (lang) {
                AppLanguage.MR -> "वाडे · चाळीसगाव · जळगाव"
                AppLanguage.HI -> "वाडे · चालीसगांव · जलगांव"
                AppLanguage.EN -> "Wade · Chalisgaon · Jalgaon"
            },
            color = Color.White.copy(alpha = 0.56f),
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
