package com.quantbit.desktop

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.runtime.compositionLocalOf

val LocalPrismReducedMotion = compositionLocalOf { false }
val PrismEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

fun prismBracketSpec(reducedMotion: Boolean) = if (reducedMotion) {
    snap()
} else {
    tween<Float>(180, easing = PrismEase)
}

fun prismLayerEnter(reducedMotion: Boolean, index: Int): EnterTransition = if (reducedMotion) {
    EnterTransition.None
} else {
    slideInHorizontally(
        initialOffsetX = { 24 },
        animationSpec = tween(700, delayMillis = index * 60, easing = PrismEase),
    ) + fadeIn(animationSpec = tween(700, delayMillis = index * 60, easing = PrismEase))
}
