package com.quantbit.desktop.vault

import java.math.BigInteger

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
    val deployBlock: BigInteger? = null,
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
            val rawDeployBlock = System.getProperty("quantbit.vault.deployBlock")
                ?: System.getenv("QUANTBIT_VAULT_DEPLOY_BLOCK")
                ?: ""
            val tokens = rawTokens.split(',').mapNotNull { entry ->
                val parts = entry.trim().split(':')
                if (parts.size != 3) return@mapNotNull null
                val decimals = parts[2].toIntOrNull() ?: return@mapNotNull null
                VaultToken(parts[0], parts[1], decimals)
            }
            val deployBlock = rawDeployBlock.takeIf { it.isNotBlank() }?.let { value ->
                runCatching {
                    if (value.startsWith("0x")) BigInteger(value.removePrefix("0x"), 16) else BigInteger(value)
                }.getOrNull()
            }
            return VaultConfig(rpcUrl = rpc, factory = factory, tokens = tokens, deployBlock = deployBlock)
        }
    }
}
