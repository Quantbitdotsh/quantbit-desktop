package com.quantbit.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

@Composable
fun PrismSurface(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier.background(PrismPalette.Ground)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pitch = 10.dp.toPx()
            var x = pitch
            while (x < size.width) {
                drawLine(PrismPalette.Hairline, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += pitch
            }
            var y = pitch
            while (y < size.height) {
                drawLine(PrismPalette.Hairline, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += pitch
            }
        }
        content()
    }
}
