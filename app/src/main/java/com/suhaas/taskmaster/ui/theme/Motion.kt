package com.suhaas.taskmaster.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

object TaskMasterMotion {
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    const val DurationFast = 180
    const val DurationMedium = 280
    const val DurationSlow = 380

    val SnappySpringFloat = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMedium
    )

    val BouncySpringFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val GentleSpringFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val ItemPlacementSpring = spring<IntOffset>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> emphasizedTween(durationMillis: Int = DurationMedium): TweenSpec<T> =
        tween(durationMillis = durationMillis, easing = EmphasizedEasing)
}
