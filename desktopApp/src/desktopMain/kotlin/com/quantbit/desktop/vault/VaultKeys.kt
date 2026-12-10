package com.quantbit.desktop.vault

import com.quantbit.desktop.LocalDataDirectory
import com.quantbit.valuecore.DpapiSecretStore
import com.quantbit.valuecore.SecretStore
import java.security.SecureRandom

interface VaultKeyStore {
    fun loadOrCreate(): ByteArray
}

class DpapiVaultKeyStore(
    private val secrets: SecretStore = DpapiSecretStore(LocalDataDirectory.vaultDirectory),
) : VaultKeyStore {
    override fun loadOrCreate(): ByteArray {
        secrets.read(KEY_NAME)?.let { return it }
        val key = ByteArray(32)
        SecureRandom().nextBytes(key)
        secrets.write(KEY_NAME, key)
        return key
    }

    private companion object {
        const val KEY_NAME = "evm-key"
    }
}
