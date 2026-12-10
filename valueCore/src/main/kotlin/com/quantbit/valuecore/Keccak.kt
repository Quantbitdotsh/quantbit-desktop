package com.quantbit.valuecore

import org.bouncycastle.crypto.digests.KeccakDigest

object Keccak {
    fun hash256(input: ByteArray): ByteArray {
        val digest = KeccakDigest(256)
        digest.update(input, 0, input.size)
        val output = ByteArray(32)
        digest.doFinal(output, 0)
        return output
    }
}
