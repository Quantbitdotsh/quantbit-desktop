package com.quantbit.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.protocol.DesktopDeliveryStatus
import com.quantbit.desktop.protocol.DesktopMessage
import com.quantbit.desktop.relay.DesktopConnection
import com.quantbit.desktop.relay.PrivateChatMessage
import com.quantbit.desktop.relay.PrivateChatState
import com.quantbit.desktop.relay.PrivateChatUiState
import com.quantbit.desktop.relay.PrivateDeliveryStatus
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PrivateChatScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val alice = NostrIdentity.fromSeed("ui-private-alice-v1")
    private val bob = NostrIdentity.fromSeed("ui-private-bob-v1")

    @Test
    fun `peer composer read receipt and anatomy are accessible`() {
        var state by mutableStateOf(
            PrivateChatUiState(
                peerPublicKey = bob.publicKeyHex,
                identity = alice,
                conversation = PrivateChatState(
                    peerPublicKey = bob.publicKeyHex,
                    connection = DesktopConnection.CONNECTED,
                    outboxCount = 1,
                    messages = listOf(
                        PrivateChatMessage("outgoing-1", alice.publicKeyHex, "Outgoing fixture", 1_700_000_000_000, true, PrivateDeliveryStatus.OUTBOX),
                        PrivateChatMessage("incoming-1", bob.publicKeyHex, "Incoming fixture", 1_700_000_000_000, false, PrivateDeliveryStatus.RECEIVED),
                    ),
                ),
            ),
        )
        var connectedPeer: String? = null
        var sentDraft: String? = null
        var readMessageId: String? = null
        var selectedMessage: DesktopMessage? = null
        rule.setContent {
            PrivateChatScreen(
                state = state,
                onPeerChange = { state = state.copy(peerDraft = it) },
                onPeerConnect = { connectedPeer = state.peerDraft },
                onDraftChange = { value ->
                    state = state.copy(conversation = state.conversation?.copy(draft = value))
                },
                onSend = { sentDraft = state.conversation?.draft },
                onMarkRead = { id ->
                    readMessageId = id
                    state = state.copy(
                        conversation = state.conversation?.copy(
                            messages = state.conversation!!.messages.map {
                                if (it.id == id) it.copy(localRead = true) else it
                            },
                        ),
                    )
                },
                onAnatomy = { selectedMessage = it },
                toDesktopMessage = ::fixtureDesktopMessage,
            )
        }

        rule.onNodeWithText("64-character hex public key").performTextInput("synthetic-peer")
        rule.onNodeWithContentDescription("Connect private peer").performClick()
        assertEquals("synthetic-peer", connectedPeer)

        rule.onNodeWithText("Private message").performTextInput("Secret UI fixture")
        rule.onNodeWithContentDescription("Encrypt & send").performClick()
        assertEquals("Secret UI fixture", sentDraft)

        rule.onNodeWithContentDescription("Mark message as read").performClick()
        assertEquals("incoming-1", readMessageId)
        rule.onNodeWithContentDescription("Mark message as read").assertIsNotEnabled()
        rule.onNodeWithContentDescription("See the anatomy of a message").performClick()
        assertTrue(selectedMessage?.isPrivate == true && selectedMessage.isEncrypted)
    }

    @Test
    fun `offline composer can queue a message`() {
        var state by mutableStateOf(
            PrivateChatUiState(
                peerPublicKey = bob.publicKeyHex,
                identity = alice,
                conversation = PrivateChatState(
                    peerPublicKey = bob.publicKeyHex,
                    connection = DesktopConnection.DISCONNECTED,
                ),
            ),
        )
        var sentDraft: String? = null
        rule.setContent {
            PrivateChatScreen(
                state = state,
                onPeerChange = {},
                onPeerConnect = {},
                onDraftChange = { value ->
                    state = state.copy(conversation = state.conversation?.copy(draft = value))
                },
                onSend = { sentDraft = state.conversation?.draft },
                onMarkRead = {},
                onAnatomy = {},
                toDesktopMessage = ::fixtureDesktopMessage,
            )
        }

        rule.onNodeWithContentDescription("Queue encrypted message").assertIsNotEnabled()
        rule.onNodeWithText("Private message").performTextInput("Offline fixture")
        rule.onNodeWithContentDescription("Queue encrypted message").assertIsEnabled()
        rule.onNodeWithContentDescription("Queue encrypted message").performClick()
        assertEquals("Offline fixture", sentDraft)
    }

    @Test
    fun `recipient statuses are only shown for the corresponding states`() {
        val state = PrivateChatUiState(
            peerPublicKey = bob.publicKeyHex,
            identity = alice,
            conversation = PrivateChatState(
                peerPublicKey = bob.publicKeyHex,
                connection = DesktopConnection.CONNECTED,
                outboxCount = 1,
                messages = listOf(
                    PrivateChatMessage("delivery", alice.publicKeyHex, "Delivery fixture", 1_700_000_000_000, true, PrivateDeliveryStatus.DELIVERED),
                    PrivateChatMessage("read", alice.publicKeyHex, "Read fixture", 1_700_000_000_000, true, PrivateDeliveryStatus.READ),
                ),
            ),
        )
        rule.setContent {
            PrivateChatScreen(
                state = state,
                onPeerChange = {},
                onPeerConnect = {},
                onDraftChange = {},
                onSend = {},
                onMarkRead = {},
                onAnatomy = {},
                toDesktopMessage = ::fixtureDesktopMessage,
            )
        }

        rule.onNodeWithText("RECIPIENT CONFIRMED / DELIVERY").assertExists()
        rule.onNodeWithText("RECIPIENT CONFIRMED / READ").assertExists()
        rule.onNodeWithText("OUTBOX / 1").assertExists()
    }
}

private fun fixtureDesktopMessage(message: PrivateChatMessage): DesktopMessage = DesktopMessage(
    id = message.id,
    sender = message.sender,
    content = message.content,
    timestamp = message.timestamp,
    isPrivate = true,
    isEncrypted = true,
    isRelay = true,
    senderPublicKey = message.sender,
    outgoing = message.outgoing,
    localRead = message.localRead,
    deliveryStatus = when (message.delivery) {
        PrivateDeliveryStatus.OUTBOX -> DesktopDeliveryStatus.Sending
        PrivateDeliveryStatus.RELAY_ACCEPTED -> DesktopDeliveryStatus.Sent
        PrivateDeliveryStatus.DELIVERED -> DesktopDeliveryStatus.Delivered(message.sender, message.timestamp)
        PrivateDeliveryStatus.READ -> DesktopDeliveryStatus.Read(message.sender, message.timestamp)
        PrivateDeliveryStatus.FAILED -> DesktopDeliveryStatus.Failed("RELAY_REJECTED")
        PrivateDeliveryStatus.RECEIVED -> null
    },
)
