package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrIdentity
import com.bitchat.android.nostr.NostrKind
import com.quantbit.desktop.protocol.Nip17
import com.quantbit.desktop.protocol.PrivatePayloadCodec
import com.quantbit.desktop.protocol.PrivateReceiptType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrivateConversationTest {
    private lateinit var fixture: LocalRelayFixture
    private lateinit var alice: PrivateConversation
    private lateinit var bob: PrivateConversation
    private val aliceIdentity = NostrIdentity.fromSeed("private-alice-v1")
    private val bobIdentity = NostrIdentity.fromSeed("private-bob-v1")
    private val jitter: (Long) -> Int = { (it - 300).toInt() }

    @BeforeTest
    fun start() {
        fixture = LocalRelayFixture().apply { start() }
        alice = conversation(aliceIdentity, bobIdentity.publicKeyHex)
        bob = conversation(bobIdentity, aliceIdentity.publicKeyHex)
        alice.updateDraft("Synthetic private exchange")
        runBlocking {
            assertTrue(alice.connect())
            assertTrue(bob.connect())
        }
    }

    @AfterTest
    fun cleanup() {
        alice.close()
        bob.close()
        fixture.close()
    }

    @Test
    fun `private exchange is encrypted and receipts come from the recipient`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                assertTrue(alice.send())
                bob.state.first { state -> state.messages.any { !it.outgoing } }
                alice.state.first { state -> state.messages.any { it.delivery == PrivateDeliveryStatus.DELIVERED } }
            }
        }
        val incoming = bob.state.value.messages.single { !it.outgoing }
        assertEquals("Synthetic private exchange", incoming.content)

        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                assertTrue(bob.markRead(incoming.id))
                alice.state.first { state -> state.messages.any { it.delivery == PrivateDeliveryStatus.READ } }
            }
        }
        bob.updateDraft("Synthetic private reply")
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                assertTrue(bob.send())
                alice.state.first { state -> state.messages.any { !it.outgoing && it.content == "Synthetic private reply" } }
                bob.state.first { state -> state.messages.any { it.outgoing && it.delivery == PrivateDeliveryStatus.DELIVERED } }
            }
        }
        val outgoing = alice.state.value.messages.single { it.outgoing }
        assertEquals(PrivateDeliveryStatus.READ, outgoing.delivery)
        assertTrue(bob.state.value.messages.single { !it.outgoing && it.content == "Synthetic private exchange" }.localRead)
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                alice.state.first { it.outboxCount == 0 }
                bob.state.first { it.outboxCount == 0 }
            }
        }

        val wire = fixture.storedEvents.first { it.kind == NostrKind.GIFT_WRAP }
        assertFalse(wire.content.contains("Synthetic private exchange"))
        assertEquals("Synthetic private exchange", Nip17.unwrap(wire, bobIdentity, aliceIdentity.publicKeyHex).content)
    }

    @Test
    fun `outbox drains after a relay outage without duplicate delivery`() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                fixture.stop()
                alice.state.first { it.connection == DesktopConnection.DISCONNECTED }
                assertTrue(alice.send())
                assertEquals(1, alice.state.value.outboxCount)
                assertEquals(PrivateDeliveryStatus.OUTBOX, alice.state.value.messages.single().delivery)

                fixture.restart()
                assertTrue(alice.connect())
                assertTrue(bob.connect())
                bob.state.first { state -> state.messages.count { !it.outgoing } == 1 }
                alice.state.first { it.outboxCount == 0 }
            }
        }
        assertEquals(1, bob.state.value.messages.count { !it.outgoing })
        assertTrue(
            alice.state.value.messages.single().delivery.let {
                it == PrivateDeliveryStatus.RELAY_ACCEPTED || it == PrivateDeliveryStatus.DELIVERED
            },
        )
    }

    @Test
    fun `offline recipient gets stored gift wrap after reconnecting`() = runTest {
        bob.close()
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                assertTrue(alice.send())
                alice.state.first { state -> state.messages.any { it.delivery == PrivateDeliveryStatus.RELAY_ACCEPTED } }
                assertFalse(alice.state.value.messages.any { it.delivery == PrivateDeliveryStatus.DELIVERED })

                bob = conversation(bobIdentity, aliceIdentity.publicKeyHex)
                assertTrue(bob.connect())
                bob.state.first { state -> state.messages.any { !it.outgoing } }
                alice.state.first { state -> state.messages.any { it.delivery == PrivateDeliveryStatus.DELIVERED } }
            }
        }
        assertEquals(1, bob.state.value.messages.count { !it.outgoing })
    }

    @Test
    fun `receipt with an unknown reference cannot change delivery state`() = runTest {
        var before = PrivateDeliveryStatus.OUTBOX
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                assertTrue(alice.send())
                alice.state.first { state -> state.messages.any { it.delivery.rank >= PrivateDeliveryStatus.RELAY_ACCEPTED.rank } }
                before = alice.state.value.messages.single().delivery
                val forged = Nip17.wrap(
                    sender = bobIdentity,
                    recipientPublicKeyHex = aliceIdentity.publicKeyHex,
                    content = PrivatePayloadCodec.receiptContent(PrivateReceiptType.DELIVERED),
                    wrapperIdentity = NostrIdentity.fromSeed("receipt-wrapper-v1"),
                    timeJitter = jitter,
                    additionalTags = PrivatePayloadCodec.receiptTags("ff".repeat(32)),
                )
                alice.receive(forged)
            }
        }
        assertEquals(before, alice.state.value.messages.single().delivery)
        assertFalse(bob.markRead("unknown"))
    }

    @Test
    fun `invalid peer cannot start a private session`() {
        assertFailsWith<IllegalArgumentException> {
            PrivateConversation(fixture.endpoint, aliceIdentity, aliceIdentity.publicKeyHex)
        }
        assertEquals(0, fixture.eventCount)
    }

    private fun conversation(identity: NostrIdentity, peer: String) = PrivateConversation(
        endpoint = fixture.endpoint,
        identity = identity,
        peerPublicKey = peer,
        clock = { 1_700_000_000_000 },
        retryDelay = { 0 },
        timeJitter = jitter,
    )
}
