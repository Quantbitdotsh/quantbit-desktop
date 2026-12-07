package com.quantbit.desktop.protocol

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrIdentity
import com.bitchat.android.nostr.NostrKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Nip17Test {
    private val alice = NostrIdentity.fromSeed("private-alice-v1")
    private val bob = NostrIdentity.fromSeed("private-bob-v1")
    private val wrapper = NostrIdentity.fromSeed("private-wrapper-v1")
    private val jitter: (Long) -> Int = { (it - 300).toInt() }

    @Test
    fun `private wrap decrypts to the intended sender and recipient`() {
        val event = Nip17.wrap(
            sender = alice,
            recipientPublicKeyHex = bob.publicKeyHex,
            content = "Synthetic private message",
            createdAt = 1_700_000_000,
            wrapperIdentity = wrapper,
            timeJitter = jitter,
        )

        assertEquals(NostrKind.GIFT_WRAP, event.kind)
        assertNotEquals(alice.publicKeyHex, event.pubkey)
        assertTrue(event.isValid())
        assertFalse(event.content.contains("Synthetic private message"))

        val rumor = Nip17.unwrap(event, bob, alice.publicKeyHex)
        assertEquals(NostrKind.DIRECT_MESSAGE, rumor.kind)
        assertEquals("Synthetic private message", rumor.content)
        assertNull(rumor.sig)
        assertEquals(rumor.id, rumor.computeEventIdHex())
        assertTrue(rumor.tags.any { it[0] == "p" && it[1] == alice.publicKeyHex })
        assertTrue(rumor.tags.any { it[0] == "p" && it[1] == bob.publicKeyHex })
    }

    @Test
    fun `tampering and wrong recipients are rejected before decryption`() {
        val event = Nip17.wrap(alice, bob.publicKeyHex, "Authenticated fixture", wrapperIdentity = wrapper, timeJitter = jitter)
        val other = NostrIdentity.fromSeed("private-other-v1")

        assertFailsWith<IllegalArgumentException> { Nip17.unwrap(event, other, alice.publicKeyHex) }
        assertFailsWith<IllegalArgumentException> {
            Nip17.unwrap(event.copy(content = event.content.dropLast(4) + "AAAA"), bob, alice.publicKeyHex)
        }
    }

    @Test
    fun `rumor and seal author mismatch is rejected`() {
        val other = NostrIdentity.fromSeed("private-impersonator-v1")
        val rumor = NostrEvent(
            pubkey = other.publicKeyHex,
            createdAt = 1_700_000_000,
            kind = NostrKind.DIRECT_MESSAGE,
            tags = listOf(listOf("p", bob.publicKeyHex), listOf("p", alice.publicKeyHex)),
            content = "Forged sender fixture",
        ).let { it.copy(id = it.computeEventIdHex(), sig = null) }

        assertFailsWith<IllegalArgumentException> {
            Nip17.wrapRumor(alice, rumor, bob.publicKeyHex, wrapper, jitter)
        }
    }

    @Test
    fun `recipient and sender each receive independently wrapped copies`() {
        val wrappers = listOf(
            NostrIdentity.fromSeed("private-wrapper-bob-v1"),
            NostrIdentity.fromSeed("private-wrapper-alice-v1"),
        )
        var index = 0
        val events = Nip17.wrapForRecipients(
            sender = alice,
            recipients = listOf(bob.publicKeyHex, alice.publicKeyHex),
            content = "Recoverable private fixture",
            wrapperFactory = { wrappers[index++] },
            timeJitter = jitter,
        )

        assertEquals(2, events.size)
        assertNotEquals(events[0].pubkey, events[1].pubkey)
        val delivered = Nip17.unwrap(events[0], bob, alice.publicKeyHex)
        val backup = Nip17.unwrap(events[1], alice, alice.publicKeyHex)
        assertEquals(delivered.id, backup.id)
        assertEquals("Recoverable private fixture", backup.content)
    }

    @Test
    fun `receipt payload retains its verified message reference`() {
        val messageId = "ab".repeat(32)
        val event = Nip17.wrap(
            sender = bob,
            recipientPublicKeyHex = alice.publicKeyHex,
            content = PrivatePayloadCodec.receiptContent(PrivateReceiptType.DELIVERED),
            wrapperIdentity = wrapper,
            timeJitter = jitter,
            additionalTags = PrivatePayloadCodec.receiptTags(messageId),
        )

        val payload = PrivatePayloadCodec.parse(Nip17.unwrap(event, alice, bob.publicKeyHex))
        assertEquals(PrivatePayload.Receipt(PrivateReceiptType.DELIVERED, messageId), payload)
        assertFailsWith<IllegalArgumentException> {
            PrivatePayloadCodec.parse(
                NostrEvent(
                    pubkey = bob.publicKeyHex,
                    createdAt = 1_700_000_000,
                    kind = NostrKind.DIRECT_MESSAGE,
                    tags = emptyList(),
                    content = PrivatePayloadCodec.receiptContent(PrivateReceiptType.READ),
                ),
            )
        }
    }
}
