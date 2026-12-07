package com.quantbit.desktop

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

class PrismMotionTest {
    @Test
    fun `reduced motion uses final states instead of spatial transitions`() {
        assertSame(EnterTransition.None, prismLayerEnter(reducedMotion = true, index = 3))
        assertIs<SnapSpec<Float>>(prismBracketSpec(reducedMotion = true))
        assertIs<TweenSpec<Float>>(prismBracketSpec(reducedMotion = false))
    }
}
