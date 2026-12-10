package com.quantbit.valuecore

import java.math.BigInteger

object Eip712 {
    private val DOMAIN_TYPEHASH =
        Keccak.hash256("EIP712Domain(string name,string version,uint256 chainId)".toByteArray(Charsets.UTF_8))
    private val NAME_HASH = Keccak.hash256("QuantbitVoucher".toByteArray(Charsets.UTF_8))
    private val VERSION_HASH = Keccak.hash256("1".toByteArray(Charsets.UTF_8))
    private val VOUCHER_TYPEHASH = Keccak.hash256(
        "Voucher(address token,uint256 amount,address recipient,uint256 deadline,bytes32 nonce,bytes32 transferCodeHash)"
            .toByteArray(Charsets.UTF_8),
    )

    fun domainSeparator(chainId: Long): ByteArray = Keccak.hash256(
        Abi.encode(
            listOf(
                DOMAIN_TYPEHASH,
                NAME_HASH,
                VERSION_HASH,
                Abi.uint256(BigInteger.valueOf(chainId)),
            ),
        ),
    )

    fun voucherStructHash(
        token: String,
        amount: BigInteger,
        recipient: String,
        deadline: BigInteger,
        nonce: ByteArray,
        transferCodeHash: ByteArray,
    ): ByteArray = Keccak.hash256(
        Abi.encode(
            listOf(
                VOUCHER_TYPEHASH,
                Abi.address(token),
                Abi.uint256(amount),
                Abi.address(recipient),
                Abi.uint256(deadline),
                Abi.bytes32(nonce),
                Abi.bytes32(transferCodeHash),
            ),
        ),
    )

    fun voucherDigest(
        token: String,
        amount: BigInteger,
        recipient: String,
        deadline: BigInteger,
        nonce: ByteArray,
        transferCodeHash: ByteArray,
        chainId: Long,
    ): ByteArray {
        val prefix = byteArrayOf(0x19, 0x01)
        return Keccak.hash256(
            prefix + domainSeparator(chainId) +
                voucherStructHash(token, amount, recipient, deadline, nonce, transferCodeHash),
        )
    }
}
