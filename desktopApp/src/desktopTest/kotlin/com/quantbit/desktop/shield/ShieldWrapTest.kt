package com.quantbit.desktop.shield

import com.bitchat.android.nostr.NostrIdentity
import com.google.gson.Gson
import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ShieldWrapTest {
    private val sender = NostrIdentity.fromSeed("shield-sender")
    private val gateway = NostrIdentity.fromSeed("shield-gateway")
    private val recipient = NostrIdentity.fromSeed("shield-recipient")
    private val other = NostrIdentity.fromSeed("shield-other")
    private val cached = CachedChainState(
        chainId = 46630,
        nonce = BigInteger.valueOf(7),
        maxPriorityFeePerGas = BigInteger.valueOf(1_000_000_000),
        maxFeePerGas = BigInteger.valueOf(2_000_000_000),
        gasLimit = BigInteger.valueOf(3_000_000),
        blockNumber = BigInteger.valueOf(99),
        blockHash = "0x" + "ab".repeat(32),
        capturedAtMillis = 1_000_000,
    )

    @Test
    fun `seal and open carry the broadcast and inner layers`() {
        val event = ShieldWrap.seal(
            sender = sender,
            gatewayPublicKey = gateway.publicKeyHex,
            recipientPublicKey = recipient.publicKeyHex,
            broadcast = ShieldBroadcast(46630, SAFE, listOf(SAFE), listOf("0x02dead", "0x02beef"), cached.toJson()),
            inner = ShieldInner("invoice 42", 46630, SAFE, "0x1111111111111111111111111111111111111111", "1000000", listOf("0xaa")),
            createdAtMillis = 1_000_000,
        )

        val opened = ShieldWrap.open(event, gateway)
        assertEquals(SAFE, opened.broadcast.safe)
        assertEquals(listOf("0x02dead", "0x02beef"), opened.broadcast.rawTxs)
        assertEquals("7", opened.broadcast.cached.nonce)
        assertEquals(sender.publicKeyHex, opened.sender)

        val envelopeJson = Gson().toJson(opened.envelope)
        val inner = ShieldWrap.openInner(envelopeJson, recipient)
        assertEquals("invoice 42", inner.memo)
        assertEquals("1000000", inner.amount)
    }

    @Test
    fun `another gateway cannot open the envelope`() {
        val event = ShieldWrap.seal(
            sender, gateway.publicKeyHex, recipient.publicKeyHex,
            ShieldBroadcast(46630, SAFE, listOf(SAFE), listOf("0x02dead"), cached.toJson()), null,
        )
        assertFailsWith<IllegalArgumentException> { ShieldWrap.open(event, other) }
    }

    @Test
    fun `the gateway cannot open the inner layer`() {
        val event = ShieldWrap.seal(
            sender, gateway.publicKeyHex, recipient.publicKeyHex,
            ShieldBroadcast(46630, SAFE, listOf(SAFE), listOf("0x02dead"), cached.toJson()),
            ShieldInner("memo", 46630, SAFE, null, null, emptyList()),
        )
        val opened = ShieldWrap.open(event, gateway)
        assertFailsWith<IllegalArgumentException> {
            ShieldWrap.openInner(Gson().toJson(opened.envelope), gateway)
        }
    }

    @Test
    fun `settlement receipt round-trips`() {
        val receipt = ShieldReceipt("0x" + "cd".repeat(32), BigInteger.TEN, 2, "confirmed")
        val event = ShieldWrap.receiptEvent(gateway, sender.publicKeyHex, 46630, receipt)

        val opened = ShieldWrap.openReceipt(event, sender)
        assertEquals(receipt, opened)
        assertTrue(event.isValid())
    }

    private companion object {
        const val SAFE = "0x3333333333333333333333333333333333333333"
    }
}
