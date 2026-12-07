package com.quantbit.desktop.identity

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure

internal interface SecureBlobCodec {
    fun protect(data: ByteArray): ByteArray
    fun unprotect(data: ByteArray): ByteArray
}

internal class WindowsDpapi : SecureBlobCodec {
    private val crypt32 by lazy { Native.load("crypt32", Crypt32::class.java) }
    private val kernel32 by lazy { Native.load("kernel32", Kernel32::class.java) }

    init {
        require(System.getProperty("os.name").startsWith("Windows")) {
            "DPAPI is only available on Windows"
        }
    }

    override fun protect(data: ByteArray): ByteArray = transform(data, protect = true)

    override fun unprotect(data: ByteArray): ByteArray = transform(data, protect = false)

    private fun transform(data: ByteArray, protect: Boolean): ByteArray {
        require(data.isNotEmpty()) { "DPAPI input cannot be empty" }
        val input = DataBlob(data)
        val output = DataBlob()
        val accepted = if (protect) {
            crypt32.CryptProtectData(input, null, null, null, null, UI_FORBIDDEN, output)
        } else {
            crypt32.CryptUnprotectData(input, null, null, null, null, UI_FORBIDDEN, output)
        }
        return try {
            if (!accepted) throw IdentityStoreException(IdentityStoreFailure.DPAPI_FAILED)
            output.bytes()
        } finally {
            output.clear()
            output.pbData?.let(kernel32::LocalFree)
            input.clear()
        }
    }

    internal class DataBlob : Structure {
        @JvmField var cbData: Int = 0
        @JvmField var pbData: Pointer? = null

        constructor()

        constructor(data: ByteArray) {
            cbData = data.size
            pbData = Memory(data.size.toLong()).apply {
                write(0, data, 0, data.size)
            }
        }

        override fun getFieldOrder(): List<String> = listOf("cbData", "pbData")

        fun bytes(): ByteArray {
            val pointer = pbData ?: throw IdentityStoreException(IdentityStoreFailure.DPAPI_FAILED)
            if (cbData <= 0) throw IdentityStoreException(IdentityStoreFailure.DPAPI_FAILED)
            return pointer.getByteArray(0, cbData)
        }

        override fun clear() {
            pbData?.setMemory(0, cbData.toLong(), 0)
        }
    }

    internal interface Crypt32 : Library {
        fun CryptProtectData(
            input: DataBlob,
            description: String?,
            entropy: Pointer?,
            reserved: Pointer?,
            prompt: Pointer?,
            flags: Int,
            output: DataBlob,
        ): Boolean

        fun CryptUnprotectData(
            input: DataBlob,
            description: String?,
            entropy: Pointer?,
            reserved: Pointer?,
            prompt: Pointer?,
            flags: Int,
            output: DataBlob,
        ): Boolean
    }

    internal interface Kernel32 : Library {
        fun LocalFree(pointer: Pointer): Pointer?
    }

    private companion object {
        const val UI_FORBIDDEN = 0x1
    }
}
