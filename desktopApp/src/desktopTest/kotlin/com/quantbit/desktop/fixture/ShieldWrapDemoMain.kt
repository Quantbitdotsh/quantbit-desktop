package com.quantbit.desktop.fixture

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrFilter
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.relay.DesktopRelayClient
import com.quantbit.desktop.relay.LocalRelayFixture
import com.quantbit.desktop.shield.ShieldChainCache
import com.quantbit.desktop.shield.ShieldCalls
import com.quantbit.desktop.shield.ShieldGateway
import com.quantbit.desktop.shield.ShieldSession
import com.quantbit.desktop.shield.ShieldState
import com.quantbit.valuecore.Abi
import com.quantbit.valuecore.Eip1559
import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.JsonRpcClient
import com.quantbit.valuecore.Keccak
import com.quantbit.valuecore.OtpChain
import com.quantbit.valuecore.Secp256k1
import com.quantbit.valuecore.TransactionRequest
import java.math.BigInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.system.exitProcess

/**
 * Client A signs a Safe deposit offline; client B acts as the gateway that broadcasts it
 * to the local anvil node and returns a settlement receipt. Synthetic fixtures only.
 */
fun main() {
    val rpcUrl = System.getenv("ANVIL_RPC") ?: fail("Set ANVIL_RPC")
    val factory = System.getenv("ANVIL_FACTORY") ?: fail("Set ANVIL_FACTORY")
    val token = System.getenv("ANVIL_TOKEN") ?: fail("Set ANVIL_TOKEN")
    val ownerKey = Hex.decode(System.getenv("ANVIL_CONTROLLER_PK") ?: fail("Set ANVIL_CONTROLLER_PK"))
    val owner = Secp256k1.address(ownerKey)
    val rpc = JsonRpcClient(rpcUrl)

    val senderIdentity = NostrIdentity.fromSeed("shield-demo-sender")
    val gatewayIdentity = NostrIdentity.fromSeed("shield-demo-gateway")
    val recipientIdentity = NostrIdentity.fromSeed("shield-demo-recipient")
    val fixture = LocalRelayFixture().apply { start() }
    val gatewayReceived = CompletableDeferred<NostrEvent>()
    val senderReceived = CompletableDeferred<NostrEvent>()

    lateinit var session: ShieldSession
    val senderClient = DesktopRelayClient(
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
    val gatewayClient = DesktopRelayClient(
        endpoint = fixture.endpoint,
        identity = gatewayIdentity,
        filters = listOf(NostrFilter.giftWrapsFor(gatewayIdentity.publicKeyHex)),
        allowRemote = true,
        onEvent = { gatewayReceived.complete(it) },
    )

    try {
        runBlocking {
            senderClient.connect()
            gatewayClient.connect()
        }
        println("RELAY ${fixture.endpoint}")

        val seed = ByteArray(32) { index -> (index * 7 + 5).toByte() }
        var safe = readAddress(rpc, factory, call("getSafe(address)", Abi.address(owner)))
        if (safe == ZERO) {
            println("SETUP creating the demo Safe")
            send(rpc, ownerKey, factory, call("createSafe(bytes32)", Abi.bytes32(OtpChain.head(seed))))
            safe = readAddress(rpc, factory, call("getSafe(address)", Abi.address(owner)))
        } else {
            println("SETUP using Safe $safe")
        }
        check(safe != ZERO) { "The demo Safe was not created" }

        println("ONLINE caching nonce, fees and block")
        val cached = ShieldChainCache(rpcUrl, 46630).refresh(owner)
        println("CACHE block=${cached.blockNumber} nonce=${cached.nonce} age=${cached.ageSeconds()}s")

        println("OFFLINE signing approve + commit + deposit")
        val item = session.signAndWrap(
            calls = ShieldCalls.depositBatch(safe, token, BigInteger.valueOf(1_000_000), OtpChain.proof(seed, 99)),
            privateKey = ownerKey,
            cached = cached,
            safe = safe,
            recipientPublicKey = recipientIdentity.publicKeyHex,
            memo = "shield demo deposit",
            allowedTargets = listOf(token),
        )
        println("STATE ${ShieldState.SIGNED} -> ${item.state}")

        val accepted = runBlocking { session.send(item.id) }
        println("STATE ${accepted.state} (relay acceptance is not delivery)")

        val event = runBlocking { withTimeout(10_000) { gatewayReceived.await() } }
        println("GATEWAY received ${event.id.take(12)}…")
        val receipt = runBlocking { ShieldGateway(gatewayIdentity, gatewayClient, rpcUrl, 46630).handle(event) }
        println("GATEWAY broadcast ${receipt.txHash} block=${receipt.blockNumber} confirmations=${receipt.confirmations}")
        println("STATE ${ShieldState.BROADCAST} -> ${ShieldState.CONFIRMED} (settlement receipt)")

        runBlocking { withTimeout(10_000) { senderReceived.await() } }
        val confirmed = session.items.value.single()
        println("RECEIPT state=${confirmed.state} tx=${confirmed.receipt?.txHash}")
        println("BALANCE ${readUint(rpc, safe, call("getReceiptBalance(address)", Abi.address(token)))}")
        check(confirmed.state == ShieldState.CONFIRMED) { "Shield demo did not confirm" }
        println("PASS shield-wrap demo")
    } finally {
        senderClient.close()
        gatewayClient.close()
        fixture.close()
    }
    exitProcess(0)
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
            check(receipt.status == BigInteger.ONE) { "fixture transaction reverted" }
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

private fun fail(message: String): Nothing {
    System.err.println(message)
    exitProcess(2)
}

private const val ZERO = "0x0000000000000000000000000000000000000000"
