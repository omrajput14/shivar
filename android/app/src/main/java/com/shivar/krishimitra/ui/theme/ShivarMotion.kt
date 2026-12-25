package com.shivar.krishimitra.ui.theme

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

/**
 * Shared motion tokens and helpers aligned with Shivar's motion language
 * (`better-motion` principles: exact press scale, shorter exits than enters,
 * zero-bounce springs, GPU-only transforms, and reduced-motion gating).
 */
object ShivarMotion {
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    const val PressScale = 0.96f
    const val PressDurationMs = 150
    const val FastMs = 150
    const val MediumMs = 220
    const val RouteEnterMs = 240
    const val ExitMs = 150
    const val TabSwapMs = 110

    val NoBounceSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )
}

@Composable
fun rememberReducedMotion(): Boolean {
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

/**
 * GPU-only press scale feedback (`0.96f`, `150ms`, `EaseOut`).
 * Disabled controls never scale, and reduced motion omits scale cleanly.
 */
fun Modifier.shivarPressScale(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource,
    pressedScale: Float = ShivarMotion.PressScale,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = rememberReducedMotion()
    val target = if (enabled && isPressed && !reducedMotion) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(
            durationMillis = ShivarMotion.PressDurationMs,
            easing = ShivarMotion.EaseOut,
        ),
        label = "shivarPressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Cross-fade contextual icon swaps (e.g. speak/stop) using exact 0.25 -> 1 scale
 * and opacity transition, collapsing to opacity-only under reduced motion.
 */
@Composable
fun <T> AnimatedStateIcon(
    targetState: T,
    modifier: Modifier = Modifier,
    label: String = "animatedStateIcon",
    content: @Composable (T) -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(ShivarMotion.FastMs, easing = ShivarMotion.EaseOut)) togetherWith
                    fadeOut(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut))
            } else {
                (fadeIn(tween(240, easing = ShivarMotion.EaseOut)) +
                    scaleIn(
                        tween(240, easing = ShivarMotion.EaseOut),
                        initialScale = 0.25f,
                    )) togetherWith
                    (fadeOut(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut)) +
                        scaleOut(
                            tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut),
                            targetScale = 0.25f,
                        ))
            }
        },
        label = label,
    ) { state ->
        content(state)
    }
}
