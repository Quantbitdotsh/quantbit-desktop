package com.quantbit.valuecore

import java.math.BigInteger

enum class VaultEventKind {
    DEPOSIT,
    WITHDRAW,
    TRANSFER,
    RECHARGE,
    RECEIPT_TOKEN,
    AIR_FUNDED,
    AIR_RECLAIMED,
    EMERGENCY_EXIT,
    VOUCHER_CLAIMED,
}

data class VaultEvent(
    val kind: VaultEventKind,
    val blockNumber: BigInteger,
    val transactionHash: String,
    val token: String? = null,
    val amount: BigInteger? = null,
    val counterparty: String? = null,
    val receiptToken: String? = null,
    val newHead: String? = null,
    val nonce: String? = null,
)

/** Decodes QuantbitSafe logs. Unknown events are ignored so the panel only shows observed state. */
object VaultHistory {
    private fun signature(value: String): String =
        Hex.encode0x(Keccak.hash256(value.toByteArray(Charsets.UTF_8)))

    private val kinds = mapOf(
        signature("TokenDeposited(address,uint256,address)") to VaultEventKind.DEPOSIT,
        signature("TokenWithdrawn(address,uint256)") to VaultEventKind.WITHDRAW,
        signature("TransferFinalized(address,address,uint256)") to VaultEventKind.TRANSFER,
        signature("ChainRecharged(bytes32)") to VaultEventKind.RECHARGE,
        signature("ReceiptTokenCreated(address,address)") to VaultEventKind.RECEIPT_TOKEN,
        signature("AirBudgetFunded(address,uint256)") to VaultEventKind.AIR_FUNDED,
        signature("AirBudgetReclaimed(address,uint256)") to VaultEventKind.AIR_RECLAIMED,
        signature("EmergencyExit(address,uint256)") to VaultEventKind.EMERGENCY_EXIT,
        signature("VoucherClaimed(bytes32,address,uint256,address)") to VaultEventKind.VOUCHER_CLAIMED,
    )

    fun decode(logs: List<RpcLog>): List<VaultEvent> = logs.mapNotNull { log ->
        val kind = log.topics.firstOrNull()?.let(kinds::get) ?: return@mapNotNull null
        val words = log.data.removePrefix("0x").chunked(64).filter { it.length == 64 }

        fun word(index: Int): BigInteger? = words.getOrNull(index)?.let { BigInteger(it, 16) }
        fun topicAddress(index: Int): String? =
            log.topics.getOrNull(index)?.let { "0x" + it.takeLast(40) }

        VaultEvent(
            kind = kind,
            blockNumber = log.blockNumber,
            transactionHash = log.transactionHash,
            token = when (kind) {
                VaultEventKind.VOUCHER_CLAIMED -> topicAddress(2)
                else -> topicAddress(1)
            },
            amount = word(0),
            counterparty = when (kind) {
                VaultEventKind.TRANSFER -> topicAddress(2)
                VaultEventKind.VOUCHER_CLAIMED -> topicAddress(3)
                else -> null
            },
            receiptToken = if (kind == VaultEventKind.DEPOSIT || kind == VaultEventKind.RECEIPT_TOKEN) {
                topicAddress(2)
            } else {
                null
            },
            newHead = if (kind == VaultEventKind.RECHARGE) words.getOrNull(0)?.let { "0x$it" } else null,
            nonce = if (kind == VaultEventKind.VOUCHER_CLAIMED) log.topics.getOrNull(1) else null,
        )
    }.sortedBy { it.blockNumber }
}
