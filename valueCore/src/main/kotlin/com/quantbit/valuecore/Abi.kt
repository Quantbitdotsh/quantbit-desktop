package com.quantbit.valuecore

import java.math.BigInteger

object Abi {
    fun uint256(value: BigInteger): ByteArray {
        require(value.signum() >= 0) { "uint256 cannot be negative" }
        val bytes = value.toByteArray()
        val trimmed = if (bytes.size > 32 && bytes[0] == 0.toByte()) bytes.copyOfRange(1, bytes.size) else bytes
        require(trimmed.size <= 32) { "uint256 overflow" }
        return ByteArray(32 - trimmed.size) + trimmed
    }

    fun uint8(value: Int): ByteArray {
        require(value in 0..255) { "uint8 out of range" }
        return uint256(BigInteger.valueOf(value.toLong()))
    }

    fun address(value: String): ByteArray {
        val bytes = Hex.decode(value)
        require(bytes.size == 20) { "Address must be 20 bytes" }
        return ByteArray(12) + bytes
    }

    fun bytes32(value: ByteArray): ByteArray {
        require(value.size == 32) { "bytes32 must be 32 bytes" }
        return value
    }

    fun encode(words: List<ByteArray>): ByteArray {
        val output = ByteArray(words.size * 32)
        words.forEachIndexed { index, word ->
            require(word.size == 32) { "ABI word must be 32 bytes" }
            word.copyInto(output, index * 32)
        }
        return output
    }
}
