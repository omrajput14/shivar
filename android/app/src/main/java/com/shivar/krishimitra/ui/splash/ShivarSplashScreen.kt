package com.shivar.krishimitra.ui.splash

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.core.view.WindowCompat
import com.shivar.krishimitra.R
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.components.ShivarLogoMark
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Wise-inspired cold-start launch splash with vertical capsule portal reveal:
 *  - Stage 1 (0–240ms): Bare #163300 monochrome Shivar mark centered on #9FE870 Bright Leaf Green
 *  - Stage 2 (240–720ms): Rising botanical painterly capsule portal crowns upward
 *    with a #9FE870 circular arrow badge, then expands full-bleed into Onboarding / Home
 *  - Reduced motion: crisp static mark hold (260ms) -> opacity fade
 */
@Composable
fun ShivarSplashScreen(
    lang: AppLanguage,
    onFinished: () -> Unit,
) {
    val view = LocalView.current
    val reducedMotion = rememberReducedMotion()

    // Crisp dark status bar icons over Bright Leaf Green #9FE870
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prev = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = true
        onDispose {
            if (prev != null) {
                controller.isAppearanceLightStatusBars = prev
            }
        }
    }

    val lockProgress = remember { Animatable(if (reducedMotion) 1f else 0.35f) }
    val portalRise = remember { Animatable(0f) }
    val portalExpand = remember { Animatable(0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            delay(260)
            onFinished()
        } else {
            // Stage 1: Crisp bare monochrome mark snaps into lock
            launch { lockProgress.animateTo(1f, tween(220, easing = ShivarMotion.EaseOut)) }
            delay(240)
            // Stage 2: Vertical painterly capsule portal rises upward from bottom edge
            portalRise.animateTo(1f, tween(260, easing = ShivarMotion.EaseOut))
            // Smooth full-bleed portal expansion
            portalExpand.animateTo(1f, tween(220, easing = ShivarMotion.EaseOut))
            onFinished()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF9FE870)),
        contentAlignment = Alignment.Center,
    ) {
        val fullW = maxWidth
        val fullH = maxHeight

        // Stage 1: Bare Forest Green monochrome glyph (zero box, zero clutter)
        ShivarLogoMark(
            sizeDp = 78,
            showContainer = false,
            inkColor = Color(0xFF163300),
            lockProgress = lockProgress.value,
            modifier = Modifier.graphicsLayer {
                alpha = (1f - portalExpand.value * 1.4f).coerceIn(0f, 1f)
            },
        )

        // Stage 2: Rising vertical capsule portal wipe
        if (!reducedMotion && (portalRise.value > 0f || portalExpand.value > 0f)) {
            val rise = portalRise.value
            val exp = portalExpand.value

            val capsuleW = lerp(112.dp, fullW, exp)
            val capsuleH = lerp(fullH * 0.68f * rise.coerceAtLeast(0.18f), fullH, exp)
            val corner = lerp(58.dp, 0.dp, exp)
            val shadowOffsetY = lerp((-54).dp, 0.dp, exp)

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = capsuleW, height = capsuleH),
                contentAlignment = Alignment.BottomCenter,
            ) {
                // Deep Forest shadow capsule trailing cleanly behind the portal crown
                if (exp < 0.85f) {
                    Box(
                        modifier = Modifier
                            .offset(y = shadowOffsetY)
                            .width(capsuleW)
                            .height(capsuleH)
                            .clip(RoundedCornerShape(topStart = corner, topEnd = corner))
                            .background(Color(0xFF163300))
                            .graphicsLayer { alpha = (1f - exp * 1.2f).coerceIn(0f, 1f) },
                    )
                }

                // Painterly botanical gouache texture inside the rising pill
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = corner, topEnd = corner)),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.portal_botanical_texture),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Crown circular Bright Leaf Green arrow badge (matching Wise screen 2–3)
                    if (exp < 0.9f) {
                        Box(
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .size(88.dp)
                                .graphicsLayer {
                                    val badgeScale = (1f - exp * 0.25f).coerceAtLeast(0.75f)
                                    scaleX = badgeScale
                                    scaleY = badgeScale
                                    alpha = (1f - exp * 1.8f).coerceIn(0f, 1f)
                                }
                                .clip(CircleShape)
                                .background(Color(0xFF9FE870)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = Color(0xFF163300),
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
