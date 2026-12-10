package com.quantbit.desktop.shield

import java.math.BigInteger

data class CachedChainState(
    val chainId: Long,
    val nonce: BigInteger,
    val maxPriorityFeePerGas: BigInteger,
    val maxFeePerGas: BigInteger,
    val gasLimit: BigInteger,
    val blockNumber: BigInteger,
    val blockHash: String,
    val capturedAtMillis: Long,
) {
    fun ageSeconds(nowMillis: Long = System.currentTimeMillis()): Long =
        ((nowMillis - capturedAtMillis) / 1000).coerceAtLeast(0)
}

data class ShieldCall(
    val to: String,
    val data: String,
    val value: BigInteger = BigInteger.ZERO,
    val gasLimit: BigInteger = BigInteger.valueOf(3_000_000),
)

enum class ShieldState { SIGNED, WRAPPED, ACCEPTED, BROADCAST, CONFIRMED, FAILED }

data class ShieldReceipt(
    val txHash: String,
    val blockNumber: BigInteger,
    val confirmations: Long,
    val status: String,
    val error: String? = null,
)

data class ShieldItem(
    val id: String,
    val eventJson: String,
    val rawTxs: List<String>,
    val state: ShieldState,
    val receipt: ShieldReceipt? = null,
    val error: String? = null,
)

data class CachedChainStateJson(
    val chainId: Long,
    val nonce: String,
    val maxPriorityFeePerGas: String,
    val maxFeePerGas: String,
    val gasLimit: String,
    val blockNumber: String,
    val blockHash: String,
    val capturedAt: Long,
)

data class ShieldBroadcastJson(
    val chainId: Long,
    val safe: String,
    val allowedTargets: List<String>,
    val rawTxs: List<String>,
    val cached: CachedChainStateJson,
)

data class ShieldInnerJson(
    val memo: String,
    val chainId: Long,
    val safe: String,
    val to: String?,
    val amount: String?,
    val txHashes: List<String>,
)

data class ShieldEnvelopeJson(
    val version: Int,
    val chainId: Long,
    val sender: String,
    val gateway: String,
    val recipient: String?,
    val createdAt: Long,
    val inner: String?,
    val broadcast: String,
)

data class ShieldReceiptJson(
    val version: Int,
    val chainId: Long,
    val txHash: String,
    val blockNumber: String,
    val confirmations: Long,
    val status: String,
    val error: String? = null,
)

internal fun CachedChainState.toJson(): CachedChainStateJson = CachedChainStateJson(
    chainId = chainId,
    nonce = nonce.toString(),
    maxPriorityFeePerGas = maxPriorityFeePerGas.toString(),
    maxFeePerGas = maxFeePerGas.toString(),
    gasLimit = gasLimit.toString(),
    blockNumber = blockNumber.toString(),
    blockHash = blockHash,
    capturedAt = capturedAtMillis,
)
