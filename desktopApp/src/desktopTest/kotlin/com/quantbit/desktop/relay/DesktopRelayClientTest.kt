package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrIdentity
import com.bitchat.android.nostr.NostrKind
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DesktopRelayClientTest {
    private lateinit var fixture: LocalRelayFixture
    private lateinit var alice: DesktopRelayClient
    private lateinit var bob: DesktopRelayClient
    private val aliceEvents = mutableListOf<NostrEvent>()
    private val bobEvents = mutableListOf<NostrEvent>()
    private val receivedByAlice = CompletableDeferred<NostrEvent>()
    private val receivedByBob = CompletableDeferred<NostrEvent>()

    @BeforeTest
    fun startRelay() {
        fixture = LocalRelayFixture().apply { start() }
        alice = client("desktop-fixture-alice-v1", aliceEvents, receivedByAlice)
        bob = client("desktop-fixture-bob-v1", bobEvents, receivedByBob)
        runBlocking {
            alice.connect()
            bob.connect()
        }
    }

    @AfterTest
    fun closeRelay() {
        alice.close()
        bob.close()
        fixture.close()
    }

    @Test
    fun `two clients exchange signed public messages in both directions`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                alice.publish("Synthetic message from A")
                val first = receivedByBob.await()
                assertEquals("Synthetic message from A", first.content)
                assertEquals(NostrKind.EPHEMERAL_EVENT, first.kind)
                assertTrue(first.isValid(), "Synthetic event failed verification: $first")

                bob.publish("Synthetic reply from B")
                assertEquals("Synthetic reply from B", receivedByAlice.await().content)
            }
        }
        assertEquals(listOf("Synthetic reply from B"), aliceEvents.map { it.content })
        assertEquals(listOf("Synthetic message from A"), bobEvents.map { it.content })
    }

    @Test
    fun `replayed event is delivered only once`() {
        val peer = NostrIdentity.fromSeed("desktop-fixture-peer-v1")
        val event = peer.signEvent(
            NostrEvent(
                pubkey = peer.publicKeyHex,
                createdAt = 1_700_000_000,
                kind = NostrKind.EPHEMERAL_EVENT,
                tags = listOf(listOf("g", "s")),
                content = "One synthetic message",
            ),
        )
        val envelope = com.google.gson.JsonArray().apply {
            add("EVENT")
            add("local")
            add(com.google.gson.JsonParser.parseString(event.toJsonString()))
        }.toString()

        alice.receive(envelope)
        alice.receive(envelope)

        assertEquals(1, aliceEvents.size)
        assertEquals(event.id, aliceEvents.single().id)
    }

    @Test
    fun `non-loopback relay endpoints are rejected`() {
        assertFailsWith<IllegalArgumentException> {
            DesktopRelayClient(
                endpoint = "wss://relay.invalid",
                identity = NostrIdentity.fromSeed("desktop-fixture-no-network-v1"),
            )
        }
    }

    private fun client(
        seed: String,
        events: MutableList<NostrEvent>,
        firstEvent: CompletableDeferred<NostrEvent>,
    ) = DesktopRelayClient(
        endpoint = fixture.endpoint,
        identity = NostrIdentity.fromSeed(seed),
        onEvent = {
            synchronized(events) { events.add(it) }
            firstEvent.complete(it)
        },
        clock = { 1_700_000_000_000 },
    )
}
