package com.lostf1sh.pixelplayeross.presentation.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

private val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

private val ExpressiveSlideSpring = spring<IntOffset>(
    dampingRatio = 0.80f,
    stiffness = 340f
)
private val ExpressiveScaleSpring = spring<Float>(
    dampingRatio = 0.82f,
    stiffness = 360f
)

const val TRANSITION_DURATION = 280

fun enterTransition() = slideInHorizontally(
    animationSpec = ExpressiveSlideSpring,
    initialOffsetX = { (it * 0.12f).toInt() }
) + scaleIn(
    initialScale = 0.96f,
    animationSpec = ExpressiveScaleSpring
) + fadeIn(
    animationSpec = tween(220, easing = EmphasizedDecelerateEasing)
)

fun exitTransition() = slideOutHorizontally(
    animationSpec = tween(260, easing = EmphasizedDecelerateEasing),
    targetOffsetX = { -(it * 0.05f).toInt() }
) + scaleOut(
    targetScale = 0.975f,
    animationSpec = tween(260, easing = EmphasizedDecelerateEasing)
) + fadeOut(
    animationSpec = tween(160, easing = EmphasizedAccelerateEasing)
)

fun popEnterTransition() = slideInHorizontally(
    animationSpec = ExpressiveSlideSpring,
    initialOffsetX = { -(it * 0.06f).toInt() }
) + scaleIn(
    initialScale = 0.97f,
    animationSpec = ExpressiveScaleSpring
) + fadeIn(
    animationSpec = tween(210, easing = EmphasizedDecelerateEasing)
)

fun popExitTransition() = slideOutHorizontally(
    animationSpec = tween(240, easing = EmphasizedAccelerateEasing),
    targetOffsetX = { (it * 0.12f).toInt() }
) + scaleOut(
    targetScale = 0.96f,
    animationSpec = tween(240, easing = EmphasizedAccelerateEasing)
) + fadeOut(
    animationSpec = tween(170, easing = EmphasizedAccelerateEasing)
)
