package com.quantbit.desktop.fixture

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import com.quantbit.desktop.DesktopConversationMode
import com.quantbit.desktop.LiveDesktopApp
import com.quantbit.desktop.identity.DpapiIdentityStore
import com.quantbit.desktop.relay.LocalRelayFixture
import java.nio.file.Path

fun main() {
    val fixture = LocalRelayFixture().apply { start() }
    val root = Path.of("build", "private-demo")
    val aliceStore = DpapiIdentityStore(root.resolve("alice/identity.bin"))
    val bobStore = DpapiIdentityStore(root.resolve("bob/identity.bin"))
    val alice = aliceStore.loadOrCreate()
    val bob = bobStore.loadOrCreate()
    try {
        application {
            val aOpen = remember { mutableStateOf(true) }
            val bOpen = remember { mutableStateOf(true) }
            Window(
                visible = aOpen.value,
                onCloseRequest = { aOpen.value = false },
                title = "QUANTBIT / A",
                state = WindowState(size = DpSize(1280.dp, 820.dp), position = WindowPosition(0.dp, 60.dp)),
            ) {
                LiveDesktopApp(
                    endpoint = fixture.endpoint,
                    initialMode = DesktopConversationMode.PRIVATE,
                    initialPeer = bob.publicKeyHex,
                    initialPrivateMessage = "Synthetic private hello from A",
                    identityStore = aliceStore,
                )
            }
            Window(
                visible = bOpen.value,
                onCloseRequest = { bOpen.value = false },
                title = "QUANTBIT / B",
                state = WindowState(size = DpSize(760.dp, 650.dp), position = WindowPosition(960.dp, 60.dp)),
            ) {
                LiveDesktopApp(
                    endpoint = fixture.endpoint,
                    initialMode = DesktopConversationMode.PRIVATE,
                    initialPeer = alice.publicKeyHex,
                    identityStore = bobStore,
                )
            }
        }
    } finally {
        fixture.close()
        root.toFile().deleteRecursively()
    }
}
