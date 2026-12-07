package com.quantbit.desktop

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.singleWindowApplication
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.tagline
import org.jetbrains.compose.resources.stringResource

fun main() = singleWindowApplication(title = DesktopCopy.appName) {
    PrismSurface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.align(Alignment.Center)) {
            PrismBrand()
            Text(
                text = stringResource(Res.string.tagline),
                style = PrismTypography.meta,
                color = PrismPalette.Ink50,
            )
        }
    }
}
