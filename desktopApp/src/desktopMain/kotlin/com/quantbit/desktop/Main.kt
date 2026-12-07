package com.quantbit.desktop

import androidx.compose.runtime.SideEffect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.singleWindowApplication
import java.awt.Dimension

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
    SideEffect { window.minimumSize = Dimension(800, 600) }
    LiveDesktopApp(
        endpoint = System.getProperty("quantbit.relay") ?: "ws://127.0.0.1:7070/",
        onRelayReady = onRelayReady,
    )
}
