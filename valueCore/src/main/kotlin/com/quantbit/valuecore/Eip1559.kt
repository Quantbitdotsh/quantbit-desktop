package com.quantbit.valuecore

import java.math.BigInteger

data class AccessListEntry(
    val address: String,
    val storageKeys: List<ByteArray> = emptyList(),
)

data class TransactionRequest(
    val chainId: Long,
    val nonce: BigInteger,
    val maxPriorityFeePerGas: BigInteger,
    val maxFeePerGas: BigInteger,
    val gasLimit: BigInteger,
    val to: String?,
    val value: BigInteger,
    val data: ByteArray = ByteArray(0),
    val accessList: List<AccessListEntry> = emptyList(),
)

data class SignedTransaction(val raw: ByteArray, val hash: ByteArray)

data class DecodedTransaction(
    val chainId: Long,
    val nonce: BigInteger,
    val to: String?,
    val value: BigInteger,
    val data: ByteArray,
)

object Eip1559 {
    fun sign(request: TransactionRequest, privateKey: ByteArray): SignedTransaction {
        val accessList = Rlp.encodeList(
            request.accessList.map { entry ->
                Rlp.encodeList(
                    listOf(
                        Rlp.encodeBytes(Hex.decode(entry.address)),
                        Rlp.encodeList(entry.storageKeys.map { Rlp.encodeBytes(it) }),
                    ),
                )
            },
        )

        val unsignedFields = listOf(
            Rlp.encode(BigInteger.valueOf(request.chainId)),
            Rlp.encode(request.nonce),
            Rlp.encode(request.maxPriorityFeePerGas),
            Rlp.encode(request.maxFeePerGas),
            Rlp.encode(request.gasLimit),
            Rlp.encodeBytes(request.to?.let(Hex::decode) ?: ByteArray(0)),
            Rlp.encode(request.value),
            Rlp.encodeBytes(request.data),
            accessList,
        )

        val unsigned = Rlp.encodeList(unsignedFields)
        val signingHash = Keccak.hash256(byteArrayOf(0x02) + unsigned)
        val signature = Secp256k1.signHash(signingHash, privateKey)

        val signedFields = unsignedFields + listOf(
            Rlp.encode(BigInteger.valueOf(signature.recoveryId.toLong())),
            Rlp.encodeBytes(Secp256k1.fixed32(signature.r)),
            Rlp.encodeBytes(Secp256k1.fixed32(signature.s)),
        )
        val raw = byteArrayOf(0x02) + Rlp.encodeList(signedFields)
        return SignedTransaction(raw = raw, hash = Keccak.hash256(raw))
    }

    /** Decodes the fields the gateway needs from a signed type-2 transaction. */
    fun decode(raw: ByteArray): DecodedTransaction {
        require(raw.isNotEmpty() && raw[0] == 0x02.toByte()) { "Not an EIP-1559 transaction" }
        val fields = RlpDecode.decodeList(raw.copyOfRange(1, raw.size))
        require(fields.size == 12) { "Expected 12 transaction fields" }
        fun bytes(index: Int): ByteArray = (fields[index] as? RlpItem.Bytes)?.value
            ?: throw IllegalArgumentException("Field $index is not bytes")
        fun number(index: Int): BigInteger = BigInteger(1, bytes(index))
        val to = bytes(5)
        return DecodedTransaction(
            chainId = number(0).toLong(),
            nonce = number(1),
            to = if (to.isEmpty()) null else Hex.encode0x(to),
            value = number(6),
            data = bytes(7),
        )
    }
}
