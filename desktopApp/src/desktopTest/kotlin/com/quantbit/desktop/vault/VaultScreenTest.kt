package com.quantbit.desktop.vault

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.quantbit.valuecore.VaultEvent
import com.quantbit.valuecore.VaultEventKind
import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule

class VaultScreenTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `locked vault collects path and passphrase`() {
        var path = ""
        var passphrase = ""
        var unlocked = false
        rule.setContent {
            VaultScreen(
                state = VaultState.Locked,
                onUnlock = { value, secret ->
                    path = value
                    passphrase = secret
                    unlocked = true
                },
                onLock = {},
            )
        }

        rule.onNodeWithContentDescription("Backup file path").performTextInput("/tmp/safe.qbsafe.json")
        rule.onNodeWithContentDescription("Backup passphrase").performTextInput("test passphrase")
        rule.onNodeWithContentDescription("Unlock backup").performClick()

        assertTrue(unlocked)
        assertEquals("/tmp/safe.qbsafe.json", path)
        assertEquals("test passphrase", passphrase)
    }

    @Test
    fun `unlocked vault shows safe proof position and balances`() {
        rule.setContent {
            VaultScreen(
                state = VaultState.Unlocked(
                    safe = "0x1111111111111111111111111111111111111111",
                    owner = "0x2222222222222222222222222222222222222222",
                    proofsRemaining = 42,
                    otpHead = "0x03",
                    balances = listOf(VaultBalance("USDC", BigInteger.valueOf(1_500_000))),
                    seed = ByteArray(0),
                ),
                onUnlock = { _, _ -> },
                onLock = {},
            )
        }

        rule.onNodeWithText("0x1111111111111111111111111111111111111111").assertIsDisplayed()
        rule.onNodeWithText("42").assertIsDisplayed()
        rule.onNodeWithText("USDC").assertIsDisplayed()
        rule.onNodeWithText("1500000").assertIsDisplayed()
    }

    @Test
    fun `no config and error states are explicit`() {
        rule.setContent {
            VaultScreen(state = VaultState.NoConfig, onUnlock = { _, _ -> }, onLock = {})
        }
        rule.onNodeWithText("Vault RPC is not configured. Set quantbit.vault.rpc to a testnet or local RPC.")
            .assertIsDisplayed()
    }

    @Test
    fun `error offers another backup`() {
        var locked = false
        rule.setContent {
            VaultScreen(state = VaultState.Error, onUnlock = { _, _ -> }, onLock = { locked = true })
        }
        rule.onNodeWithContentDescription("Choose another backup").performClick()
        assertTrue(locked)
    }
    @Test
    fun `create form validates the passphrase and calls create`() {
        var createdPath = ""
        var createdPassphrase = ""
        rule.setContent {
            VaultScreen(
                state = VaultState.Locked,
                onUnlock = { _, _ -> },
                onLock = {},
                walletAddress = "0x3333333333333333333333333333333333333333",
                onCreate = { path, passphrase ->
                    createdPath = path
                    createdPassphrase = passphrase
                },
            )
        }

        rule.onNodeWithContentDescription("Create a new Safe").performClick()
        rule.onNodeWithContentDescription("Create backup path").performTextInput("/tmp/safe.qbsafe.json")
        rule.onNodeWithContentDescription("Create passphrase").performTextInput("test passphrase")
        rule.onNodeWithContentDescription("Confirm create passphrase").performTextInput("test passphrase")
        rule.onNodeWithContentDescription("Create Safe").performClick()

        assertEquals("/tmp/safe.qbsafe.json", createdPath)
        assertEquals("test passphrase", createdPassphrase)
    }

    @Test
    fun `created state requires backup re-entry`() {        var confirmed = ""
        rule.setContent {
            VaultScreen(
                state = VaultState.Created(
                    safe = "0x1111111111111111111111111111111111111111",
                    owner = "0x2222222222222222222222222222222222222222",
                    backupPath = "/tmp/safe.qbsafe.json",
                    seed = ByteArray(0),
                ),
                onUnlock = { _, _ -> },
                onLock = {},
                onConfirm = { confirmed = it },
            )
        }

        rule.onNodeWithText("/tmp/safe.qbsafe.json").assertIsDisplayed()
        rule.onNodeWithContentDescription("Confirm backup passphrase").performTextInput("test passphrase")
        rule.onNodeWithContentDescription("Confirm backup").performClick()
        assertEquals("test passphrase", confirmed)
    }

    @Test
    fun `deposit scales the amount by token decimals`() {
        var depositedToken = ""
        var depositedAmount: BigInteger? = null
        rule.setContent {
            VaultScreen(
                state = unlockedState(proofsRemaining = 42),
                onUnlock = { _, _ -> },
                onLock = {},
                tokens = listOf(VaultToken("0x4444444444444444444444444444444444444444", "USDC", 6)),
                onDeposit = { token, amount ->
                    depositedToken = token
                    depositedAmount = amount
                },
            )
        }

        rule.onNodeWithContentDescription("Amount").performTextInput("1.5")
        rule.onNodeWithText("Sign & send").performClick()

        assertEquals("0x4444444444444444444444444444444444444444", depositedToken)
        assertEquals(BigInteger.valueOf(1_500_000), depositedAmount)
    }

    @Test
    fun `transfer collects recipient and scaled amount`() {
        var recipient = ""
        var transferredAmount: BigInteger? = null
        rule.setContent {
            VaultScreen(
                state = unlockedState(proofsRemaining = 42),
                onUnlock = { _, _ -> },
                onLock = {},
                tokens = listOf(VaultToken("0x4444444444444444444444444444444444444444", "USDC", 6)),
                onTransfer = { _, to, amount ->
                    recipient = to
                    transferredAmount = amount
                },
            )
        }

        rule.onNodeWithText("Transfer").performClick()
        rule.onNodeWithContentDescription("Recipient").performTextInput("0x5555555555555555555555555555555555555555")
        rule.onNodeWithContentDescription("Amount").performTextInput("0.25")
        rule.onNodeWithText("Sign & send").performClick()

        assertEquals("0x5555555555555555555555555555555555555555", recipient)
        assertEquals(BigInteger.valueOf(250_000), transferredAmount)
    }

    @Test
    fun `exhausted chain offers recharge instead of actions`() {
        var rechargePath = ""
        var rechargePassphrase = ""
        rule.setContent {
            VaultScreen(
                state = unlockedState(proofsRemaining = 0),
                onUnlock = { _, _ -> },
                onLock = {},
                onRecharge = { path, passphrase ->
                    rechargePath = path
                    rechargePassphrase = passphrase
                },
            )
        }

        rule.onNodeWithText("RECHARGE PROOF CHAIN").assertIsDisplayed()
        rule.onNodeWithContentDescription("Recharge backup path").performTextInput("/tmp/next.qbsafe.json")
        rule.onNodeWithContentDescription("Recharge passphrase").performTextInput("test passphrase")
        rule.onNodeWithContentDescription("Confirm recharge passphrase").performTextInput("test passphrase")
        rule.onNodeWithText("Recharge").performClick()

        assertEquals("/tmp/next.qbsafe.json", rechargePath)
        assertEquals("test passphrase", rechargePassphrase)
    }

    @Test
    fun `history shows decoded events or its configuration state`() {
        rule.setContent {
            VaultScreen(
                state = unlockedState(proofsRemaining = 42),
                onUnlock = { _, _ -> },
                onLock = {},
                historyEnabled = false,
            )
        }
        rule.onNodeWithText("Set quantbit.vault.deployBlock to load history.").assertIsDisplayed()
    }

    @Test
    fun `history renders a decoded deposit`() {
        rule.setContent {
            VaultScreen(
                state = unlockedState(proofsRemaining = 42),
                onUnlock = { _, _ -> },
                onLock = {},
                tokens = listOf(VaultToken("0x4444444444444444444444444444444444444444", "USDC", 6)),
                historyEnabled = true,
                history = listOf(
                    VaultEvent(
                        kind = VaultEventKind.DEPOSIT,
                        blockNumber = java.math.BigInteger.valueOf(12),
                        transactionHash = "0x" + "ab".repeat(32),
                        token = "0x4444444444444444444444444444444444444444",
                        amount = java.math.BigInteger.valueOf(1_500_000),
                    ),
                ),
            )
        }
        rule.onAllNodesWithText("Deposit").assertCountEquals(2)
        rule.onNodeWithText("1.5 USDC").assertIsDisplayed()
        rule.onNodeWithText("BLOCK 12 · 0xabababab…").assertIsDisplayed()
    }

    private fun unlockedState(proofsRemaining: Int) = VaultState.Unlocked(
        safe = "0x1111111111111111111111111111111111111111",
        owner = "0x2222222222222222222222222222222222222222",
        proofsRemaining = proofsRemaining,
        otpHead = "0x03",
        balances = emptyList(),
        seed = ByteArray(0),
    )
}
