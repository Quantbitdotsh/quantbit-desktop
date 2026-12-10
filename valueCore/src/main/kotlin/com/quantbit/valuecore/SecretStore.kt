package com.quantbit.valuecore

import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

interface SecretStore {
    fun read(name: String): ByteArray?
    fun write(name: String, secret: ByteArray)
    fun delete(name: String): Boolean
}

interface SecretCodec {
    fun protect(data: ByteArray): ByteArray
    fun unprotect(data: ByteArray): ByteArray
}

enum class SecretStoreFailure {
    CORRUPTED,
    DPAPI_FAILED,
    IO_ERROR,
}

class SecretStoreException(val failure: SecretStoreFailure) : Exception(failure.name)

class InMemorySecretStore : SecretStore {
    private val values = mutableMapOf<String, ByteArray>()

    override fun read(name: String): ByteArray? = values[name]?.copyOf()

    override fun write(name: String, secret: ByteArray) {
        values[name] = secret.copyOf()
    }

    override fun delete(name: String): Boolean = values.remove(name) != null
}

class DpapiSecretStore internal constructor(
    private val directory: Path,
    private val codec: SecretCodec,
) : SecretStore {
    constructor(directory: Path) : this(directory, WindowsDpapiCodec())

    override fun read(name: String): ByteArray? = synchronized(lockFor(name)) {
        val file = fileFor(name)
        if (!Files.exists(file)) return null
        val protectedBytes: ByteArray
        try {
            val encoded = Files.readString(file)
            require(encoded.startsWith("1:")) { "Unsupported secret format" }
            protectedBytes = Base64.getDecoder().decode(encoded.substring(2))
        } catch (_: Exception) {
            throw SecretStoreException(SecretStoreFailure.CORRUPTED)
        }
        try {
            codec.unprotect(protectedBytes)
        } catch (_: Exception) {
            throw SecretStoreException(SecretStoreFailure.CORRUPTED)
        } finally {
            protectedBytes.fill(0)
        }
    }

    override fun write(name: String, secret: ByteArray) {
        synchronized(lockFor(name)) {
        val file = fileFor(name)
        val temporary = file.resolveSibling("${file.fileName}.tmp")
        val lockFile = file.resolveSibling("${file.fileName}.lock")
        try {
            Files.createDirectories(directory)
            FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE).use { channel ->
                channel.lock().use {
                    val protectedBytes = try {
                        codec.protect(secret)
                    } catch (error: SecretStoreException) {
                        throw error
                    } catch (_: Exception) {
                        throw SecretStoreException(SecretStoreFailure.DPAPI_FAILED)
                    }
                    try {
                        val encoded = "1:" + Base64.getEncoder().encodeToString(protectedBytes)
                        Files.writeString(
                            temporary,
                            encoded,
                            StandardOpenOption.CREATE,
                            StandardOpenOption.TRUNCATE_EXISTING,
                            StandardOpenOption.WRITE,
                        )
                        try {
                            Files.move(
                                temporary,
                                file,
                                StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING,
                            )
                        } catch (_: AtomicMoveNotSupportedException) {
                            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING)
                        }
                    } finally {
                        protectedBytes.fill(0)
                    }
                }
            }
        } catch (error: SecretStoreException) {
            throw error
        } catch (_: IOException) {
            throw SecretStoreException(SecretStoreFailure.IO_ERROR)
        }
        }
    }

    override fun delete(name: String): Boolean = synchronized(lockFor(name)) {
        try {
            Files.deleteIfExists(fileFor(name))
            true
        } catch (_: IOException) {
            false
        }
    }

    private fun fileFor(name: String): Path {
        require(NAME.matches(name)) { "Invalid secret name" }
        return directory.resolve("$name.secret")
    }

    private fun lockFor(name: String): Any =
        locks.computeIfAbsent(fileFor(name).toAbsolutePath()) { Any() }

    private companion object {
        val locks = ConcurrentHashMap<Path, Any>()
        val NAME = Regex("^[a-z0-9-]+$")
    }
}
