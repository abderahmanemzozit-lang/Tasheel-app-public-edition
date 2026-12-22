package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object TasheelSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val sectionGap = 24.dp
    val screenPadding = 20.dp
    val floatingPillBottomPadding = 16.dp
    val floatingPillContentClearance = 108.dp
}

object TasheelRadius {
    val control = 12.dp
    val compact = 12.dp
    val button = 16.dp
    val standard = 20.dp
    val card = 20.dp
    val large = 26.dp
    val panel = 28.dp
    val pill = 999.dp
}

val TasheelShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(TasheelRadius.control),
    medium = RoundedCornerShape(TasheelRadius.card),
    large = RoundedCornerShape(TasheelRadius.large),
    extraLarge = RoundedCornerShape(TasheelRadius.panel),
)

/**
 * Refined motion timing system inspired by fluid native interactions.
 * Respects reduced-motion accessibility setting across every transition.
 */
object TasheelMotion {
    const val MICRO_DURATION_MS = 150
    const val SHORT_DURATION_MS = 180
    const val STANDARD_DURATION_MS = 240
    const val MODAL_DURATION_MS = 300
    const val SCREEN_DURATION_MS = 320

    val EaseOutQuint = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    fun <T> microSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else MICRO_DURATION_MS, easing = EaseOutQuint)

    fun <T> shortSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else SHORT_DURATION_MS, easing = EaseOutQuint)

    fun <T> standardSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else STANDARD_DURATION_MS, easing = EaseOutQuint)

    fun <T> modalSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else MODAL_DURATION_MS, easing = EaseOutQuint)

    fun <T> screenSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else SCREEN_DURATION_MS, easing = EaseOutQuint)

    fun <T> gentleSpring(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) tween(0) else spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
}
