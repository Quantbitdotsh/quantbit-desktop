package com.quantbit.desktop.vault

data class VaultToken(
    val address: String,
    val symbol: String,
    val decimals: Int,
)

data class VaultConfig(
    val rpcUrl: String,
    val factory: String = "",
    val tokens: List<VaultToken> = emptyList(),
    val chainId: Long = 46630,
) {
    companion object {
        fun fromSystemProperties(): VaultConfig {
            val rpc = System.getProperty("quantbit.vault.rpc")
                ?: System.getenv("QUANTBIT_VAULT_RPC")
                ?: ""
            val factory = System.getProperty("quantbit.vault.factory")
                ?: System.getenv("QUANTBIT_VAULT_FACTORY")
                ?: ""
            val rawTokens = System.getProperty("quantbit.vault.tokens")
                ?: System.getenv("QUANTBIT_VAULT_TOKENS")
                ?: ""
            val tokens = rawTokens.split(',').mapNotNull { entry ->
                val parts = entry.trim().split(':')
                if (parts.size != 3) return@mapNotNull null
                val decimals = parts[2].toIntOrNull() ?: return@mapNotNull null
                VaultToken(parts[0], parts[1], decimals)
            }
            return VaultConfig(rpcUrl = rpc, factory = factory, tokens = tokens)
        }
    }
}
