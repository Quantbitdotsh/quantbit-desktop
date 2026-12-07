package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrEvent
import com.quantbit.desktop.protocol.PrivatePayload

data class PrivateChatMessage(
    val id: String,
    val sender: String,
    val content: String,
    val timestamp: Long,
    val outgoing: Boolean,
    val delivery: PrivateDeliveryStatus,
    val localRead: Boolean = false,
)

enum class PrivateDeliveryStatus(val rank: Int) {
    FAILED(-1),
    OUTBOX(0),
    RELAY_ACCEPTED(1),
    DELIVERED(2),
    READ(3),
    RECEIVED(-1),
}

data class PrivateChatState(
    val peerPublicKey: String,
    val draft: String = "",
    val messages: List<PrivateChatMessage> = emptyList(),
    val connection: DesktopConnection = DesktopConnection.DISCONNECTED,
    val sending: Boolean = false,
    val outboxCount: Int = 0,
    val error: PrivateChatError? = null,
)

enum class PrivateChatError {
    INVALID_PEER,
    RELAY_UNAVAILABLE,
    QUEUE_FULL,
    IDENTITY_STORE,
}

internal data class OutboxItem(
    val message: PrivateChatMessage?,
    val receipt: PrivatePayload.Receipt?,
    val draft: String?,
    val events: List<NostrEvent>,
)
