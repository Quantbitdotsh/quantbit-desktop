package com.quantbit.valuecore

import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.ec.CustomNamedCurves
import org.bouncycastle.crypto.params.ECDomainParameters
import org.bouncycastle.crypto.params.ECPrivateKeyParameters
import org.bouncycastle.crypto.params.ECPublicKeyParameters
import org.bouncycastle.crypto.signers.ECDSASigner
import org.bouncycastle.crypto.signers.HMacDSAKCalculator
import org.bouncycastle.math.ec.ECPoint
import java.math.BigInteger

object Secp256k1 {
    private val parameters = CustomNamedCurves.getByName("secp256k1")
    private val domain = ECDomainParameters(parameters.curve, parameters.g, parameters.n, parameters.h)
    private val curve = parameters.curve
    private val n = parameters.n
    private val halfN = n.shiftRight(1)
    private val prime = curve.field.characteristic

    data class Signature(val r: BigInteger, val s: BigInteger, val recoveryId: Int) {
        fun bytes65(): ByteArray = fixed32(r) + fixed32(s) + byteArrayOf((27 + recoveryId).toByte())
    }

    fun publicKey(privateKey: ByteArray): ByteArray {
        val d = privateKeyValue(privateKey)
        return parameters.g.multiply(d).normalize().getEncoded(false)
    }

    fun address(privateKey: ByteArray): String {
        val publicKey = publicKey(privateKey)
        val hash = Keccak.hash256(publicKey.copyOfRange(1, publicKey.size))
        return Hex.encode0x(hash.copyOfRange(12, 32))
    }

    fun signHash(hash: ByteArray, privateKey: ByteArray): Signature {
        require(hash.size == 32) { "Hash must be 32 bytes" }
        val d = privateKeyValue(privateKey)
        val signer = ECDSASigner(HMacDSAKCalculator(SHA256Digest()))
        signer.init(true, ECPrivateKeyParameters(d, domain))
        val components = signer.generateSignature(hash)
        val r = components[0]
        var s = components[1]
        if (s > halfN) s = n.subtract(s)

        val publicKey = publicKey(privateKey)
        for (recoveryId in 0..1) {
            val recovered = recover(hash, r, s, recoveryId) ?: continue
            if (recovered.getEncoded(false).contentEquals(publicKey)) {
                return Signature(r, s, recoveryId)
            }
        }
        throw IllegalArgumentException("Cannot determine recovery id")
    }

    fun verify(hash: ByteArray, signature: Signature, publicKey: ByteArray): Boolean {
        val signer = ECDSASigner()
        signer.init(false, ECPublicKeyParameters(curve.decodePoint(publicKey), domain))
        return signer.verifySignature(hash, signature.r, signature.s)
    }

    fun fixed32(value: BigInteger): ByteArray {
        val bytes = value.toByteArray()
        val trimmed = if (bytes.size > 32 && bytes[0] == 0.toByte()) bytes.copyOfRange(1, bytes.size) else bytes
        require(trimmed.size <= 32) { "Value does not fit in 32 bytes" }
        return ByteArray(32 - trimmed.size) + trimmed
    }

    private fun recover(hash: ByteArray, r: BigInteger, s: BigInteger, recoveryId: Int): ECPoint? {
        if (recoveryId !in 0..1) return null
        if (r.signum() <= 0 || r >= n || s.signum() <= 0 || s >= n) return null
        val alpha = r.modPow(BigInteger.valueOf(3), prime).add(BigInteger.valueOf(7)).mod(prime)
        val beta = alpha.modPow(prime.add(BigInteger.ONE).shiftRight(2), prime)
        if (beta.modPow(BigInteger.valueOf(2), prime) != alpha) return null
        val y = if (beta.testBit(0) == (recoveryId == 1)) beta else prime.subtract(beta)
        val point = try {
            curve.createPoint(r, y)
        } catch (_: Exception) {
            return null
        }
        if (!point.isValid || !point.multiply(n).isInfinity) return null
        val e = BigInteger(1, hash)
        val rInverse = r.modInverse(n)
        val q = point.multiply(s).subtract(parameters.g.multiply(e)).multiply(rInverse).normalize()
        return if (q.isInfinity) null else q
    }

    private fun privateKeyValue(privateKey: ByteArray): BigInteger {
        val d = BigInteger(1, privateKey)
        require(d.signum() > 0 && d < n) { "Invalid private key" }
        return d
    }
}
