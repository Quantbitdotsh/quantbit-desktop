package com.quantbit.desktop.identity

import com.bitchat.android.nostr.NostrCrypto
import com.bitchat.android.nostr.NostrIdentity
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

interface IdentityStore {
    fun loadOrCreate(): NostrIdentity
    fun clear(): Boolean
}

class DpapiIdentityStore internal constructor(
    private val identityFile: Path,
    private val codec: SecureBlobCodec,
) : IdentityStore {
    constructor(identityFile: Path) : this(identityFile, WindowsDpapi())
    private val temporaryFile = identityFile.resolveSibling("${identityFile.fileName}.tmp")
    private val lockFile = identityFile.resolveSibling("${identityFile.fileName}.lock")

    override fun loadOrCreate(): NostrIdentity = locked {
        if (Files.exists(identityFile)) readIdentity()
        else writeIdentity(NostrIdentity.generate())
    }

    override fun clear(): Boolean = try {
        locked {
            Files.deleteIfExists(identityFile)
            Files.deleteIfExists(temporaryFile)
            !Files.exists(identityFile)
        }
    } catch (_: Exception) {
        false
    }

    private fun readIdentity(): NostrIdentity = try {
        val encoded = Files.readString(identityFile)
        require(encoded.startsWith("1:")) { "Unsupported identity format" }
        val protectedBytes = Base64.getDecoder().decode(encoded.substring(2))
        val plaintext = codec.unprotect(protectedBytes)
        try {
            val json = JsonParser.parseString(String(plaintext, Charsets.UTF_8)).asJsonObject
            val privateKey = json.get("privateKey").asString
            val expectedPublicKey = json.get("publicKey").asString
            val createdAt = json.get("createdAt").asLong
            require(NostrCrypto.isValidPrivateKey(privateKey)) { "Invalid stored identity" }
            val identity = NostrIdentity.fromPrivateKey(privateKey)
            require(identity.publicKeyHex == expectedPublicKey) { "Identity mismatch" }
            identity.copy(createdAt = createdAt)
        } finally {
            plaintext.fill(0)
            protectedBytes.fill(0)
        }
    } catch (_: Exception) {
        throw IdentityStoreException(IdentityStoreFailure.CORRUPTED)
    }

    private fun writeIdentity(identity: NostrIdentity): NostrIdentity {
        val json = JsonObject().apply {
            addProperty("privateKey", identity.privateKeyHex)
            addProperty("publicKey", identity.publicKeyHex)
            addProperty("createdAt", identity.createdAt)
        }
        val plaintext = json.toString().toByteArray(Charsets.UTF_8)
        try {
            val protectedBytes = codec.protect(plaintext)
            val encoded = "1:" + Base64.getEncoder().encodeToString(protectedBytes)
            Files.writeString(
                temporaryFile,
                encoded,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE,
            )
            try {
                Files.move(
                    temporaryFile,
                    identityFile,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporaryFile, identityFile, StandardCopyOption.REPLACE_EXISTING)
            }
            protectedBytes.fill(0)
            return identity
        } finally {
            plaintext.fill(0)
        }
    }

    private fun <T> locked(action: () -> T): T = synchronized(locks.computeIfAbsent(identityFile.toAbsolutePath()) { Any() }) {
        try {
            Files.createDirectories(identityFile.parent)
            FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE).use { channel ->
                channel.lock().use { action() }
            }
        } catch (_: IOException) {
            throw IdentityStoreException(IdentityStoreFailure.IO_ERROR)
        }
    }

    private companion object {
        val locks = ConcurrentHashMap<Path, Any>()
    }
}

enum class IdentityStoreFailure {
    CORRUPTED,
    DPAPI_FAILED,
    IO_ERROR,
}

class IdentityStoreException(val failure: IdentityStoreFailure) : Exception(failure.name)
