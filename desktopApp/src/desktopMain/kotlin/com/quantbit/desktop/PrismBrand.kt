package com.quantbit.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.app_name
import com.quantbit.desktop.generated.resources.quantbit_mark
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrismBrand(modifier: Modifier = Modifier, iconSize: Dp = 32.dp) {
    val appName = stringResource(Res.string.app_name)
    Row(
        modifier = modifier.semantics { contentDescription = appName },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(Res.drawable.quantbit_mark),
            contentDescription = null,
            modifier = Modifier.size(width = iconSize * 0.787f, height = iconSize),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = appName,
            style = PrismTypography.display.copy(letterSpacing = 1.32.sp),
            color = PrismPalette.Ink100,
        )
    }
}
