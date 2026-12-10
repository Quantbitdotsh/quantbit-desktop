package com.quantbit.desktop.shield

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrFilter
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.relay.DesktopRelayClient
import com.quantbit.desktop.relay.LocalRelayFixture
import com.quantbit.valuecore.Abi
import com.quantbit.valuecore.Eip1559
import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.JsonRpcClient
import com.quantbit.valuecore.Keccak
import com.quantbit.valuecore.OtpChain
import com.quantbit.valuecore.Secp256k1
import com.quantbit.valuecore.TransactionRequest
import java.math.BigInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assume.assumeTrue

class ShieldGatewayIntegrationTest {
    private val rpcUrl = System.getenv("ANVIL_RPC")
    private val factory = System.getenv("ANVIL_FACTORY")
    private val token = System.getenv("ANVIL_TOKEN")
    private val ownerKey = System.getenv("ANVIL_CONTROLLER_PK")
    private val enabled = listOf(rpcUrl, factory, token, ownerKey).all { !it.isNullOrBlank() }

    private lateinit var fixture: LocalRelayFixture
    private lateinit var senderClient: DesktopRelayClient
    private lateinit var gatewayClient: DesktopRelayClient
    private val senderIdentity = NostrIdentity.fromSeed("shield-anvil-sender")
    private val gatewayIdentity = NostrIdentity.fromSeed("shield-anvil-gateway")
    private val recipientIdentity = NostrIdentity.fromSeed("shield-anvil-recipient")
    private val gatewayReceived = CompletableDeferred<NostrEvent>()
    private val senderReceived = CompletableDeferred<NostrEvent>()
    private lateinit var session: ShieldSession

    @BeforeTest
    fun start() {
        fixture = LocalRelayFixture().apply { start() }
        senderClient = DesktopRelayClient(
            endpoint = fixture.endpoint,
            identity = senderIdentity,
            filters = listOf(NostrFilter.giftWrapsFor(senderIdentity.publicKeyHex)),
            allowRemote = true,
            onEvent = {
                session.onReceipt(it)
                senderReceived.complete(it)
            },
        )
        session = ShieldSession(senderIdentity, gatewayIdentity.publicKeyHex, senderClient)
        gatewayClient = DesktopRelayClient(
            endpoint = fixture.endpoint,
            identity = gatewayIdentity,
            filters = listOf(NostrFilter.giftWrapsFor(gatewayIdentity.publicKeyHex)),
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
    fun `offline-signed deposit is broadcast by the gateway and confirmed`() = runBlocking {
        assumeTrue("ANVIL_* variables are not set", enabled)
        val key = Hex.decode(ownerKey!!)
        val owner = Secp256k1.address(key)
        val rpc = JsonRpcClient(rpcUrl!!)
        assertEquals(46630L, rpc.chainId())

        val seed = ByteArray(32) { index -> (index * 7 + 5).toByte() }
        val head = OtpChain.head(seed)
        if (readAddress(rpc, factory!!, call("getSafe(address)", Abi.address(owner))) == ZERO) {
            send(rpc, key, factory, call("createSafe(bytes32)", Abi.bytes32(head)))
        }
        val safe = readAddress(rpc, factory, call("getSafe(address)", Abi.address(owner)))
        assertNotEquals(ZERO, safe)

        val amount = BigInteger.valueOf(1_000_000)
        val cached = ShieldChainCache(rpcUrl, 46630).refresh(owner)
        val item = session.signAndWrap(
            calls = ShieldCalls.depositBatch(safe, token!!, amount, OtpChain.proof(seed, 99)),
            privateKey = key,
            cached = cached,
            safe = safe,
            recipientPublicKey = recipientIdentity.publicKeyHex,
            memo = "shield anvil deposit",
            allowedTargets = listOf(token),
        )
        assertEquals(ShieldState.WRAPPED, item.state)
        assertEquals(ShieldState.ACCEPTED, session.send(item.id).state)

        val event = withTimeout(10_000) { gatewayReceived.await() }
        val gateway = ShieldGateway(gatewayIdentity, gatewayClient, rpcUrl, 46630)
        val receipt = gateway.handle(event)
        assertEquals("confirmed", receipt.status)
        assertEquals(1, receipt.confirmations)

        withTimeout(10_000) { senderReceived.await() }
        val confirmed = session.items.value.single()
        assertEquals(ShieldState.CONFIRMED, confirmed.state)
        assertEquals(receipt, confirmed.receipt)
        assertEquals(amount, readUint(rpc, safe, call("getReceiptBalance(address)", Abi.address(token))))
    }

    private fun send(rpc: JsonRpcClient, key: ByteArray, to: String, data: String) {
        val owner = Secp256k1.address(key)
        val fees = rpc.refreshFees().value
        val signed = Eip1559.sign(
            TransactionRequest(
                chainId = 46630,
                nonce = rpc.transactionCount(owner),
                maxPriorityFeePerGas = fees.maxPriorityFeePerGas,
                maxFeePerGas = fees.maxFeePerGas,
                gasLimit = BigInteger.valueOf(3_000_000),
                to = to,
                value = BigInteger.ZERO,
                data = Hex.decode(data),
            ),
            key,
        )
        val hash = rpc.sendRawTransaction(Hex.encode0x(signed.raw))
        val deadline = System.currentTimeMillis() + 120_000
        while (System.currentTimeMillis() < deadline) {
            val receipt = rpc.transactionReceipt(hash)
            if (receipt != null) {
                assertEquals(BigInteger.ONE, receipt.status, "fixture transaction reverted")
                return
            }
            Thread.sleep(500)
        }
        error("fixture transaction was not mined")
    }

    private fun readAddress(rpc: JsonRpcClient, to: String, data: String): String =
        "0x" + rpc.call(to, data).takeLast(40)

    private fun readUint(rpc: JsonRpcClient, to: String, data: String): BigInteger =
        BigInteger(rpc.call(to, data).removePrefix("0x").ifEmpty { "0" }, 16)

    private fun call(signature: String, vararg words: ByteArray): String {
        val selector = Keccak.hash256(signature.toByteArray(Charsets.UTF_8)).copyOfRange(0, 4)
        return Hex.encode0x(selector + Abi.encode(words.toList()))
    }

    private companion object {
        const val ZERO = "0x0000000000000000000000000000000000000000"
    }
}
