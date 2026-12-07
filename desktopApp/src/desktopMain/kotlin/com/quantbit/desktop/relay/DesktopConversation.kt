package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.protocol.DesktopDeliveryStatus
import com.quantbit.desktop.protocol.DesktopMessage
import com.quantbit.desktop.protocol.DesktopRoute
import com.quantbit.desktop.protocol.DesktopTransport
import java.io.Closeable
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MAX_ROUTE_IDS = 256
private const val MAX_MESSAGES = 256

class DesktopConversation(
    endpoint: String,
    private val identity: NostrIdentity,
    private val clock: () -> Long = System::currentTimeMillis,
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) : Closeable {
    private val relay = DesktopRelayClient(
        endpoint = endpoint,
        identity = identity,
        onEvent = ::receive,
        clock = clock,
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sendMutex = Mutex()
    private val routes = LinkedHashMap<String, DesktopRoute>()
    private val routeLock = Any()
    private val _state = MutableStateFlow(DesktopConversationState())
    val state: StateFlow<DesktopConversationState> = _state.asStateFlow()
    internal val routeCount: Int
        get() = synchronized(routeLock) { routes.size }

    init {
        scope.launch {
            relay.connected.collect { connected ->
                _state.update {
                    it.copy(
                        connection = if (connected) DesktopConnection.CONNECTED else DesktopConnection.DISCONNECTED,
                    )
                }
            }
        }
    }

    suspend fun connect(): Boolean {
        _state.update { it.copy(connection = DesktopConnection.CONNECTING) }
        return try {
            relay.connect()
            true
        } catch (error: RelayException) {
            _state.update { it.copy(connection = DesktopConnection.FAILED) }
            false
        }
    }

    fun selectChannel(channel: String) {
        if (channel !in DesktopConversationState.CHANNELS) return
        _state.update { it.copy(channel = channel) }
    }

    fun updateDraft(value: String) {
        val channel = _state.value.channel
        _state.update { it.copy(drafts = it.drafts + (channel to value)) }
    }

    suspend fun send(): Boolean = sendMutex.withLock {
        val channel = _state.value.channel
        val draft = _state.value.drafts[channel].orEmpty()
        if (draft.isBlank()) return@withLock false
        val content = draft.trim()
        val message = DesktopMessage(
            id = idGenerator(),
            sender = identity.publicKeyHex,
            content = content,
            timestamp = clock(),
            isRelay = true,
            deliveryStatus = DesktopDeliveryStatus.Sending,
            senderPublicKey = identity.publicKeyHex,
        )
        _state.update {
            it.copy(
                sending = true,
                messages = (it.messages + message).takeLast(MAX_MESSAGES),
            )
        }
        try {
            relay.publish(content)
            recordRoute(message.id, DesktopRoute(DesktopTransport.NOSTR))
            updateMessage(message.id) {
                it.copy(deliveryStatus = DesktopDeliveryStatus.Sent)
            }
            _state.update {
                val currentDraft = it.drafts[channel].orEmpty()
                it.copy(drafts = if (currentDraft == draft) {
                    it.drafts + (channel to "")
                } else {
                    it.drafts
                })
            }
            true
        } catch (error: RelayException) {
            updateMessage(message.id) {
                it.copy(deliveryStatus = DesktopDeliveryStatus.Failed(error.failure.name))
            }
            false
        } finally {
            _state.update { it.copy(sending = false) }
        }
    }

    fun routeFor(messageId: String): DesktopRoute = synchronized(routeLock) {
        routes[messageId] ?: DesktopRoute()
    }

    private fun receive(event: NostrEvent) {
        if (event.pubkey == identity.publicKeyHex) return
        val message = DesktopMessage(
            id = event.id,
            sender = event.pubkey,
            content = event.content,
            timestamp = event.createdAt * 1_000L,
            isRelay = true,
            senderPublicKey = event.pubkey,
            outgoing = false,
        )
        _state.update {
            if (it.messages.any { existing -> existing.id == message.id }) it
            else it.copy(messages = (it.messages + message).takeLast(MAX_MESSAGES))
        }
    }

    private fun updateMessage(id: String, update: (DesktopMessage) -> DesktopMessage) {
        _state.update { state ->
            state.copy(messages = state.messages.map { if (it.id == id) update(it) else it })
        }
    }

    private fun recordRoute(id: String, route: DesktopRoute) = synchronized(routeLock) {
        routes.remove(id)
        routes[id] = route
        while (routes.size > MAX_ROUTE_IDS) routes.remove(routes.keys.first())
    }

    override fun close() {
        relay.close()
        scope.cancel()
    }
}

data class DesktopConversationState(
    val channel: String = "s",
    val drafts: Map<String, String> = mapOf("s" to ""),
    val messages: List<DesktopMessage> = emptyList(),
    val connection: DesktopConnection = DesktopConnection.DISCONNECTED,
    val sending: Boolean = false,
) {
    companion object {
        val CHANNELS = listOf("s")
    }
}

enum class DesktopConnection {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    FAILED,
}
