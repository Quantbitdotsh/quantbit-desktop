package com.quantbit.valuecore

object Hex {
    fun decode(value: String): ByteArray {
        val clean = value.removePrefix("0x")
        require(clean.length % 2 == 0) { "Hex length must be even" }
        return ByteArray(clean.length / 2) { index ->
            val high = Character.digit(clean[index * 2], 16)
            val low = Character.digit(clean[index * 2 + 1], 16)
            require(high >= 0 && low >= 0) { "Invalid hex" }
            ((high shl 4) or low).toByte()
        }
    }

    fun encode(value: ByteArray): String = buildString(value.size * 2) {
        for (byte in value) {
            val unsigned = byte.toInt() and 0xff
            append(HEX[unsigned ushr 4])
            append(HEX[unsigned and 0x0f])
        }
    }

    fun encode0x(value: ByteArray): String = "0x${encode(value)}"

    private const val HEX = "0123456789abcdef"
}
