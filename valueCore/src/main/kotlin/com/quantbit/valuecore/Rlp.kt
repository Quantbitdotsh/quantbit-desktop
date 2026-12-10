package com.quantbit.valuecore

import java.math.BigInteger

object Rlp {
    fun encode(value: Any): ByteArray = when (value) {
        is ByteArray -> encodeBytes(value)
        is BigInteger -> encodeBytes(unsignedBytes(value))
        is Int -> encode(BigInteger.valueOf(value.toLong()))
        is Long -> encode(BigInteger.valueOf(value))
        is List<*> -> encodeList(value.map { item -> encode(requireNotNull(item)) })
        else -> error("Unsupported RLP value")
    }

    fun encodeBytes(bytes: ByteArray): ByteArray {
        if (bytes.size == 1 && (bytes[0].toInt() and 0xff) < 0x80) return bytes
        val prefix = if (bytes.size <= 55) {
            byteArrayOf((0x80 + bytes.size).toByte())
        } else {
            lengthPrefix(0xb7, bytes.size)
        }
        return prefix + bytes
    }

    fun encodeList(items: List<ByteArray>): ByteArray {
        val payload = items.fold(ByteArray(0)) { acc, item -> acc + item }
        val prefix = if (payload.size <= 55) {
            byteArrayOf((0xc0 + payload.size).toByte())
        } else {
            lengthPrefix(0xf7, payload.size)
        }
        return prefix + payload
    }

    fun unsignedBytes(value: BigInteger): ByteArray {
        require(value.signum() >= 0) { "RLP integers must be unsigned" }
        if (value.signum() == 0) return ByteArray(0)
        val bytes = value.toByteArray()
        return if (bytes[0] == 0.toByte()) bytes.copyOfRange(1, bytes.size) else bytes
    }

    private fun lengthPrefix(base: Int, length: Int): ByteArray {
        val lengthBytes = unsignedBytes(BigInteger.valueOf(length.toLong()))
        return byteArrayOf((base + lengthBytes.size).toByte()) + lengthBytes
    }
}
