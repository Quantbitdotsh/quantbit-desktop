package com.quantbit.desktop.vault

import com.quantbit.valuecore.Abi
import com.quantbit.valuecore.BackupV1
import com.quantbit.valuecore.CommitHashes
import com.quantbit.valuecore.Eip1559
import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.JsonRpcClient
import com.quantbit.valuecore.Keccak
import com.quantbit.valuecore.OtpChain
import com.quantbit.valuecore.RpcReceipt
import com.quantbit.valuecore.Secp256k1
import com.quantbit.valuecore.TransactionRequest
import com.quantbit.valuecore.VaultEvent
import com.quantbit.valuecore.VaultHistory
import java.io.File
import java.math.BigInteger
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VaultBalance(val symbol: String, val amount: BigInteger)

enum class VaultPhase { IDLE, SIGNED, SUBMITTED, INCLUDED, CONFIRMED, ERROR }

data class VaultTx(
    val phase: VaultPhase = VaultPhase.IDLE,
    val hash: String? = null,
    val waitingSeconds: Long? = null,
    val error: String? = null,
)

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
    private val _tx = MutableStateFlow(VaultTx())
    val tx: StateFlow<VaultTx> = _tx.asStateFlow()
    private val _history = MutableStateFlow<List<VaultEvent>>(emptyList())
    val history: StateFlow<List<VaultEvent>> = _history.asStateFlow()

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
            loadHistory(rpc, created.safe)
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
            loadHistory(rpc, backup.safe)
        } catch (_: Exception) {
            _state.value = VaultState.Error
        }
    }

    fun deposit(token: String, amount: BigInteger) {
        val unlocked = _state.value as? VaultState.Unlocked ?: return
        try {
            val rpc = JsonRpcClient(config.rpcUrl)
            val key = keyStore.loadOrCreate()
            send(rpc, key, token, call("approve(address,uint256)", Abi.address(unlocked.safe), Abi.uint256(amount)))
            val proof = proofFor(unlocked)
            commitAndReveal(
                rpc,
                key,
                unlocked.safe,
                CommitHashes.deposit(proof, token, amount),
                call(
                    "deposit(address,uint256,bytes32)",
                    Abi.address(token),
                    Abi.uint256(amount),
                    Abi.bytes32(proof),
                ),
            )
            refresh(rpc, unlocked)
        } catch (error: Exception) {
            fail(unlocked, error)
        }
    }

    fun withdraw(token: String, amount: BigInteger) {
        val unlocked = _state.value as? VaultState.Unlocked ?: return
        try {
            val rpc = JsonRpcClient(config.rpcUrl)
            val key = keyStore.loadOrCreate()
            val proof = proofFor(unlocked)
            commitAndReveal(
                rpc,
                key,
                unlocked.safe,
                CommitHashes.withdraw(proof, token, amount),
                call(
                    "withdraw(address,uint256,bytes32)",
                    Abi.address(token),
                    Abi.uint256(amount),
                    Abi.bytes32(proof),
                ),
            )
            refresh(rpc, unlocked)
        } catch (error: Exception) {
            fail(unlocked, error)
        }
    }

    fun transfer(token: String, recipient: String, amount: BigInteger) {
        val unlocked = _state.value as? VaultState.Unlocked ?: return
        try {
            val rpc = JsonRpcClient(config.rpcUrl)
            val key = keyStore.loadOrCreate()
            val proof = proofFor(unlocked)
            val nonce = BigInteger(1, ByteArray(32).also(SecureRandom()::nextBytes))
            commitAndReveal(
                rpc,
                key,
                unlocked.safe,
                CommitHashes.transfer(proof, nonce, token, recipient, amount),
                call(
                    "finalizeTransfer(address,address,uint256,bytes32,uint256)",
                    Abi.address(token),
                    Abi.address(recipient),
                    Abi.uint256(amount),
                    Abi.bytes32(proof),
                    Abi.uint256(nonce),
                ),
            )
            refresh(rpc, unlocked)
        } catch (error: Exception) {
            fail(unlocked, error)
        }
    }

    /**
     * Replaces an exhausted OTP chain: H0 is reserved for recharge, so this runs when
     * [VaultState.Unlocked.proofsRemaining] is 0. The new seed is written to [backupPath]
     * and must be confirmed through [confirmBackup] before it is used.
     */
    fun recharge(backupPath: String, passphrase: String) {
        val unlocked = _state.value as? VaultState.Unlocked ?: return
        if (unlocked.proofsRemaining != 0 || passphrase.length < 12 || backupPath.isBlank()) {
            _state.value = VaultState.Error
            return
        }
        try {
            val rpc = JsonRpcClient(config.rpcUrl)
            val key = keyStore.loadOrCreate()
            val currentProof = OtpChain.proof(unlocked.seed, 0)
            val newSeed = ByteArray(32).also(SecureRandom()::nextBytes)
            val newHead = OtpChain.head(newSeed)
            commitAndReveal(
                rpc,
                key,
                unlocked.safe,
                CommitHashes.recharge(currentProof, newHead),
                call("rechargeChain(bytes32,bytes32)", Abi.bytes32(newHead), Abi.bytes32(currentProof)),
            )
            val backup = BackupV1.create(newSeed, passphrase, config.chainId, unlocked.safe, unlocked.owner)
            File(backupPath).writeText(BackupV1.stringify(backup))
            _state.value = VaultState.Created(unlocked.safe, unlocked.owner, backupPath, newSeed)
        } catch (error: Exception) {
            fail(unlocked, error)
        }
    }

    fun lock() {
        if (config.rpcUrl.isNotBlank() && config.factory.isNotBlank()) _state.value = VaultState.Locked
        _history.value = emptyList()
    }

    private fun proofFor(unlocked: VaultState.Unlocked): ByteArray {
        require(unlocked.proofsRemaining > 0) { "Recharge required" }
        return OtpChain.proof(unlocked.seed, unlocked.proofsRemaining)
    }

    private fun commitAndReveal(
        rpc: JsonRpcClient,
        key: ByteArray,
        safe: String,
        actionHash: ByteArray,
        revealData: String,
    ) {
        val commit = send(rpc, key, safe, call("commitAction(bytes32)", Abi.bytes32(actionHash)))
        val commitBlock = rpc.blockByNumber("0x${commit.blockNumber.toString(16)}")
        while (true) {
            val latest = rpc.blockByNumber()
            if (latest.timestamp > commitBlock.timestamp) break
            _tx.value = VaultTx(VaultPhase.INCLUDED, null, (commitBlock.timestamp + BigInteger.ONE - latest.timestamp).toLong())
            Thread.sleep(500)
        }
        send(rpc, key, safe, revealData)
    }

    private fun send(rpc: JsonRpcClient, key: ByteArray, to: String, data: String): RpcReceipt {
        _tx.value = VaultTx(VaultPhase.SIGNED)
        val owner = Secp256k1.address(key)
        val fees = rpc.refreshFees().value
        val signed = Eip1559.sign(
            TransactionRequest(
                chainId = config.chainId,
                nonce = rpc.transactionCount(owner),
                maxPriorityFeePerGas = fees.maxPriorityFeePerGas,
                maxFeePerGas = fees.maxFeePerGas,
                gasLimit = BigInteger.valueOf(3_000_000),
                to = to,
                value = BigInteger.ZERO,
                data = Hex.decode(data),
            ),
            key,
        )
        val hash = rpc.sendRawTransaction(Hex.encode0x(signed.raw))
        _tx.value = VaultTx(VaultPhase.SUBMITTED, hash)
        val receipt = waitForReceipt(rpc, hash)
        _tx.value = VaultTx(VaultPhase.INCLUDED, hash)
        require(receipt.status == BigInteger.ONE) { "Transaction reverted" }
        _tx.value = VaultTx(VaultPhase.CONFIRMED, hash)
        return receipt
    }

    private fun refresh(rpc: JsonRpcClient, unlocked: VaultState.Unlocked) {
        val head = Hex.decode(rpc.storageAt(unlocked.safe, "0x1"))
        val position = OtpChain.resync(unlocked.seed, head) ?: return
        _state.value = unlocked.copy(
            proofsRemaining = position,
            otpHead = Hex.encode0x(head),
            balances = readBalances(rpc, unlocked.safe),
        )
        loadHistory(rpc, unlocked.safe)
    }

    private fun loadHistory(rpc: JsonRpcClient, safe: String) {
        val fromBlock = config.deployBlock ?: return
        runCatching {
            _history.value = VaultHistory.decode(rpc.getLogs(safe, fromBlock, rpc.blockByNumber().number))
        }
    }

    private fun fail(unlocked: VaultState.Unlocked, error: Exception) {
        _tx.value = VaultTx(VaultPhase.ERROR, error = error.message ?: error::class.simpleName)
        runCatching {
            val rpc = JsonRpcClient(config.rpcUrl)
            val head = Hex.decode(rpc.storageAt(unlocked.safe, "0x1"))
            val position = OtpChain.resync(unlocked.seed, head) ?: return@runCatching
            _state.value = unlocked.copy(proofsRemaining = position, otpHead = Hex.encode0x(head))
        }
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

    private fun waitForReceipt(rpc: JsonRpcClient, hash: String): RpcReceipt {
        val deadline = System.currentTimeMillis() + 120_000
        while (System.currentTimeMillis() < deadline) {
            val receipt = rpc.transactionReceipt(hash)
            if (receipt != null) return receipt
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
