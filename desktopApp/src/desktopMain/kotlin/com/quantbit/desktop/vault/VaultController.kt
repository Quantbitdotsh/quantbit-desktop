package com.quantbit.desktop.vault

import com.quantbit.valuecore.Abi
import com.quantbit.valuecore.BackupV1
import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.JsonRpcClient
import com.quantbit.valuecore.Keccak
import com.quantbit.valuecore.OtpChain
import java.io.File
import java.math.BigInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VaultBalance(val symbol: String, val amount: BigInteger)

sealed interface VaultState {
    data object NoConfig : VaultState
    data object Locked : VaultState
    data class Unlocked(
        val safe: String,
        val owner: String,
        val proofsRemaining: Int,
        val otpHead: String,
        val balances: List<VaultBalance>,
        val seed: ByteArray,
    ) : VaultState
    data object Error : VaultState
}

class VaultController(private val config: VaultConfig) {
    private val _state = MutableStateFlow<VaultState>(
        if (config.rpcUrl.isBlank()) VaultState.NoConfig else VaultState.Locked,
    )
    val state: StateFlow<VaultState> = _state.asStateFlow()

    fun unlock(path: String, passphrase: String) {
        if (config.rpcUrl.isBlank()) {
            _state.value = VaultState.NoConfig
            return
        }
        try {
            val backupFile = File(path)
            require(backupFile.isFile) { "Backup file does not exist" }
            val backup = BackupV1.parse(backupFile.readText())
            require(backup.chainId == config.chainId) { "Backup chain does not match" }
            val seed = BackupV1.open(backup, passphrase)
            val rpc = JsonRpcClient(config.rpcUrl)
            val headHex = rpc.storageAt(backup.safe, "0x1")
            val head = Hex.decode(headHex)
            val position = OtpChain.resync(seed, head) ?: error("Backup does not match this Safe")
            val balances = config.tokens.map { token ->
                VaultBalance(token.symbol, readReceiptBalance(rpc, backup.safe, token.address))
            }
            _state.value = VaultState.Unlocked(
                safe = backup.safe,
                owner = backup.owner,
                proofsRemaining = position,
                otpHead = Hex.encode0x(head),
                balances = balances,
                seed = seed,
            )
        } catch (_: Exception) {
            _state.value = VaultState.Error
        }
    }

    fun lock() {
        if (config.rpcUrl.isNotBlank()) _state.value = VaultState.Locked
    }

    private fun readReceiptBalance(rpc: JsonRpcClient, safe: String, token: String): BigInteger {
        val data = Hex.encode0x(selector("getReceiptBalance(address)") + Abi.address(token))
        val result = rpc.call(safe, data)
        return BigInteger(result.removePrefix("0x").ifEmpty { "0" }, 16)
    }

    private fun selector(signature: String): ByteArray =
        Keccak.hash256(signature.toByteArray(Charsets.UTF_8)).copyOfRange(0, 4)
}
