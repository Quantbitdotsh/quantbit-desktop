package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrCrypto
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.identity.IdentityStore
import com.quantbit.desktop.protocol.DesktopDeliveryStatus
import com.quantbit.desktop.protocol.DesktopMessage
import com.quantbit.desktop.protocol.DesktopRoute
import com.quantbit.desktop.protocol.DesktopTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PrivateChatController(
    private val endpoint: String,
    private val identityStore: IdentityStore,
    private val scope: CoroutineScope,
    initialPeer: String? = null,
) {
    private val drafts = mutableMapOf<String, String>()
    private var conversation: PrivateConversation? = null
    private var collectJob: Job? = null
    private val _state = MutableStateFlow(PrivateChatUiState(peerDraft = initialPeer.orEmpty()))
    val state: StateFlow<PrivateChatUiState> = _state.asStateFlow()

    fun updatePeerDraft(value: String) {
        _state.update { it.copy(peerDraft = value, error = null) }
    }

    fun updateDraft(value: String) {
        val peer = conversation?.state?.value?.peerPublicKey ?: _state.value.peerDraft.trim()
        drafts[peer] = value
        conversation?.updateDraft(value)
        _state.update { it.copy(conversation = it.conversation?.copy(draft = value)) }
    }

    suspend fun connectPeer(peer: String): Boolean {
        val normalized = peer.trim()
        if (!NostrCrypto.isValidPublicKey(normalized)) {
            _state.update { it.copy(error = PrivateChatError.INVALID_PEER) }
            return false
        }
        val identity = try {
            withContext(Dispatchers.IO) { identityStore.loadOrCreate() }
        } catch (_: Exception) {
            _state.update { it.copy(error = PrivateChatError.IDENTITY_STORE) }
            return false
        }
        if (normalized == identity.publicKeyHex) {
            _state.update { it.copy(error = PrivateChatError.INVALID_PEER) }
            return false
        }
        conversation?.let { current ->
            if (current.state.value.peerPublicKey == normalized) {
                return current.connect()
            }
        }
        conversation?.close()
        collectJob?.cancel()
        val next = PrivateConversation(
            endpoint = endpoint,
            identity = identity,
            peerPublicKey = normalized,
            initialDraft = drafts[normalized].orEmpty(),
        )
        conversation = next
        _state.update {
            it.copy(
                identity = identity,
                peerDraft = normalized,
                peerPublicKey = normalized,
                error = null,
            )
        }
        collectJob = scope.launch {
            next.state.collect { conversationState ->
                _state.update { it.copy(conversation = conversationState, error = conversationState.error) }
            }
        }
        val connected = next.connect()
        _state.update { it.copy(error = if (connected) null else PrivateChatError.RELAY_UNAVAILABLE) }
        return connected
    }

    suspend fun send(): Boolean = conversation?.send() ?: false

    suspend fun markRead(messageId: String): Boolean = conversation?.markRead(messageId) ?: false

    fun routeFor(message: DesktopMessage): DesktopRoute = when (message.deliveryStatus) {
        DesktopDeliveryStatus.Sending, is DesktopDeliveryStatus.Failed -> DesktopRoute()
        else -> DesktopRoute(DesktopTransport.NOSTR)
    }

    fun toDesktopMessage(message: PrivateChatMessage): DesktopMessage = DesktopMessage(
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

    fun close() {
        collectJob?.cancel()
        conversation?.close()
    }
}

data class PrivateChatUiState(
    val peerDraft: String = "",
    val peerPublicKey: String = "",
    val identity: NostrIdentity? = null,
    val conversation: PrivateChatState? = null,
    val error: PrivateChatError? = null,
)
