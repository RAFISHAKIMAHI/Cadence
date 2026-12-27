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

const val TRANSITION_DURATION = 280
private const val POP_TRANSITION_DURATION = 260

fun enterTransition() = slideInHorizontally(
    animationSpec = tween(TRANSITION_DURATION, easing = OtoStandardEasing),
    initialOffsetX = { (it * 0.14f).toInt() }
) + fadeIn(
    animationSpec = tween(TRANSITION_DURATION, easing = OtoStandardEasing)
)

fun exitTransition() = slideOutHorizontally(
    animationSpec = tween(TRANSITION_DURATION, easing = OtoStandardEasing),
    targetOffsetX = { -(it * 0.06f).toInt() }
) + fadeOut(
    animationSpec = tween(TRANSITION_DURATION, easing = OtoStandardEasing)
)

fun popEnterTransition() = slideInHorizontally(
    animationSpec = tween(POP_TRANSITION_DURATION, easing = OtoStandardEasing),
    initialOffsetX = { -(it * 0.06f).toInt() }
) + fadeIn(
    animationSpec = tween(POP_TRANSITION_DURATION, easing = OtoStandardEasing)
)

fun popExitTransition() = slideOutHorizontally(
    animationSpec = tween(POP_TRANSITION_DURATION, easing = OtoStandardEasing),
    targetOffsetX = { (it * 0.14f).toInt() }
) + fadeOut(
    animationSpec = tween(POP_TRANSITION_DURATION, easing = OtoStandardEasing)
)
