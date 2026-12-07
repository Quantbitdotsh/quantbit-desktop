package com.quantbit.desktop.identity

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class DpapiIdentityStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val identityFile
        get() = temporaryFolder.root.resolve("identity-v1.bin").toPath()

    @Test
    fun `identity survives reload without plaintext private key on disk`() {
        val first = DpapiIdentityStore(identityFile).loadOrCreate()
        val stored = Files.readString(identityFile)

        assertFalse(stored.contains(first.privateKeyHex))
        assertTrue(stored.startsWith("1:"))

        val restored = DpapiIdentityStore(identityFile).loadOrCreate()
        assertEquals(first.privateKeyHex, restored.privateKeyHex)
        assertEquals(first.publicKeyHex, restored.publicKeyHex)
        assertEquals(first.createdAt, restored.createdAt)

        assertTrue(DpapiIdentityStore(identityFile).clear())
        assertFalse(Files.exists(identityFile))
        val replacement = DpapiIdentityStore(identityFile).loadOrCreate()
        assertNotEquals(first.privateKeyHex, replacement.privateKeyHex)
    }

    @Test
    fun `corrupt identity fails closed instead of creating a replacement`() {
        Files.writeString(identityFile, "not-a-dpapi-blob")

        val error = assertFailsWith<IdentityStoreException> {
            DpapiIdentityStore(identityFile).loadOrCreate()
        }

        assertEquals(IdentityStoreFailure.CORRUPTED, error.failure)
        assertEquals("not-a-dpapi-blob", Files.readString(identityFile))
    }

    @Test
    fun `concurrent loads create one identity`() {
        val executor = java.util.concurrent.Executors.newFixedThreadPool(4)
        try {
            val identities = executor.invokeAll(
                (1..4).map {
                    java.util.concurrent.Callable {
                        DpapiIdentityStore(identityFile).loadOrCreate()
                    }
                },
            ).map { it.get() }

            assertEquals(1, identities.map { it.publicKeyHex }.toSet().size)
            assertEquals(1, identities.map { it.privateKeyHex }.toSet().size)
        } finally {
            executor.shutdownNow()
        }
    }
}
