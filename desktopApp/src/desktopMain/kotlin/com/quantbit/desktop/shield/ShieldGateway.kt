package com.quantbit.desktop.shield

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.relay.DesktopRelayClient
import com.quantbit.valuecore.Eip1559
import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.JsonRpcClient
import com.quantbit.valuecore.RpcReceipt
import java.math.BigInteger

/**
 * Gateway mode. Broadcasts only transactions that target the Safe named in the envelope,
 * in order, and returns a settlement receipt to the sender. It never holds the OTP seed.
 */
class ShieldGateway(
    private val identity: NostrIdentity,
    private val relay: DesktopRelayClient,
    private val rpcUrl: String,
    private val chainId: Long,
) {
    suspend fun handle(event: NostrEvent): ShieldReceipt {
        val opened = ShieldWrap.open(event, identity)
        require(opened.broadcast.chainId == chainId) { "Unexpected chain id" }
        val rpc = JsonRpcClient(rpcUrl)
        var previousTimestamp: BigInteger? = null
        var last: RpcReceipt? = null

        opened.broadcast.rawTxs.forEach { raw ->
            val tx = Eip1559.decode(Hex.decode(raw))
            require(tx.chainId == chainId) { "Transaction chain id does not match" }
            require(opened.broadcast.allowedTargets.any { it.equals(tx.to, ignoreCase = true) }) {
                "Transaction targets an address outside the envelope allowlist"
            }
            previousTimestamp?.let { waitForTimestampAfter(rpc, it) }
            val hash = rpc.sendRawTransaction(raw)
            val receipt = waitForReceipt(rpc, hash)
            require(receipt.status == BigInteger.ONE) { "Transaction reverted: $hash" }
            previousTimestamp = rpc.blockByNumber("0x${receipt.blockNumber.toString(16)}").timestamp
            last = receipt
        }

        val finalReceipt = requireNotNull(last) { "No transaction was broadcast" }
        val latest = rpc.blockByNumber()
        val settlement = ShieldReceipt(
            txHash = finalReceipt.transactionHash,
            blockNumber = finalReceipt.blockNumber,
            confirmations = (latest.number - finalReceipt.blockNumber + BigInteger.ONE).toLong(),
            status = "confirmed",
        )
        relay.publish(ShieldWrap.receiptEvent(identity, opened.sender, chainId, settlement))
        return settlement
    }

    private fun waitForTimestampAfter(rpc: JsonRpcClient, timestamp: BigInteger) {
        while (rpc.blockByNumber().timestamp <= timestamp) {
            Thread.sleep(500)
        }
    }

    private fun waitForReceipt(rpc: JsonRpcClient, hash: String): RpcReceipt {
        val deadline = System.currentTimeMillis() + 120_000
        while (System.currentTimeMillis() < deadline) {
            rpc.transactionReceipt(hash)?.let { return it }
            Thread.sleep(500)
        }
        error("Transaction was not mined")
    }
}
