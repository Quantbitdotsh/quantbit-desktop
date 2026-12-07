package com.quantbit.desktop.fixture

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.main
import com.quantbit.desktop.relay.DesktopRelayClient
import com.quantbit.desktop.relay.LocalRelayFixture
import kotlinx.coroutines.runBlocking

fun main() {
    val fixture = LocalRelayFixture().apply { start() }
    val peer = DesktopRelayClient(
        endpoint = fixture.endpoint,
        identity = NostrIdentity.fromSeed("desktop-ui-fixture-peer-v1"),
    )
    try {
        runBlocking { peer.connect() }
        System.setProperty("quantbit.relay", fixture.endpoint)
        main(
            onRelayReady = {
                peer.publish("Synthetic fixture message received through the local relay.")
            },
            windowSize = if (System.getProperty("quantbit.demo.compact") == "true") {
                DpSize(860.dp, 700.dp)
            } else {
                DpSize(1280.dp, 820.dp)
            },
        )
    } finally {
        peer.close()
        fixture.close()
    }
}
