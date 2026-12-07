package com.quantbit.desktop

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertTrue

class PrismContrastTest {
    @Test
    fun `readable ink meets normal text contrast on the Prism ground`() {
        listOf(PrismPalette.Ink100, PrismPalette.Ink62, PrismPalette.Ink50).forEach { ink ->
            val foreground = composite(ink, PrismPalette.Ground)
            val contrast = (luminance(foreground) + 0.05) / (luminance(PrismPalette.Ground) + 0.05)
            assertTrue(contrast >= 4.5, "Text contrast was $contrast")
        }
    }

    private fun composite(foreground: Color, background: Color): Color = Color(
        red = foreground.red * foreground.alpha + background.red * (1f - foreground.alpha),
        green = foreground.green * foreground.alpha + background.green * (1f - foreground.alpha),
        blue = foreground.blue * foreground.alpha + background.blue * (1f - foreground.alpha),
    )

    private fun luminance(color: Color): Double {
        val red = linear(color.red)
        val green = linear(color.green)
        val blue = linear(color.blue)
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }

    private fun linear(channel: Float): Double {
        val value = channel.toDouble()
        return if (value <= 0.04045) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
    }
}
