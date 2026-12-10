package com.quantbit.valuecore

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SecretStoreTest {
    private val codec = object : SecretCodec {
        override fun protect(data: ByteArray): ByteArray = data.map { (it.toInt() xor 0x5a).toByte() }.toByteArray()
        override fun unprotect(data: ByteArray): ByteArray = protect(data)
    }

    @Test
    fun writesReadsAndDeletes() {
        val directory = Files.createTempDirectory("quantbit-secret")
        val store = DpapiSecretStore(directory, codec)
        val secret = ByteArray(32) { it.toByte() }

        store.write("evm-key", secret)
        assertContentEquals(secret, store.read("evm-key"))
        assertTrue(Files.readString(directory.resolve("evm-key.secret")).startsWith("1:"))
        assertEquals(true, store.delete("evm-key"))
        assertNull(store.read("evm-key"))
    }

    @Test
    fun corruptFilesFailClosed() {
        val directory = Files.createTempDirectory("quantbit-secret")
        Files.writeString(directory.resolve("otp-seed.secret"), "2:not-our-format")
        val store = DpapiSecretStore(directory, codec)

        val failure = assertFailsWith<SecretStoreException> { store.read("otp-seed") }
        assertEquals(SecretStoreFailure.CORRUPTED, failure.failure)
    }

    @Test
    fun invalidNamesAreRejected() {
        val store = DpapiSecretStore(Files.createTempDirectory("quantbit-secret"), codec)
        assertFailsWith<IllegalArgumentException> { store.read("../escape") }
    }

    @Test
    fun windowsDpapiRoundTripsAndStoreFailsClosed() {
        if (!System.getProperty("os.name").startsWith("Windows")) return
        val codec = WindowsDpapiCodec()
        val secret = ByteArray(32) { (it * 7).toByte() }
        assertContentEquals(secret, codec.unprotect(codec.protect(secret)))

        val directory = Files.createTempDirectory("quantbit-dpapi")
        val store = DpapiSecretStore(directory, codec)
        store.write("seed", secret)
        assertContentEquals(secret, store.read("seed"))

        Files.writeString(directory.resolve("seed.secret"), "1:AAAA")
        val failure = assertFailsWith<SecretStoreException> { store.read("seed") }
        assertEquals(SecretStoreFailure.CORRUPTED, failure.failure)
    }

}
