package com.quantbit.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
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
