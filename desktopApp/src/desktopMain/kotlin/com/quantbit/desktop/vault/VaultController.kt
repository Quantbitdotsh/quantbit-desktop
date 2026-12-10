package com.quantbit.desktop.vault

import com.quantbit.valuecore.Abi
import com.quantbit.valuecore.BackupV1
import com.quantbit.valuecore.Eip1559
import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.JsonRpcClient
import com.quantbit.valuecore.Keccak
import com.quantbit.valuecore.OtpChain
import com.quantbit.valuecore.Secp256k1
import com.quantbit.valuecore.TransactionRequest
import java.io.File
import java.math.BigInteger
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VaultBalance(val symbol: String, val amount: BigInteger)

sealed interface VaultState {
    data object NoConfig : VaultState
    data object Locked : VaultState
    data class Created(
        val safe: String,
        val owner: String,
        val backupPath: String,
        val seed: ByteArray,
    ) : VaultState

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

class VaultController(
    private val config: VaultConfig,
    private val keyStore: VaultKeyStore = DpapiVaultKeyStore(),
) {
    private val _state = MutableStateFlow<VaultState>(
        if (config.rpcUrl.isBlank() || config.factory.isBlank()) VaultState.NoConfig else VaultState.Locked,
    )
    val state: StateFlow<VaultState> = _state.asStateFlow()

    fun walletAddress(): String = Secp256k1.address(keyStore.loadOrCreate())

    fun createSafe(backupPath: String, passphrase: String) {
        if (config.rpcUrl.isBlank() || config.factory.isBlank()) {
            _state.value = VaultState.NoConfig
            return
        }
        if (passphrase.length < 12 || backupPath.isBlank()) {
            _state.value = VaultState.Error
            return
        }
        try {
            val key = keyStore.loadOrCreate()
            val owner = Secp256k1.address(key)
            val rpc = JsonRpcClient(config.rpcUrl)
            val seed = ByteArray(32).also(SecureRandom()::nextBytes)
            val head = OtpChain.head(seed)
            val createData = call("createSafe(bytes32)", Abi.bytes32(head))
            val fees = rpc.refreshFees().value
            val signed = Eip1559.sign(
                TransactionRequest(
                    chainId = config.chainId,
                    nonce = rpc.transactionCount(owner),
                    maxPriorityFeePerGas = fees.maxPriorityFeePerGas,
                    maxFeePerGas = fees.maxFeePerGas,
                    gasLimit = BigInteger.valueOf(3_000_000),
                    to = config.factory,
                    value = BigInteger.ZERO,
                    data = Hex.decode(createData),
                ),
                key,
            )
            val hash = rpc.sendRawTransaction(Hex.encode0x(signed.raw))
            waitForReceipt(rpc, hash)
            val safe = readAddress(rpc, config.factory, call("getSafe(address)", Abi.address(owner)))
            require(safe != ZERO_ADDRESS) { "Safe was not created" }
            val backup = BackupV1.create(seed, passphrase, config.chainId, safe, owner)
            File(backupPath).writeText(BackupV1.stringify(backup))
            _state.value = VaultState.Created(safe, owner, backupPath, seed)
        } catch (_: Exception) {
            _state.value = VaultState.Error
        }
    }

    fun confirmBackup(passphrase: String) {
        val created = _state.value as? VaultState.Created ?: return
        try {
            val backup = BackupV1.parse(File(created.backupPath).readText())
            val seed = BackupV1.open(backup, passphrase)
            require(seed.contentEquals(created.seed)) { "Backup does not match" }
            val rpc = JsonRpcClient(config.rpcUrl)
            val head = Hex.decode(rpc.storageAt(created.safe, "0x1"))
            val position = OtpChain.resync(seed, head) ?: error("Backup does not match this Safe")
            _state.value = VaultState.Unlocked(
                safe = created.safe,
                owner = created.owner,
                proofsRemaining = position,
                otpHead = Hex.encode0x(head),
                balances = readBalances(rpc, created.safe),
                seed = seed,
            )
        } catch (_: Exception) {
            _state.value = VaultState.Error
        }
    }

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
            _state.value = VaultState.Unlocked(
                safe = backup.safe,
                owner = backup.owner,
                proofsRemaining = position,
                otpHead = Hex.encode0x(head),
                balances = readBalances(rpc, backup.safe),
                seed = seed,
            )
        } catch (_: Exception) {
            _state.value = VaultState.Error
        }
    }

    fun lock() {
        if (config.rpcUrl.isNotBlank() && config.factory.isNotBlank()) _state.value = VaultState.Locked
    }

    private fun readBalances(rpc: JsonRpcClient, safe: String): List<VaultBalance> = config.tokens.map { token ->
        VaultBalance(token.symbol, readReceiptBalance(rpc, safe, token.address))
    }

    private fun readReceiptBalance(rpc: JsonRpcClient, safe: String, token: String): BigInteger {
        val data = Hex.encode0x(selector("getReceiptBalance(address)") + Abi.address(token))
        val result = rpc.call(safe, data)
        return BigInteger(result.removePrefix("0x").ifEmpty { "0" }, 16)
    }

    private fun readAddress(rpc: JsonRpcClient, to: String, data: String): String {
        val result = rpc.call(to, data)
        return "0x" + result.takeLast(40)
    }

    private fun waitForReceipt(rpc: JsonRpcClient, hash: String) {
        val deadline = System.currentTimeMillis() + 120_000
        while (System.currentTimeMillis() < deadline) {
            val receipt = rpc.transactionReceipt(hash)
            if (receipt != null) {
                require(receipt.status == BigInteger.ONE) { "Transaction reverted" }
                return
            }
            Thread.sleep(500)
        }
        error("Transaction was not mined")
    }

    private fun call(signature: String, vararg words: ByteArray): String =
        Hex.encode0x(selector(signature) + Abi.encode(words.toList()))

    private fun selector(signature: String): ByteArray =
        Keccak.hash256(signature.toByteArray(Charsets.UTF_8)).copyOfRange(0, 4)

    private companion object {
        const val ZERO_ADDRESS = "0x0000000000000000000000000000000000000000"
    }
}
