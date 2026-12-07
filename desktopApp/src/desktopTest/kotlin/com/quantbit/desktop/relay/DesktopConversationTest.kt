package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.protocol.DesktopDeliveryStatus
import com.quantbit.desktop.protocol.DesktopTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopConversationTest {
    private lateinit var fixture: LocalRelayFixture
    private lateinit var alice: DesktopConversation
    private lateinit var bob: DesktopConversation

    @BeforeTest
    fun startConversations() {
        fixture = LocalRelayFixture().apply { start() }
        alice = conversation("desktop-fixture-alice-v1")
        bob = conversation("desktop-fixture-bob-v1")
        kotlinx.coroutines.runBlocking {
            assertTrue(alice.connect())
            assertTrue(bob.connect())
        }
    }

    @AfterTest
    fun closeConversations() {
        alice.close()
        bob.close()
        fixture.close()
    }

    @Test
    fun `relay acceptance clears only the accepted draft and does not claim delivery`() = runTest {
        val outgoingId: String
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                alice.updateDraft("Synthetic message A")
                assertTrue(alice.send())
                outgoingId = alice.state.value.messages.single().id
                val incoming = bob.state.first { it.messages.isNotEmpty() }.messages.single()
                assertFalse(incoming.outgoing)
                assertNull(incoming.deliveryStatus)
                assertEquals(DesktopTransport.UNKNOWN, bob.routeFor(incoming.id).transport)
            }
        }
        val outgoing = alice.state.value.messages.single()
        assertIs<DesktopDeliveryStatus.Sent>(outgoing.deliveryStatus)
        assertEquals(DesktopTransport.NOSTR, alice.routeFor(outgoingId).transport)
        assertEquals("", alice.state.value.drafts.getValue("s"))
    }

    @Test
    fun `a blank draft is retained and never reaches the relay`() = runTest {
        alice.updateDraft("   ")
        assertFalse(alice.send())
        assertEquals("   ", alice.state.value.drafts.getValue("s"))
        assertTrue(alice.state.value.messages.isEmpty())
        assertEquals(0, fixture.eventCount)
    }

    @Test
    fun `route metadata is bounded to 256 ids`() = runTest {
        val firstId: String
        withContext(Dispatchers.Default) {
            withTimeout(15_000) {
                alice.updateDraft("First synthetic route")
                alice.send()
                firstId = alice.state.value.messages.single().id
                repeat(259) { index ->
                    alice.updateDraft("Synthetic route $index")
                    assertTrue(alice.send())
                }
            }
        }
        assertEquals(256, alice.routeCount)
        assertEquals(DesktopTransport.UNKNOWN, alice.routeFor(firstId).transport)
        val lastId = alice.state.value.messages.last().id
        assertEquals(DesktopTransport.NOSTR, alice.routeFor(lastId).transport)
    }

    @Test
    fun `typing during a delayed acknowledgement preserves the next draft`() = runTest {
        val delayed = LocalRelayFixture(holdAcknowledgements = true).apply { start() }
        val conversation = DesktopConversation(
            endpoint = delayed.endpoint,
            identity = NostrIdentity.fromSeed("desktop-fixture-draft-v1"),
        )
        try {
            withContext(Dispatchers.Default) {
                withTimeout(5_000) {
                    assertTrue(conversation.connect())
                    conversation.updateDraft("First synthetic draft")
                    val send = async { conversation.send() }
                    assertTrue(delayed.awaitEvent())
                    assertEquals("First synthetic draft", conversation.state.value.drafts.getValue("s"))
                    assertIs<DesktopDeliveryStatus.Sending>(
                        conversation.state.value.messages.single().deliveryStatus,
                    )
                    conversation.updateDraft("Second synthetic draft")
                    delayed.releaseAcknowledgement()
                    assertTrue(send.await())
                }
            }
            assertEquals("Second synthetic draft", conversation.state.value.drafts.getValue("s"))
        } finally {
            conversation.close()
            delayed.close()
        }
    }

    @Test
    fun `relay rejection preserves the draft and records failure`() = runTest {
        val rejecting = LocalRelayFixture(acceptEvents = false).apply { start() }
        val conversation = DesktopConversation(
            endpoint = rejecting.endpoint,
            identity = NostrIdentity.fromSeed("desktop-fixture-rejected-v1"),
        )
        try {
            withContext(Dispatchers.Default) {
                withTimeout(5_000) {
                    assertTrue(conversation.connect())
                    conversation.updateDraft("Rejected synthetic draft")
                    assertFalse(conversation.send())
                }
            }
            val message = conversation.state.value.messages.single()
            assertEquals("Rejected synthetic draft", conversation.state.value.drafts.getValue("s"))
            assertEquals(
                DesktopDeliveryStatus.Failed(RelayFailure.REJECTED.name),
                message.deliveryStatus,
            )
            assertEquals(DesktopTransport.UNKNOWN, conversation.routeFor(message.id).transport)
        } finally {
            conversation.close()
            rejecting.close()
        }
    }

    private fun conversation(seed: String) = DesktopConversation(
        endpoint = fixture.endpoint,
        identity = NostrIdentity.fromSeed(seed),
        clock = { 1_700_000_000_000 },
    )
}
