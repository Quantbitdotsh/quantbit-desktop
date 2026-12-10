package com.quantbit.valuecore

import com.google.gson.JsonParser
import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SigningTest {
    @Test
    fun eip712SignatureMatchesTheVector() {
        val root = JsonParser.parseString(resource("/generated/spec/vectors/eip712.json")).asJsonObject
        val privateKey = Hex.decode(root.get("privateKey").asString)
        val vector = root.getAsJsonArray("vectors")[0].asJsonObject
        val message = vector.getAsJsonObject("message")

        val digest = Eip712.voucherDigest(
            token = message.get("token").asString,
            amount = BigInteger(message.get("amount").asString),
            recipient = message.get("recipient").asString,
            deadline = BigInteger(message.get("deadline").asString),
            nonce = Hex.decode(message.get("nonce").asString),
            transferCodeHash = Hex.decode(message.get("transferCodeHash").asString),
            chainId = root.getAsJsonObject("domain").get("chainId").asLong,
        )

        val signature = Secp256k1.signHash(digest, privateKey)
        assertEquals(vector.get("signature").asString, Hex.encode0x(signature.bytes65()))
        assertTrue(
            Secp256k1.address(privateKey).equals(root.get("signer").asString, ignoreCase = true),
            "address mismatch",
        )
    }

    @Test
    fun eip1559TransactionMatchesViem() {
        val privateKey = Hex.decode("0x59c6995e998f97a5a0044966f0945389dc9e86dae88c7a8412f4603b6b78690d")
        val signed = Eip1559.sign(
            TransactionRequest(
                chainId = 46630,
                nonce = BigInteger.valueOf(7),
                maxPriorityFeePerGas = BigInteger.valueOf(1_000_000_000),
                maxFeePerGas = BigInteger.valueOf(2_000_000_000),
                gasLimit = BigInteger.valueOf(21_000),
                to = "0x3C44CdDdB6a900fa2b585dd299e03d12FA4293BC",
                value = BigInteger.valueOf(123_456_789),
                data = ByteArray(0),
            ),
            privateKey,
        )

        assertEquals(
            "0x02f87082b62607843b9aca008477359400825208943c44cdddb6a900fa2b585dd299e03d12fa4293bc84075bcd1580c001a0805c3f40dce7c4e4013f4f8b099ea0425c8820e3a5d2712570c587eb6f9bd26ba013fbbbc409fe1c8fdc38d41dbcfcc2e18a6f69a923f8172331436d220b6b1e81",
            Hex.encode0x(signed.raw),
        )
        assertEquals(
            "0x8ac111351a1950545acd441320f8f55aa88a3d429a5fd61f47e5d128b0cae887",
            Hex.encode0x(signed.hash),
        )
    }

    @Test
    fun decodesTheSignedTransactionFields() {
        val raw = Hex.decode(
            "0x02f87082b62607843b9aca008477359400825208943c44cdddb6a900fa2b585dd299e03d12fa4293bc84075bcd1580c001a0805c3f40dce7c4e4013f4f8b099ea0425c8820e3a5d2712570c587eb6f9bd26ba013fbbbc409fe1c8fdc38d41dbcfcc2e18a6f69a923f8172331436d220b6b1e81",
        )

        val decoded = Eip1559.decode(raw)

        assertEquals(46630L, decoded.chainId)
        assertEquals(BigInteger.valueOf(7), decoded.nonce)
        assertEquals("0x3c44cdddb6a900fa2b585dd299e03d12fa4293bc", decoded.to)
        assertEquals(BigInteger.valueOf(123_456_789), decoded.value)
        assertEquals(0, decoded.data.size)
    }

    private fun resource(path: String): String =
        checkNotNull(javaClass.getResourceAsStream(path)) { "missing vector $path" }
            .bufferedReader()
            .use { it.readText() }
}
