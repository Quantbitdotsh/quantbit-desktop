package com.quantbit.desktop.shield

import com.quantbit.valuecore.Abi
import com.quantbit.valuecore.CommitHashes
import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.Keccak
import java.math.BigInteger

/** Signed-call builders for the Safe actions a Shield Wrap can carry offline. */
object ShieldCalls {
    fun depositBatch(safe: String, token: String, amount: BigInteger, proof: ByteArray): List<ShieldCall> = listOf(
        ShieldCall(token, call("approve(address,uint256)", Abi.address(safe), Abi.uint256(amount))),
        ShieldCall(safe, call("commitAction(bytes32)", Abi.bytes32(CommitHashes.deposit(proof, token, amount)))),
        ShieldCall(
            safe,
            call(
                "deposit(address,uint256,bytes32)",
                Abi.address(token),
                Abi.uint256(amount),
                Abi.bytes32(proof),
            ),
        ),
    )

    fun transferBatch(
        safe: String,
        token: String,
        recipient: String,
        amount: BigInteger,
        proof: ByteArray,
        nonce: BigInteger,
    ): List<ShieldCall> = listOf(
        ShieldCall(safe, call("commitAction(bytes32)", Abi.bytes32(CommitHashes.transfer(proof, nonce, token, recipient, amount)))),
        ShieldCall(
            safe,
            call(
                "finalizeTransfer(address,address,uint256,bytes32,uint256)",
                Abi.address(token),
                Abi.address(recipient),
                Abi.uint256(amount),
                Abi.bytes32(proof),
                Abi.uint256(nonce),
            ),
        ),
    )

    fun withdrawBatch(safe: String, token: String, amount: BigInteger, proof: ByteArray): List<ShieldCall> = listOf(
        ShieldCall(safe, call("commitAction(bytes32)", Abi.bytes32(CommitHashes.withdraw(proof, token, amount)))),
        ShieldCall(
            safe,
            call("withdraw(address,uint256,bytes32)", Abi.address(token), Abi.uint256(amount), Abi.bytes32(proof)),
        ),
    )

    private fun call(signature: String, vararg words: ByteArray): String {
        val selector = Keccak.hash256(signature.toByteArray(Charsets.UTF_8)).copyOfRange(0, 4)
        return Hex.encode0x(selector + Abi.encode(words.toList()))
    }
}
