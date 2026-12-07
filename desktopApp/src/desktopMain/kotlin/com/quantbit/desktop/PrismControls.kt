package com.quantbit.desktop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.motion_off
import com.quantbit.desktop.generated.resources.motion_on
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrismButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accessibleLabel: String = label,
    enabled: Boolean = true,
    accent: Color = PrismPalette.Handshake,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val reducedMotion = LocalPrismReducedMotion.current
    val progress by animateFloatAsState(
        targetValue = if (enabled && (focused || hovered)) 1f else 0f,
        animationSpec = prismBracketSpec(reducedMotion),
    )
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .border(
                width = 1.dp,
                color = if (focused) PrismPalette.Ink50 else PrismPalette.Ink18,
                shape = RoundedCornerShape(PrismShape.Corner),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClickLabel = accessibleLabel,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = accessibleLabel
                if (!enabled) disabled()
            }
            .prismBrackets(progress, accent)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = PrismTypography.meta,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) PrismPalette.Ink100 else PrismPalette.Ink50,
        )
    }
}

@Composable
fun PrismToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val state = stringResource(if (checked) Res.string.motion_on else Res.string.motion_off)
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .border(1.dp, if (focused) PrismPalette.Ink50 else PrismPalette.Ground)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = state
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = PrismTypography.meta, color = PrismPalette.Ink62)
        Text(
            text = if (checked) " [×]" else " [ ]",
            style = PrismTypography.meta,
            color = if (checked) PrismPalette.Cipher else PrismPalette.Ink50,
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = PrismPalette.Ink50) {
    Text(
        text = text,
        modifier = modifier,
        style = PrismTypography.meta,
        letterSpacing = 1.5.sp,
        color = color,
    )
}

@Composable
fun SpectrumMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(8.dp)) {
        drawCircle(color = color, radius = 2.dp.toPx())
        drawCircle(color = color.copy(alpha = 0.25f), radius = 4.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(1f))
    }
}

private fun Modifier.prismBrackets(progress: Float, color: Color): Modifier = drawWithContent {
    drawContent()
    val inset = 1.dp.toPx() + (1f - progress) * 4.dp.toPx()
    val length = 7.dp.toPx()
    val stroke = 1.dp.toPx()
    val corners = listOf(
        Offset(inset, inset) to Offset(1f, 1f),
        Offset(size.width - inset, inset) to Offset(-1f, 1f),
        Offset(inset, size.height - inset) to Offset(1f, -1f),
        Offset(size.width - inset, size.height - inset) to Offset(-1f, -1f),
    )
    corners.forEach { (origin, direction) ->
        drawLine(color, origin, origin + Offset(length * direction.x, 0f), stroke)
        drawLine(color, origin, origin + Offset(0f, length * direction.y), stroke)
    }
}
