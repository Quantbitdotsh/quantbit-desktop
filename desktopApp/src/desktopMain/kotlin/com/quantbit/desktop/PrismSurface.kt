package com.quantbit.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.dp

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun PrismSurface(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val reducedMotion = LocalPrismReducedMotion.current
    var pointer by remember { mutableStateOf<Offset?>(null) }
    androidx.compose.runtime.LaunchedEffect(reducedMotion) {
        if (reducedMotion) pointer = null
    }
    val pointerModifier = if (reducedMotion) {
        Modifier
    } else {
        Modifier
            .onPointerEvent(PointerEventType.Move) { pointer = it.changes.first().position }
            .onPointerEvent(PointerEventType.Exit) { pointer = null }
    }
    Box(modifier = modifier.background(PrismPalette.Ground)) {
        Canvas(modifier = Modifier.fillMaxSize().then(pointerModifier)) {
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
            pointer?.let { position ->
                val hue = PrismPalette.Spectrum[
                    ((position.x / size.width).coerceIn(0f, 0.999f) * PrismPalette.Spectrum.size).toInt(),
                ]
                val left = (position.x / pitch).toInt() * pitch
                val top = (position.y / pitch).toInt() * pitch
                drawRect(
                    color = hue,
                    topLeft = Offset(left + 1f, top + 1f),
                    size = Size(pitch - 2f, pitch - 2f),
                    style = Stroke(width = 0.8f),
                )
            }
        }
        content()
    }
}
