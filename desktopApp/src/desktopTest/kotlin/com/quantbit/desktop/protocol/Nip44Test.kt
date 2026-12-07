package com.quantbit.desktop.protocol

import com.bitchat.android.nostr.NostrCrypto
import com.bitchat.android.nostr.hexToByteArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class Nip44Test {
    private val vectorBytes = requireNotNull(javaClass.getResourceAsStream("/nip44.vectors.json")).readBytes()
    private val vectors = JsonParser.parseString(String(vectorBytes, Charsets.UTF_8)).asJsonObject["v2"].asJsonObject

    @Test
    fun `published vectors have the expected checksum`() {
        assertEquals(
            "269ed0f69e4c192512cc779e78c555090cebc7c785b609e338a62afc3ce25040",
            MessageDigest.getInstance("SHA-256").digest(vectorBytes).toHexString(),
        )
    }

    @Test
    fun `conversation keys match all published vectors`() {
        vectors["valid"].asJsonObject["get_conversation_key"].asJsonArray.forEach { item ->
            val vector = item.asJsonObject
            assertContentEquals(
                vector["conversation_key"].asString.hexToByteArray(),
                Nip44.conversationKey(vector["sec1"].asString, vector["pub2"].asString),
            )
        }
    }

    @Test
    fun `message keys match published vectors`() {
        val group = vectors["valid"].asJsonObject["get_message_keys"].asJsonObject
        group["keys"].asJsonArray.forEach { item ->
            val vector = item.asJsonObject
            val keys = Nip44.messageKeys(
                group["conversation_key"].asString.hexToByteArray(),
                vector["nonce"].asString.hexToByteArray(),
            )
            assertContentEquals(vector["chacha_key"].asString.hexToByteArray(), keys.chachaKey)
            assertContentEquals(vector["chacha_nonce"].asString.hexToByteArray(), keys.chachaNonce)
            assertContentEquals(vector["hmac_key"].asString.hexToByteArray(), keys.hmacKey)
        }
    }

    @Test
    fun `padding lengths match published vectors`() {
        vectors["valid"].asJsonObject["calc_padded_len"].asJsonArray.forEach { item ->
            val pair = item.asJsonArray
            assertEquals(pair[1].asLong, Nip44.calcPaddedLen(pair[0].asLong))
        }
    }

    @Test
    fun `encryption and decryption match published vectors in both directions`() {
        vectors["valid"].asJsonObject["encrypt_decrypt"].asJsonArray.forEach { item ->
            val vector = item.asJsonObject
            val key = Nip44.conversationKey(vector["sec1"].asString, NostrCrypto.derivePublicKey(vector["sec2"].asString))
            assertContentEquals(vector["conversation_key"].asString.hexToByteArray(), key)
            val payload = Nip44.encrypt(vector["plaintext"].asString, key, vector["nonce"].asString.hexToByteArray())
            assertEquals(vector["payload"].asString, payload)

            val recipientKey = Nip44.conversationKey(
                vector["sec2"].asString,
                NostrCrypto.derivePublicKey(vector["sec1"].asString),
            )
            assertContentEquals(key, recipientKey)
            assertEquals(vector["plaintext"].asString, Nip44.decrypt(payload, recipientKey))
        }
    }

    @Test
    fun `long and Unicode vectors match payload and plaintext checksums`() {
        vectors["valid"].asJsonObject["encrypt_decrypt_long_msg"].asJsonArray.forEach { item ->
            val vector = item.asJsonObject
            val plaintext = vector["pattern"].asString.repeat(vector["repeat"].asInt)
            val key = vector["conversation_key"].asString.hexToByteArray()
            val payload = Nip44.encrypt(plaintext, key, vector["nonce"].asString.hexToByteArray())

            assertEquals(vector["payload_sha256"].asString, sha256(payload.toByteArray()))
            assertEquals(vector["plaintext_sha256"].asString, sha256(plaintext.toByteArray()))
            assertEquals(plaintext, Nip44.decrypt(payload, key))
        }
    }

    @Test
    fun `extended length prefix vectors match the current specification`() {
        val key = "c41c775356fd92eadc63ff5a0dc1da211b268cbea22316767095b2871ea1412d".hexToByteArray()
        val nonce = "0000000000000000000000000000000000000000000000000000000000000001".hexToByteArray()
        val cases = listOf(
            Triple(65535, "6e1bebca6a8229364a162a72ef064826c4cd7457bf54f190ef782bd9deff3e42", "6d8c2810d1e870fbaa1f0a0937126cca837a15f9260e27060c331d70a3c0bc84"),
            Triple(65536, "bf718b6f653bebc184e1479f1935b8da974d701b893afcf49e701f3e2f9f9c5a", "b7b4edb36ba92e267d322d56d9aebc22e7fa96ff52e3c12adc07f07a43cbc616"),
            Triple(65537, "008ffc88d3c96a9f307524eb361e47c5222a887fc45fa0c1fb8d429c5c23b430", "eeb7c7c5373894ea2c1547cfd3ccb15d5a0b2d619da852e5c79df792dcc9e435"),
        )
        cases.forEach { (length, plaintextHash, payloadHash) ->
            val plaintext = "a".repeat(length)
            val payload = Nip44.encrypt(plaintext, key, nonce)
            assertEquals(plaintextHash, sha256(plaintext.toByteArray()))
            assertEquals(payloadHash, sha256(payload.toByteArray()))
            assertEquals(plaintext, Nip44.decrypt(payload, key))
        }
    }

    @Test
    fun `invalid keys and payloads fail closed`() {
        vectors["invalid"].asJsonObject["get_conversation_key"].asJsonArray.forEach { item ->
            val vector = item.asJsonObject
            assertFailsWith<Exception> { Nip44.conversationKey(vector["sec1"].asString, vector["pub2"].asString) }
        }
        vectors["invalid"].asJsonObject["decrypt"].asJsonArray.forEach { item ->
            val vector = item.asJsonObject
            assertFailsWith<Nip44Exception> {
                Nip44.decrypt(vector["payload"].asString, vector["conversation_key"].asString.hexToByteArray())
            }
        }
    }

    @Test
    fun `local size limits reject empty and oversized messages before encryption`() {
        val key = ByteArray(32) { 1 }
        val nonce = ByteArray(32) { 2 }
        assertFailsWith<Nip44Exception> { Nip44.encrypt("", key, nonce) }
        assertFailsWith<Nip44Exception> { Nip44.encrypt("a".repeat(Nip44.MAX_PLAINTEXT_BYTES + 1), key, nonce) }
    }

    private fun sha256(data: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(data).toHexString()
}
