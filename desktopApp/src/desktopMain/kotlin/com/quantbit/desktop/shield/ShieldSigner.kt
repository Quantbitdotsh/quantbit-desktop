package com.quantbit.desktop.shield

import com.quantbit.valuecore.Eip1559
import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.JsonRpcClient
import com.quantbit.valuecore.TransactionRequest
import java.math.BigInteger

object ShieldSigner {
    fun sign(calls: List<ShieldCall>, privateKey: ByteArray, cached: CachedChainState): List<String> {
        require(calls.isNotEmpty()) { "Nothing to sign" }
        return calls.mapIndexed { index, call ->
            val signed = Eip1559.sign(
                TransactionRequest(
                    chainId = cached.chainId,
                    nonce = cached.nonce + BigInteger.valueOf(index.toLong()),
                    maxPriorityFeePerGas = cached.maxPriorityFeePerGas,
                    maxFeePerGas = cached.maxFeePerGas,
                    gasLimit = call.gasLimit,
                    to = call.to,
                    value = call.value,
                    data = Hex.decode(call.data),
                ),
                privateKey,
            )
            Hex.encode0x(signed.raw)
        }
    }

    fun txHash(rawTx: String): String = Hex.encode0x(com.quantbit.valuecore.Keccak.hash256(Hex.decode(rawTx)))
}

class ShieldChainCache(private val rpcUrl: String, private val chainId: Long) {
    fun refresh(owner: String): CachedChainState {
        val rpc = JsonRpcClient(rpcUrl)
        val fees = rpc.refreshFees().value
        val block = rpc.blockByNumber()
        return CachedChainState(
            chainId = chainId,
            nonce = rpc.transactionCount(owner),
            maxPriorityFeePerGas = fees.maxPriorityFeePerGas,
            maxFeePerGas = fees.maxFeePerGas,
            gasLimit = BigInteger.valueOf(3_000_000),
            blockNumber = block.number,
            blockHash = block.hash,
            capturedAtMillis = System.currentTimeMillis(),
        )
    }
}
