package com.quantbit.desktop

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.singleWindowApplication
import java.awt.Dimension
import javax.imageio.ImageIO

fun main(args: Array<String>) {
    main()
}

fun main(
    onRelayReady: suspend () -> Unit = {},
    windowSize: DpSize = DpSize(1280.dp, 820.dp),
) = singleWindowApplication(
    title = DesktopCopy.appName,
    state = WindowState(size = windowSize),
) {
    val icon = remember {
        ImageIO.read(requireNotNull(DesktopCopy::class.java.getResource("/icons/quantbit.png")))
    }
    SideEffect {
        window.minimumSize = Dimension(800, 600)
        window.iconImages = listOf(icon)
    }
    LiveDesktopApp(
        endpoint = System.getProperty("quantbit.relay") ?: "ws://127.0.0.1:7070/",
        onRelayReady = onRelayReady,
    )
}
