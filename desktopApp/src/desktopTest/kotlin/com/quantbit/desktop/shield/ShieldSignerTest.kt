package com.quantbit.desktop.shield

import com.quantbit.valuecore.Eip1559
import com.quantbit.valuecore.Hex
import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals

class ShieldSignerTest {
    private val key = Hex.decode("0x59c6995e998f97a5a0044966f0945389dc9e86dae88c7a8412f4603b6b78690d")
    private val cached = CachedChainState(
        chainId = 46630,
        nonce = BigInteger.valueOf(5),
        maxPriorityFeePerGas = BigInteger.valueOf(1_000_000_000),
        maxFeePerGas = BigInteger.valueOf(2_000_000_000),
        gasLimit = BigInteger.valueOf(3_000_000),
        blockNumber = BigInteger.valueOf(42),
        blockHash = "0x" + "ef".repeat(32),
        capturedAtMillis = 0,
    )

    @Test
    fun `signs an ordered batch with sequential cached nonces`() {
        val raw = ShieldSigner.sign(
            listOf(
                ShieldCall(SAFE, "0x095ea7b3"),
                ShieldCall(SAFE, "0x12345678"),
            ),
            key,
            cached,
        )

        val first = Eip1559.decode(Hex.decode(raw[0]))
        val second = Eip1559.decode(Hex.decode(raw[1]))
        assertEquals(5, first.nonce.toInt())
        assertEquals(6, second.nonce.toInt())
        assertEquals(SAFE, first.to)
        assertEquals(46630L, first.chainId)
        assertEquals(ShieldSigner.txHash(raw[0]), ShieldSigner.txHash(raw[0]))
    }

    @Test
    fun `tx hash matches keccak of the raw transaction`() {
        val raw = ShieldSigner.sign(listOf(ShieldCall(SAFE, "0x")), key, cached).single()
        val expected = com.quantbit.valuecore.Keccak.hash256(Hex.decode(raw))
        assertEquals(Hex.encode0x(expected), ShieldSigner.txHash(raw))
    }

    private companion object {
        const val SAFE = "0x3333333333333333333333333333333333333333"
    }
}
