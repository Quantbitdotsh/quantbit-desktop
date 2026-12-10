package com.quantbit.valuecore

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class VectorTest {
    @Test
    fun vectorsArePresent() {
        for (name in listOf("commit-hashes.json", "eip712.json", "otp-chain.json", "backup-v1.json", "storage-layout.json")) {
            assertNotNull(javaClass.getResourceAsStream("/generated/spec/vectors/$name"), "missing $name")
        }
    }

    @Test
    fun commitHashesMatchTheVectors() {
        val root = json("/generated/spec/vectors/commit-hashes.json")
        val actions = root.getAsJsonObject("actions")

        assertAction(actions, "deposit") { values ->
            CommitHashes.deposit(
                Hex.decode(values[1].asString),
                values[2].asString,
                BigInteger(values[3].asString),
            )
        }
        assertAction(actions, "withdraw") { values ->
            CommitHashes.withdraw(
                Hex.decode(values[1].asString),
                values[2].asString,
                BigInteger(values[3].asString),
            )
        }
        assertAction(actions, "transfer") { values ->
            CommitHashes.transfer(
                Hex.decode(values[1].asString),
                BigInteger(values[2].asString),
                values[3].asString,
                values[4].asString,
                BigInteger(values[5].asString),
            )
        }
        assertAction(actions, "recharge") { values ->
            CommitHashes.recharge(Hex.decode(values[1].asString), Hex.decode(values[2].asString))
        }
        assertAction(actions, "fundAirBudget") { values ->
            CommitHashes.fundAirBudget(
                Hex.decode(values[1].asString),
                values[2].asString,
                BigInteger(values[3].asString),
            )
        }
        assertAction(actions, "reclaimAirBudget") { values ->
            CommitHashes.reclaimAirBudget(Hex.decode(values[1].asString), values[2].asString)
        }
    }

    @Test
    fun otpChainMatchesTheVectors() {
        val vectors = json("/generated/spec/vectors/otp-chain.json").getAsJsonArray("vectors")
        for (vector in vectors) {
            val seed = Hex.decode(vector.asJsonObject.get("seed").asString)
            assertEquals(vector.asJsonObject.get("H100").asString, Hex.encode0x(OtpChain.head(seed)))
            assertEquals(vector.asJsonObject.get("H99").asString, Hex.encode0x(OtpChain.proof(seed, 99)))
        }
    }

    @Test
    fun eip712DigestMatchesTheVector() {
        val root = json("/generated/spec/vectors/eip712.json")
        val chainId = root.getAsJsonObject("domain").get("chainId").asLong
        val vector = root.getAsJsonArray("vectors")[0].asJsonObject
        val message = vector.getAsJsonObject("message")

        val digest = Eip712.voucherDigest(
            token = message.get("token").asString,
            amount = BigInteger(message.get("amount").asString),
            recipient = message.get("recipient").asString,
            deadline = BigInteger(message.get("deadline").asString),
            nonce = Hex.decode(message.get("nonce").asString),
            transferCodeHash = Hex.decode(message.get("transferCodeHash").asString),
            chainId = chainId,
        )

        assertEquals(vector.get("digest").asString, Hex.encode0x(digest))
    }

    private fun assertAction(
        actions: JsonObject,
        name: String,
        compute: (com.google.gson.JsonArray) -> ByteArray,
    ) {
        val action = actions.getAsJsonObject(name)
        val values = action.getAsJsonArray("values")
        assertEquals(action.get("hash").asString, Hex.encode0x(compute(values)), name)
    }

    private fun json(path: String): JsonObject =
        JsonParser.parseString(resource(path)).asJsonObject

    private fun resource(path: String): String =
        checkNotNull(javaClass.getResourceAsStream(path)) { "missing vector $path" }
            .bufferedReader()
            .use { it.readText() }
}
