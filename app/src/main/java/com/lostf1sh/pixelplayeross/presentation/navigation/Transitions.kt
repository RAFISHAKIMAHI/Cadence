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

private val OtoStandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val OtoAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

const val TRANSITION_DURATION = 250

fun enterTransition() = slideInHorizontally(
    animationSpec = tween(TRANSITION_DURATION, easing = OtoStandardEasing),
    initialOffsetX = { (it * 0.10f).toInt() }
) + scaleIn(
    initialScale = 0.965f,
    animationSpec = tween(TRANSITION_DURATION, easing = OtoStandardEasing)
) + fadeIn(
    animationSpec = tween(210, easing = OtoStandardEasing)
)

fun exitTransition() = slideOutHorizontally(
    animationSpec = tween(220, easing = OtoStandardEasing),
    targetOffsetX = { -(it * 0.04f).toInt() }
) + scaleOut(
    targetScale = 0.98f,
    animationSpec = tween(220, easing = OtoStandardEasing)
) + fadeOut(
    animationSpec = tween(160, easing = OtoAccelerateEasing)
)

fun popEnterTransition() = slideInHorizontally(
    animationSpec = tween(240, easing = OtoStandardEasing),
    initialOffsetX = { -(it * 0.06f).toInt() }
) + scaleIn(
    initialScale = 0.975f,
    animationSpec = tween(240, easing = OtoStandardEasing)
) + fadeIn(
    animationSpec = tween(200, easing = OtoStandardEasing)
)

fun popExitTransition() = slideOutHorizontally(
    animationSpec = tween(220, easing = OtoAccelerateEasing),
    targetOffsetX = { (it * 0.10f).toInt() }
) + scaleOut(
    targetScale = 0.965f,
    animationSpec = tween(220, easing = OtoAccelerateEasing)
) + fadeOut(
    animationSpec = tween(170, easing = OtoAccelerateEasing)
)
