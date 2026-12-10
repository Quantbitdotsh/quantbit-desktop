package com.quantbit.desktop.shield

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrFilter
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.relay.DesktopRelayClient
import com.quantbit.desktop.relay.LocalRelayFixture
import com.quantbit.valuecore.Hex
import java.math.BigInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class ShieldSessionTest {
    private lateinit var fixture: LocalRelayFixture
    private lateinit var senderClient: DesktopRelayClient
    private lateinit var gatewayClient: DesktopRelayClient
    private val sender = NostrIdentity.fromSeed("shield-session-sender")
    private val gateway = NostrIdentity.fromSeed("shield-session-gateway")
    private val recipient = NostrIdentity.fromSeed("shield-session-recipient")
    private val gatewayReceived = CompletableDeferred<NostrEvent>()
    private val senderReceived = CompletableDeferred<NostrEvent>()
    private lateinit var session: ShieldSession

    @BeforeTest
    fun start() {
        fixture = LocalRelayFixture().apply { start() }
        senderClient = DesktopRelayClient(
            endpoint = fixture.endpoint,
            identity = sender,
            filters = listOf(NostrFilter.giftWrapsFor(sender.publicKeyHex)),
            allowRemote = true,
            onEvent = { event ->
                session.onReceipt(event)
                senderReceived.complete(event)
            },
        )
        session = ShieldSession(
            identity = sender,
            gatewayPublicKey = gateway.publicKeyHex,
            relay = senderClient,
        )
        gatewayClient = DesktopRelayClient(
            endpoint = fixture.endpoint,
            identity = gateway,
            filters = listOf(NostrFilter.giftWrapsFor(gateway.publicKeyHex)),
            allowRemote = true,
            onEvent = { gatewayReceived.complete(it) },
        )
        runBlocking {
            senderClient.connect()
            gatewayClient.connect()
        }
    }

    @AfterTest
    fun close() {
        senderClient.close()
        gatewayClient.close()
        fixture.close()
    }

    @Test
    fun `relay acceptance is not confirmation`() = runBlocking {
        val item = session.signAndWrap(
            calls = listOf(ShieldCall(SAFE, "0xdeadbeef")),
            privateKey = KEY,
            cached = cached(),
            safe = SAFE,
            recipientPublicKey = recipient.publicKeyHex,
            memo = "invoice 42",
        )
        assertEquals(ShieldState.WRAPPED, item.state)

        val accepted = session.send(item.id)
        assertEquals(ShieldState.ACCEPTED, accepted.state)
        assertNull(accepted.receipt)
        assertEquals(ShieldState.ACCEPTED, session.items.value.single().state)

        val event = withTimeout(5_000) { gatewayReceived.await() }
        val opened = ShieldWrap.open(event, gateway)
        assertEquals(SAFE, opened.broadcast.safe)
        assertEquals(1, opened.broadcast.rawTxs.size)
    }

    @Test
    fun `a gateway receipt moves the item to confirmed`() = runBlocking {
        val item = session.signAndWrap(
            calls = listOf(ShieldCall(SAFE, "0xdeadbeef")),
            privateKey = KEY,
            cached = cached(),
            safe = SAFE,
            recipientPublicKey = null,
            memo = "",
        )
        session.send(item.id)
        val event = withTimeout(5_000) { gatewayReceived.await() }
        val opened = ShieldWrap.open(event, gateway)

        val receipt = ShieldReceipt(
            txHash = ShieldSigner.txHash(opened.broadcast.rawTxs.last()),
            blockNumber = BigInteger.valueOf(12),
            confirmations = 1,
            status = "confirmed",
        )
        gatewayClient.publish(ShieldWrap.receiptEvent(gateway, sender.publicKeyHex, 46630, receipt))
        withTimeout(5_000) { senderReceived.await() }

        val confirmed = session.items.value.single()
        assertEquals(ShieldState.CONFIRMED, confirmed.state)
        assertEquals(receipt, confirmed.receipt)
    }

    @Test
    fun `a reverted receipt marks the item failed`() = runBlocking {
        val item = session.signAndWrap(
            calls = listOf(ShieldCall(SAFE, "0xdeadbeef")),
            privateKey = KEY,
            cached = cached(),
            safe = SAFE,
            recipientPublicKey = null,
            memo = "",
        )
        session.send(item.id)
        val event = withTimeout(5_000) { gatewayReceived.await() }
        val opened = ShieldWrap.open(event, gateway)

        val receipt = ShieldReceipt(
            txHash = ShieldSigner.txHash(opened.broadcast.rawTxs.last()),
            blockNumber = BigInteger.ZERO,
            confirmations = 0,
            status = "failed",
            error = "execution reverted",
        )
        gatewayClient.publish(ShieldWrap.receiptEvent(gateway, sender.publicKeyHex, 46630, receipt))
        withTimeout(5_000) { senderReceived.await() }

        val failed = session.items.value.single()
        assertEquals(ShieldState.FAILED, failed.state)
        assertEquals("execution reverted", failed.error)
    }

    private fun cached() = CachedChainState(
        chainId = 46630,
        nonce = BigInteger.valueOf(3),
        maxPriorityFeePerGas = BigInteger.valueOf(1_000_000_000),
        maxFeePerGas = BigInteger.valueOf(2_000_000_000),
        gasLimit = BigInteger.valueOf(3_000_000),
        blockNumber = BigInteger.valueOf(40),
        blockHash = "0x" + "ab".repeat(32),
        capturedAtMillis = System.currentTimeMillis() - 125_000,
    )

    private companion object {
        const val SAFE = "0x3333333333333333333333333333333333333333"
        val KEY = Hex.decode("0x59c6995e998f97a5a0044966f0945389dc9e86dae88c7a8412f4603b6b78690d")
    }
}
