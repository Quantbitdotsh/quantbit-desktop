package com.quantbit.desktop.vault

import com.quantbit.valuecore.Hex
import com.quantbit.valuecore.VaultEventKind
import java.io.File
import java.math.BigInteger
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.junit.Assume.assumeTrue

class VaultControllerIntegrationTest {
    private val rpcUrl = System.getenv("ANVIL_RPC")
    private val factory = System.getenv("ANVIL_FACTORY")
    private val token = System.getenv("ANVIL_TOKEN")
    private val recipient = System.getenv("ANVIL_RECIPIENT")
    private val ownerKey = System.getenv("ANVIL_CONTROLLER_PK")
    private val enabled = listOf(rpcUrl, factory, token, recipient, ownerKey).all { !it.isNullOrBlank() }

    @Test
    fun createDepositTransferAndWithdraw() {
        assumeTrue("ANVIL_* variables are not set", enabled)
        val privateKey = Hex.decode(ownerKey!!)
        val keyStore = object : VaultKeyStore {
            override fun loadOrCreate(): ByteArray = privateKey
        }
        val controller = VaultController(
            VaultConfig(
                rpcUrl = rpcUrl!!,
                factory = factory!!,
                tokens = listOf(VaultToken(token!!, "USDC", 6)),
                deployBlock = BigInteger.ZERO,
            ),
            keyStore,
        )
        val directory = createTempDirectory("quantbit-vault-test").toFile()
        val backup = File(directory, "controller.qbsafe.json")
        try {
            controller.createSafe(backup.absolutePath, PASSPHRASE)
            assertIs<VaultState.Created>(controller.state.value)

            controller.confirmBackup(PASSPHRASE)
            assertEquals(99, proofsRemaining(controller))
            assertEquals(BigInteger.ZERO, balance(controller))

            controller.deposit(token, BigInteger.valueOf(1_000_000))
            assertEquals(98, proofsRemaining(controller), "deposit failed: ${controller.tx.value}")
            assertEquals(BigInteger.valueOf(1_000_000), balance(controller))

            controller.transfer(token, recipient!!, BigInteger.valueOf(500_000))
            assertEquals(97, proofsRemaining(controller))
            assertEquals(BigInteger.valueOf(500_000), balance(controller))

            controller.withdraw(token, BigInteger.valueOf(500_000))
            assertEquals(96, proofsRemaining(controller))
            assertEquals(BigInteger.ZERO, balance(controller))
            assertEquals(VaultPhase.CONFIRMED, controller.tx.value.phase)

            val kinds = controller.history.value.map { it.kind }
            assertEquals(
                listOf(
                    VaultEventKind.RECEIPT_TOKEN,
                    VaultEventKind.DEPOSIT,
                    VaultEventKind.TRANSFER,
                    VaultEventKind.WITHDRAW,
                ),
                kinds,
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun proofsRemaining(controller: VaultController): Int =
        assertIs<VaultState.Unlocked>(controller.state.value).proofsRemaining

    private fun balance(controller: VaultController): BigInteger =
        assertIs<VaultState.Unlocked>(controller.state.value).balances.single().amount

    private companion object {
        const val PASSPHRASE = "test passphrase"
    }
}
