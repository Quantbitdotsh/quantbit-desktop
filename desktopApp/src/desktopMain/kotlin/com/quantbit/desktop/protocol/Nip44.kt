package com.quantbit.desktop.protocol

import com.bitchat.android.nostr.NostrCrypto
import org.bouncycastle.crypto.engines.ChaCha7539Engine
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.crypto.params.ParametersWithIV
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object Nip44 {
    const val MAX_PLAINTEXT_BYTES = 1_048_576
    private const val MAX_PAYLOAD_BASE64_CHARS = 1_500_000
    private val random = SecureRandom()

    fun conversationKey(privateKeyHex: String, publicKeyHex: String): ByteArray {
        require(NostrCrypto.isValidPrivateKey(privateKeyHex)) { "Invalid private key" }
        require(NostrCrypto.isValidPublicKey(publicKeyHex)) { "Invalid public key" }
        val sharedX = NostrCrypto.performECDH(privateKeyHex, publicKeyHex)
        return try {
            hkdfExtract("nip44-v2".toByteArray(Charsets.UTF_8), sharedX)
        } finally {
            sharedX.fill(0)
        }
    }

    fun encrypt(plaintext: String, conversationKey: ByteArray, nonce: ByteArray): String {
        val keys = messageKeys(conversationKey, nonce)
        return try {
            val padded = pad(plaintext.toByteArray(Charsets.UTF_8))
            try {
                val ciphertext = chacha(padded, keys, encrypt = true)
                val mac = hmac(keys.hmacKey, nonce + ciphertext)
                Base64.getEncoder().encodeToString(byteArrayOf(2) + nonce + ciphertext + mac)
            } finally {
                padded.fill(0)
            }
        } finally {
            keys.wipe()
        }
    }

    fun encrypt(plaintext: String, recipientPublicKeyHex: String, senderPrivateKeyHex: String): String {
        val nonce = ByteArray(32).also(random::nextBytes)
        return encrypt(plaintext, conversationKey(senderPrivateKeyHex, recipientPublicKeyHex), nonce)
    }

    fun decrypt(payload: String, conversationKey: ByteArray): String {
        val decoded = decodePayload(payload)
        val keys = messageKeys(conversationKey, decoded.nonce)
        return try {
            val expectedMac = hmac(keys.hmacKey, decoded.nonce + decoded.ciphertext)
            if (!MessageDigest.isEqual(expectedMac, decoded.mac)) throw Nip44Exception("Invalid message authentication")
            val padded = chacha(decoded.ciphertext, keys, encrypt = false)
            try {
                unpad(padded)
            } finally {
                padded.fill(0)
            }
        } finally {
            keys.wipe()
        }
    }

    internal fun messageKeys(conversationKey: ByteArray, nonce: ByteArray): Nip44MessageKeys {
        if (conversationKey.size != 32 || nonce.size != 32) throw Nip44Exception("Invalid key material")
        val expanded = hkdfExpand(conversationKey, nonce, 76)
        return try {
            Nip44MessageKeys(
                chachaKey = expanded.copyOfRange(0, 32),
                chachaNonce = expanded.copyOfRange(32, 44),
                hmacKey = expanded.copyOfRange(44, 76),
            )
        } finally {
            expanded.fill(0)
        }
    }

    internal fun calcPaddedLen(unpaddedLength: Long): Long {
        require(unpaddedLength in 1..4_294_967_295L) { "Invalid plaintext length" }
        if (unpaddedLength <= 32) return 32
        val nextPower = 1L shl (64 - java.lang.Long.numberOfLeadingZeros(unpaddedLength - 1))
        val chunk = if (nextPower <= 256) 32 else nextPower / 8
        return chunk * ((unpaddedLength - 1) / chunk + 1)
    }

    private fun pad(plaintext: ByteArray): ByteArray {
        if (plaintext.isEmpty() || plaintext.size > MAX_PLAINTEXT_BYTES) throw Nip44Exception("Invalid plaintext length")
        val prefixLength = if (plaintext.size >= 65_536) 6 else 2
        val padded = ByteArray(prefixLength + calcPaddedLen(plaintext.size.toLong()).toInt())
        if (prefixLength == 2) {
            padded[0] = (plaintext.size ushr 8).toByte()
            padded[1] = plaintext.size.toByte()
        } else {
            ByteBuffer.wrap(padded, 2, 4).putInt(plaintext.size)
        }
        plaintext.copyInto(padded, prefixLength)
        return padded
    }

    private fun unpad(padded: ByteArray): String {
        if (padded.size < 34) throw Nip44Exception("Invalid padding")
        val shortLength = ((padded[0].toInt() and 0xFF) shl 8) or (padded[1].toInt() and 0xFF)
        val prefixLength: Int
        val plaintextLength: Long
        if (shortLength == 0) {
            plaintextLength = ByteBuffer.wrap(padded, 2, 4).getInt().toLong() and 0xFFFFFFFFL
            if (plaintextLength < 65_536) throw Nip44Exception("Invalid extended padding")
            prefixLength = 6
        } else {
            plaintextLength = shortLength.toLong()
            prefixLength = 2
        }
        if (plaintextLength !in 1..MAX_PLAINTEXT_BYTES) throw Nip44Exception("Invalid plaintext length")
        val expectedLength = prefixLength + calcPaddedLen(plaintextLength).toInt()
        if (padded.size != expectedLength) throw Nip44Exception("Invalid padding length")
        val end = prefixLength + plaintextLength.toInt()
        for (index in end until padded.size) {
            if (padded[index].toInt() != 0) throw Nip44Exception("Non-zero padding")
        }
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(padded, prefixLength, plaintextLength.toInt()))
                .toString()
        } catch (_: Exception) {
            throw Nip44Exception("Invalid UTF-8 plaintext")
        }
    }

    private fun decodePayload(payload: String): Nip44Payload {
        if (payload.startsWith("#")) throw Nip44Exception("Unsupported encryption version")
        if (payload.length < 132 || payload.length > MAX_PAYLOAD_BASE64_CHARS) {
            throw Nip44Exception("Invalid payload size")
        }
        val data = try {
            Base64.getDecoder().decode(payload)
        } catch (_: IllegalArgumentException) {
            throw Nip44Exception("Invalid base64 payload")
        }
        if (data.size < 99) throw Nip44Exception("Invalid decoded payload size")
        if (data[0].toInt() != 2) throw Nip44Exception("Unsupported encryption version")
        return Nip44Payload(
            nonce = data.copyOfRange(1, 33),
            ciphertext = data.copyOfRange(33, data.size - 32),
            mac = data.copyOfRange(data.size - 32, data.size),
        )
    }

    private fun chacha(data: ByteArray, keys: Nip44MessageKeys, encrypt: Boolean): ByteArray {
        val engine = ChaCha7539Engine()
        engine.init(encrypt, ParametersWithIV(KeyParameter(keys.chachaKey), keys.chachaNonce))
        val output = ByteArray(data.size)
        engine.processBytes(data, 0, data.size, output, 0)
        return output
    }

    private fun hkdfExtract(salt: ByteArray, input: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(salt, "HmacSHA256"))
        return mac.doFinal(input)
    }

    private fun hkdfExpand(key: ByteArray, info: ByteArray, length: Int): ByteArray {
        require(length in 0..8_160) { "Invalid HKDF length" }
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        val result = ByteArray(length)
        var offset = 0
        var counter = 1
        var previous = ByteArray(0)
        while (offset < length) {
            mac.update(previous)
            mac.update(info)
            mac.update(counter.toByte())
            val block = mac.doFinal()
            previous = block
            val count = minOf(block.size, length - offset)
            block.copyInto(result, offset, 0, count)
            offset += count
            counter++
        }
        return result
    }

    private fun hmac(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }
}

internal data class Nip44MessageKeys(
    val chachaKey: ByteArray,
    val chachaNonce: ByteArray,
    val hmacKey: ByteArray,
) {
    fun wipe() {
        chachaKey.fill(0)
        chachaNonce.fill(0)
        hmacKey.fill(0)
    }
}

private data class Nip44Payload(
    val nonce: ByteArray,
    val ciphertext: ByteArray,
    val mac: ByteArray,
)

class Nip44Exception(message: String) : IllegalArgumentException(message)
