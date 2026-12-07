package com.bitchat.android.nostr

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NostrIdentityTest {
    private val alice = NostrIdentity.fromSeed("desktop-fixture-alice-v1")
    private val bob = NostrIdentity.fromSeed("desktop-fixture-bob-v1")

    @Test
    fun `signed ephemeral event validates and tampering fails closed`() {
        val event = NostrEvent(
            pubkey = alice.publicKeyHex,
            createdAt = 1_700_000_000,
            kind = NostrKind.EPHEMERAL_EVENT,
            tags = listOf(listOf("g", "s")),
            content = "Synthetic fixture message",
        ).let(alice::signEvent)

        assertTrue(event.isValid())
        assertEquals(NostrKind.EPHEMERAL_EVENT, event.kind)
        assertFalse(event.copy(content = "Altered fixture message").isValid())
        assertFalse(event.copy(sig = "00".repeat(64)).isValid())
    }

    @Test
    fun `NIP-44 payload survives a desktop round trip`() {
        val ciphertext = NostrCrypto.encryptNIP44(
            "Synthetic private fixture",
            bob.publicKeyHex,
            alice.privateKeyHex,
        )

        assertEquals(
            "Synthetic private fixture",
            NostrCrypto.decryptNIP44(ciphertext, alice.publicKeyHex, bob.privateKeyHex),
        )
    }
}
