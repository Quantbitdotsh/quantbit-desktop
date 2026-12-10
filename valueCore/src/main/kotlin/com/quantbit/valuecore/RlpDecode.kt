package com.quantbit.valuecore

sealed interface RlpItem {
    class Bytes(val value: ByteArray) : RlpItem
    class Items(val values: List<RlpItem>) : RlpItem
}

object RlpDecode {
    fun decode(input: ByteArray): RlpItem {
        val (item, consumed) = read(input, 0)
        require(consumed == input.size) { "Trailing bytes after RLP item" }
        return item
    }

    fun decodeList(input: ByteArray): List<RlpItem> {
        val item = decode(input)
        require(item is RlpItem.Items) { "RLP item is not a list" }
        return item.values
    }

    private fun read(input: ByteArray, offset: Int): Pair<RlpItem, Int> {
        require(offset < input.size) { "Unexpected end of RLP" }
        val prefix = input[offset].toInt() and 0xff
        return when {
            prefix <= 0x7f -> RlpItem.Bytes(byteArrayOf(prefix.toByte())) to offset + 1
            prefix <= 0xb7 -> {
                val length = prefix - 0x80
                require(offset + 1 + length <= input.size) { "Short RLP string" }
                RlpItem.Bytes(input.copyOfRange(offset + 1, offset + 1 + length)) to offset + 1 + length
            }
            prefix <= 0xbf -> {
                val lengthOfLength = prefix - 0xb7
                val length = readLength(input, offset + 1, lengthOfLength)
                val start = offset + 1 + lengthOfLength
                require(start + length <= input.size) { "Long RLP string" }
                RlpItem.Bytes(input.copyOfRange(start, start + length)) to start + length
            }
            prefix <= 0xf7 -> {
                val length = prefix - 0xc0
                val start = offset + 1
                val end = start + length
                require(end <= input.size) { "Short RLP list" }
                readItems(input, start, end) to end
            }
            else -> {
                val lengthOfLength = prefix - 0xf7
                val length = readLength(input, offset + 1, lengthOfLength)
                val start = offset + 1 + lengthOfLength
                val end = start + length
                require(end <= input.size) { "Long RLP list" }
                readItems(input, start, end) to end
            }
        }
    }

    private fun readItems(input: ByteArray, start: Int, end: Int): RlpItem.Items {
        val values = mutableListOf<RlpItem>()
        var cursor = start
        while (cursor < end) {
            val (item, next) = read(input, cursor)
            require(next <= end) { "RLP list item exceeds its bounds" }
            values += item
            cursor = next
        }
        require(cursor == end) { "RLP list length mismatch" }
        return RlpItem.Items(values)
    }

    private fun readLength(input: ByteArray, offset: Int, lengthOfLength: Int): Int {
        require(lengthOfLength in 1..4) { "Unsupported RLP length" }
        require(offset + lengthOfLength <= input.size) { "Short RLP length" }
        var length = 0
        repeat(lengthOfLength) { index ->
            length = (length shl 8) or (input[offset + index].toInt() and 0xff)
        }
        return length
    }
}
