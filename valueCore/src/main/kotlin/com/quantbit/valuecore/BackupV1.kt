package com.quantbit.valuecore

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.modes.XChaCha20Poly1305
import org.bouncycastle.crypto.params.AEADParameters
import org.bouncycastle.crypto.params.Argon2Parameters
import org.bouncycastle.crypto.params.KeyParameter
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Base64
import java.util.Locale

data class BackupKdf(
    val algorithm: String,
    val memoryKiB: Int,
    val iterations: Int,
    val parallelism: Int,
    val saltLength: Int,
    val keyLength: Int,
    val salt: String,
)

data class BackupCipher(
    val algorithm: String,
    val nonceLength: Int,
    val tagLength: Int,
    val nonce: String,
)

data class BackupFile(
    val version: Int,
    val type: String,
    val chainId: Long,
    val safe: String,
    val owner: String,
    val kdf: BackupKdf,
    val cipher: BackupCipher,
    val ciphertext: String,
)

class BackupException(message: String) : IllegalArgumentException(message)

object BackupV1 {
    const val VERSION = 1
    const val TYPE = "quantbit-safe-backup"
    const val MEMORY_KIB = 65536
    const val ITERATIONS = 3
    const val PARALLELISM = 1
    const val SALT_LENGTH = 16
    const val KEY_LENGTH = 32
    const val NONCE_LENGTH = 24
    const val TAG_LENGTH = 16

    private val random = SecureRandom()
    private val gson = Gson()
    private val prettyGson = GsonBuilder().setPrettyPrinting().create()

    fun parse(json: String): BackupFile {
        val file = gson.fromJson(json, BackupFile::class.java)
            ?: throw BackupException("Invalid backup file")
        validate(file)
        return file
    }

    fun stringify(file: BackupFile): String = prettyGson.toJson(file) + "\n"

    fun aad(file: BackupFile): String = listOf(
        "quantbit-safe-backup-v1",
        file.chainId.toString(),
        file.safe.lowercase(Locale.ROOT),
        file.owner.lowercase(Locale.ROOT),
        file.kdf.algorithm,
        file.kdf.memoryKiB.toString(),
        file.kdf.iterations.toString(),
        file.kdf.parallelism.toString(),
        file.kdf.salt,
        file.cipher.algorithm,
        file.cipher.nonce,
    ).joinToString("\n")

    fun deriveKey(passphrase: String, salt: ByteArray): ByteArray {
        val normalized = Normalizer.normalize(passphrase, Normalizer.Form.NFKC)
        val parameters = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withSalt(salt)
            .withParallelism(PARALLELISM)
            .withIterations(ITERATIONS)
            .withMemoryAsKB(MEMORY_KIB)
            .withVersion(Argon2Parameters.ARGON2_VERSION_13)
            .build()
        val generator = Argon2BytesGenerator()
        generator.init(parameters)
        val key = ByteArray(KEY_LENGTH)
        generator.generateBytes(normalized.toByteArray(Charsets.UTF_8), key, 0, key.size)
        return key
    }

    fun create(
        seed: ByteArray,
        passphrase: String,
        chainId: Long,
        safe: String,
        owner: String,
        salt: ByteArray? = null,
        nonce: ByteArray? = null,
    ): BackupFile {
        require(seed.size == 32) { "Seed must be 32 bytes" }
        val saltBytes = salt ?: randomBytes(SALT_LENGTH)
        val nonceBytes = nonce ?: randomBytes(NONCE_LENGTH)
        val header = BackupFile(
            version = VERSION,
            type = TYPE,
            chainId = chainId,
            safe = safe.lowercase(Locale.ROOT),
            owner = owner.lowercase(Locale.ROOT),
            kdf = BackupKdf(
                algorithm = "argon2id",
                memoryKiB = MEMORY_KIB,
                iterations = ITERATIONS,
                parallelism = PARALLELISM,
                saltLength = SALT_LENGTH,
                keyLength = KEY_LENGTH,
                salt = Base64.getEncoder().encodeToString(saltBytes),
            ),
            cipher = BackupCipher(
                algorithm = "xchacha20-poly1305",
                nonceLength = NONCE_LENGTH,
                tagLength = TAG_LENGTH,
                nonce = Base64.getEncoder().encodeToString(nonceBytes),
            ),
            ciphertext = "",
        )
        val key = deriveKey(passphrase, saltBytes)
        val ciphertext = encrypt(seed, key, nonceBytes, aad(header))
        return header.copy(ciphertext = Base64.getEncoder().encodeToString(ciphertext))
    }

    fun open(file: BackupFile, passphrase: String): ByteArray {
        validate(file)
        val salt = Base64.getDecoder().decode(file.kdf.salt)
        val nonce = Base64.getDecoder().decode(file.cipher.nonce)
        val ciphertext = Base64.getDecoder().decode(file.ciphertext)
        val key = deriveKey(passphrase, salt)
        return decrypt(ciphertext, key, nonce, aad(file))
    }

    private fun validate(file: BackupFile) {
        if (file.version != VERSION || file.type != TYPE) throw BackupException("Unsupported backup version")
        if (file.kdf.algorithm != "argon2id" || file.cipher.algorithm != "xchacha20-poly1305") {
            throw BackupException("Unsupported backup cryptography")
        }
        if (!file.safe.matches(ADDRESS) || !file.owner.matches(ADDRESS)) {
            throw BackupException("Invalid backup address")
        }
        val salt = Base64.getDecoder().decode(file.kdf.salt)
        val nonce = Base64.getDecoder().decode(file.cipher.nonce)
        if (salt.size != SALT_LENGTH) throw BackupException("Invalid backup salt")
        if (nonce.size != NONCE_LENGTH) throw BackupException("Invalid backup nonce")
        if (file.ciphertext.isBlank()) throw BackupException("Missing ciphertext")
    }

    private fun encrypt(plaintext: ByteArray, key: ByteArray, nonce: ByteArray, aad: String): ByteArray {
        val cipher = XChaCha20Poly1305()
        cipher.init(true, AEADParameters(KeyParameter(key), 128, nonce, aad.toByteArray(Charsets.UTF_8)))
        val output = ByteArray(cipher.getOutputSize(plaintext.size))
        var length = cipher.processBytes(plaintext, 0, plaintext.size, output, 0)
        length += cipher.doFinal(output, length)
        return output.copyOf(length)
    }

    private fun decrypt(ciphertext: ByteArray, key: ByteArray, nonce: ByteArray, aad: String): ByteArray {
        return try {
            val cipher = XChaCha20Poly1305()
            cipher.init(false, AEADParameters(KeyParameter(key), 128, nonce, aad.toByteArray(Charsets.UTF_8)))
            val output = ByteArray(cipher.getOutputSize(ciphertext.size))
            var length = cipher.processBytes(ciphertext, 0, ciphertext.size, output, 0)
            length += cipher.doFinal(output, length)
            output.copyOf(length)
        } catch (_: Exception) {
            throw BackupException("Backup authentication failed")
        }
    }

    private fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    private val ADDRESS = Regex("^0x[0-9a-fA-F]{40}$")
}
