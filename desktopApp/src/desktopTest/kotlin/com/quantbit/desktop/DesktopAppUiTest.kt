package com.quantbit.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.quantbit.desktop.protocol.DesktopDeliveryStatus
import com.quantbit.desktop.protocol.DesktopMessage
import com.quantbit.desktop.protocol.DesktopRoute
import com.quantbit.desktop.protocol.DesktopTransport
import com.quantbit.desktop.relay.DesktopConnection
import com.quantbit.desktop.relay.DesktopConversationState
import com.quantbit.desktop.relay.PrivateChatMessage
import com.quantbit.desktop.relay.PrivateChatState
import com.quantbit.desktop.relay.PrivateChatUiState
import com.quantbit.desktop.relay.PrivateDeliveryStatus
import com.quantbit.desktop.vault.VaultScreen
import com.quantbit.desktop.vault.VaultState
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopAppUiTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `channel is accessible and BLE is explicitly unavailable`() {
        rule.setContent {
            DesktopApp(
                state = DesktopConversationState(connection = DesktopConnection.CONNECTED),
                identity = "fixture-npub",
                routeFor = { DesktopRoute() },
                onChannelSelected = {},
                onDraftChange = {},
                onSend = {},
                onConnect = {},
            )
        }

        rule.onNodeWithContentDescription("Channel selection").assertIsSelected()
        rule.onNodeWithText("Windows BLE is not available in this pilot.").assertExists()
        rule.onNodeWithText("LOCAL RELAY / CONNECTED").assertExists()
    }

    @Test
    fun `blank composer is disabled and text reaches the real callback`() {
        var state by mutableStateOf(DesktopConversationState(connection = DesktopConnection.CONNECTED))
        var sent = false
        rule.setContent {
            DesktopApp(
                state = state,
                identity = "fixture-npub",
                routeFor = { DesktopRoute() },
                onChannelSelected = {},
                onDraftChange = { state = state.copy(drafts = mapOf("s" to it)) },
                onSend = { sent = true },
                onConnect = {},
            )
        }

        rule.onNodeWithContentDescription("Send to relay").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextInput("Synthetic UI input")
        rule.onNodeWithContentDescription("Send to relay").performClick()

        assertTrue(sent)
        assertEquals("Synthetic UI input", state.drafts.getValue("s"))
    }

    @Test
    fun `anatomy exposes six layers and closes with Escape`() {
        rule.setContent {
            DesktopApp(
                state = DesktopConversationState(
                    messages = listOf(
                        DesktopMessage(
                            sender = "fixture-sender",
                            content = "Synthetic accepted UI fixture",
                            timestamp = 1_700_000_000_000,
                            deliveryStatus = DesktopDeliveryStatus.Sent,
                        ),
                    ),
                ),
                identity = "fixture-npub",
                routeFor = { DesktopRoute(DesktopTransport.NOSTR) },
                onChannelSelected = {},
                onDraftChange = {},
                onSend = {},
                onConnect = {},
            )
        }

        rule.onNodeWithContentDescription("See the anatomy of a message").performClick()
        rule.onNodeWithContentDescription("Anatomy of a message").assertExists()
        rule.onNodeWithText("01 / PAYLOAD").assertExists()
        rule.onNodeWithText("06 / RELAY ENVELOPE").assertExists()
        rule.onNodeWithText("PUBLIC PLAINTEXT / NOT ENCRYPTED").assertExists()
        rule.onNodeWithContentDescription("Close anatomy").performKeyInput { pressKey(Key.Escape) }
        rule.onNodeWithContentDescription("Anatomy of a message").assertDoesNotExist()
    }

    @Test
    fun `vault mode mounts the vault content`() {
        var mode by mutableStateOf(DesktopConversationMode.PUBLIC)
        rule.setContent {
            DesktopApp(
                state = DesktopConversationState(connection = DesktopConnection.CONNECTED),
                identity = "fixture-npub",
                routeFor = { DesktopRoute() },
                mode = mode,
                onModeSelected = { mode = it },
                vaultContent = {
                    VaultScreen(state = VaultState.NoConfig, onUnlock = { _, _ -> }, onLock = {})
                },
                onChannelSelected = {},
                onDraftChange = {},
                onSend = {},
                onConnect = {},
            )
        }

        rule.onNodeWithContentDescription("Quantbit Vault").performClick()
        rule.onNodeWithText("Vault RPC is not configured. Set quantbit.vault.rpc to a testnet or local RPC.")
            .assertExists()
    }

    @Test
    fun `private messages remain visible inside the desktop layout`() {
        val privateState = PrivateChatUiState(
            peerPublicKey = "fixture-peer",
            conversation = PrivateChatState(
                peerPublicKey = "fixture-peer",
                messages = listOf(
                    PrivateChatMessage("private-1", "fixture-peer", "Visible private fixture", 1_700_000_000_000, false, PrivateDeliveryStatus.RECEIVED),
                ),
            ),
        )
        rule.setContent {
            Box(modifier = androidx.compose.ui.Modifier.size(760.dp, 650.dp)) {
                DesktopApp(
                    state = DesktopConversationState(connection = DesktopConnection.CONNECTED),
                identity = "fixture-npub",
                routeFor = { DesktopRoute() },
                mode = DesktopConversationMode.PRIVATE,
                privateContent = {
                    PrivateChatScreen(
                        state = privateState,
                        onPeerChange = {},
                        onPeerConnect = {},
                        onDraftChange = {},
                        onSend = {},
                        onMarkRead = {},
                        onAnatomy = it,
                        toDesktopMessage = {
                            DesktopMessage(
                                id = it.id,
                                sender = it.sender,
                                content = it.content,
                                timestamp = it.timestamp,
                                isPrivate = true,
                                isEncrypted = true,
                            )
                        },
                        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    )
                },
                onChannelSelected = {},
                onDraftChange = {},
                onSend = {},
                onConnect = {},
                )
            }
        }

        rule.onNodeWithText("Visible private fixture").assertIsDisplayed()
        rule.onNodeWithText("Private message").assertIsDisplayed()
        rule.onNodeWithContentDescription("See the anatomy of a message").performClick()
        rule.onNodeWithContentDescription("Anatomy of a message").assertExists()
    }

    @Test
    fun `wide workspace exposes the real relay transport panel`() {
        rule.setContent {
            Box(modifier = androidx.compose.ui.Modifier.size(1024.dp, 768.dp)) {
                DesktopApp(
                    state = DesktopConversationState(connection = DesktopConnection.CONNECTED),
                    identity = "fixture-npub",
                    routeFor = { DesktopRoute() },
                    onChannelSelected = {},
                    onDraftChange = {},
                    onSend = {},
                    onConnect = {},
                )
            }
        }

        rule.onNodeWithContentDescription("Network status").assertIsDisplayed()
        rule.onNodeWithText("OBSERVED TRANSPORT / NOSTR").assertIsDisplayed()
        rule.onNodeWithText("PUBLIC CONTENT / NOT ENCRYPTED").assertIsDisplayed()
        rule.onNodeWithText("Message to local channel").assertIsDisplayed()
    }

    @Test
    fun `reduced motion can be enabled through the switch`() {
        rule.setContent {
            DesktopApp(
                state = DesktopConversationState(),
                identity = "fixture-npub",
                routeFor = { DesktopRoute() },
                onChannelSelected = {},
                onDraftChange = {},
                onSend = {},
                onConnect = {},
            )
        }

        rule.onNodeWithContentDescription("Reduced motion").assertIsOff().performClick()
        rule.onNodeWithContentDescription("Reduced motion").assertIsOn()
    }
}
