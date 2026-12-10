package com.quantbit.valuecore

import com.google.gson.Gson
import com.google.gson.JsonParser
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackupVectorTest {
    private val gson = Gson()

    @Test
    fun backupVectorsRoundTrip() {
        val root = JsonParser.parseString(resource("/generated/spec/vectors/backup-v1.json")).asJsonObject
        for (element in root.getAsJsonArray("vectors")) {
            val vector = element.asJsonObject
            val passphrase = vector.get("passphrase").asString
            val file = gson.fromJson(vector.getAsJsonObject("header"), BackupFile::class.java)
                .copy(ciphertext = vector.get("ciphertext").asString)

            assertEquals(vector.get("aad").asString, BackupV1.aad(file))
            val key = BackupV1.deriveKey(passphrase, Base64.getDecoder().decode(file.kdf.salt))
            assertEquals(vector.get("derivedKey").asString, Hex.encode0x(key))

            val seed = BackupV1.open(file, passphrase)
            assertEquals(vector.get("seed").asString, Hex.encode0x(seed))

            val created = BackupV1.create(
                seed = seed,
                passphrase = passphrase,
                chainId = file.chainId,
                safe = file.safe,
                owner = file.owner,
                salt = Base64.getDecoder().decode(file.kdf.salt),
                nonce = Base64.getDecoder().decode(file.cipher.nonce),
            )
            assertEquals(vector.get("ciphertext").asString, created.ciphertext)
        }
    }

    @Test
    fun aChangedHeaderFailsAuthentication() {
        val root = JsonParser.parseString(resource("/generated/spec/vectors/backup-v1.json")).asJsonObject
        val vector = root.getAsJsonArray("vectors")[0].asJsonObject
        val file = gson.fromJson(vector.getAsJsonObject("header"), BackupFile::class.java)
            .copy(ciphertext = vector.get("ciphertext").asString, safe = "0x9999999999999999999999999999999999999999")

        assertFailsWith<BackupException> { BackupV1.open(file, vector.get("passphrase").asString) }
    }

    @Test
    fun parseAndStringifyRoundTrip() {
        val file = BackupV1.create(
            seed = ByteArray(32) { it.toByte() },
            passphrase = "test passphrase",
            chainId = 46630,
            safe = "0x1111111111111111111111111111111111111111",
            owner = "0x2222222222222222222222222222222222222222",
        )
        assertEquals(file, BackupV1.parse(BackupV1.stringify(file)))
    }

    private fun resource(path: String): String =
        checkNotNull(javaClass.getResourceAsStream(path)) { "missing vector $path" }
            .bufferedReader()
            .use { it.readText() }
}
