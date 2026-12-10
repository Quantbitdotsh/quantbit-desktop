package com.quantbit.valuecore

import java.math.BigInteger

object CommitHashes {
    const val DEPOSIT = 1
    const val WITHDRAW = 2
    const val TRANSFER = 3
    const val RECHARGE = 4
    const val FUND_AIR_BUDGET = 5
    const val RECLAIM_AIR_BUDGET = 6

    fun deposit(proof: ByteArray, token: String, amount: BigInteger): ByteArray =
        hash(DEPOSIT, Abi.bytes32(proof), Abi.address(token), Abi.uint256(amount))

    fun withdraw(proof: ByteArray, token: String, amount: BigInteger): ByteArray =
        hash(WITHDRAW, Abi.bytes32(proof), Abi.address(token), Abi.uint256(amount))

    fun transfer(
        proof: ByteArray,
        nonce: BigInteger,
        token: String,
        to: String,
        amount: BigInteger,
    ): ByteArray = hash(
        TRANSFER,
        Abi.bytes32(proof),
        Abi.uint256(nonce),
        Abi.address(token),
        Abi.address(to),
        Abi.uint256(amount),
    )

    fun recharge(currentProof: ByteArray, newHead: ByteArray): ByteArray =
        hash(RECHARGE, Abi.bytes32(currentProof), Abi.bytes32(newHead))

    fun fundAirBudget(proof: ByteArray, token: String, amount: BigInteger): ByteArray =
        hash(FUND_AIR_BUDGET, Abi.bytes32(proof), Abi.address(token), Abi.uint256(amount))

    fun reclaimAirBudget(proof: ByteArray, token: String): ByteArray =
        hash(RECLAIM_AIR_BUDGET, Abi.bytes32(proof), Abi.address(token))

    private fun hash(action: Int, vararg words: ByteArray): ByteArray =
        Keccak.hash256(Abi.encode(listOf(Abi.uint8(action)) + words))
}
