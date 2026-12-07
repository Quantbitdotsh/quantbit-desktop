package com.quantbit.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.app_name
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrismBrand(modifier: Modifier = Modifier, iconSize: Dp = 32.dp) {
    val appName = stringResource(Res.string.app_name)
    Row(
        modifier = modifier.semantics { contentDescription = appName },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            val path = Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height / 2f)
                close()
            }
            drawPath(path, PrismPalette.Ink100, style = Stroke(width = 1.dp.toPx()))
            drawLine(
                color = PrismPalette.Ink50,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.dp.toPx(),
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = appName,
            style = PrismTypography.display.copy(letterSpacing = 1.32.sp),
            color = PrismPalette.Ink100,
        )
    }
}
