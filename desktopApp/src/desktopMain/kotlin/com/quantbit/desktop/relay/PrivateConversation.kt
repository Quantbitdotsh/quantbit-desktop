package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrCrypto
import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrFilter
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.protocol.Nip17
import com.quantbit.desktop.protocol.PrivatePayload
import com.quantbit.desktop.protocol.PrivatePayloadCodec
import com.quantbit.desktop.protocol.PrivateReceiptType
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException

class PrivateConversation(
    endpoint: String,
    private val identity: NostrIdentity,
    private val peerPublicKey: String,
    private val clock: () -> Long = System::currentTimeMillis,
    private val retryDelay: suspend (Int) -> Long = { (it * 1_000L).coerceAtMost(10_000L) },
    private val timeJitter: (Long) -> Int = { NostrCrypto.randomizeTimestampUpToPast() },
    initialDraft: String = "",
) : Closeable {
    private val relay = DesktopRelayClient(
        endpoint = endpoint,
        identity = identity,
        onEvent = ::receive,
        clock = clock,
        filters = listOf(NostrFilter.giftWrapsFor(identity.publicKeyHex)),
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val queueMutex = Mutex()
    private val sendMutex = Mutex()
    private val pending = mutableListOf<OutboxItem>()
    private val closed = AtomicBoolean(false)
    private var retryJob: Job? = null
    private val _state = MutableStateFlow(PrivateChatState(peerPublicKey = peerPublicKey, draft = initialDraft))
    val state: StateFlow<PrivateChatState> = _state.asStateFlow()

    init {
        require(peerPublicKey != identity.publicKeyHex && NostrCrypto.isValidPublicKey(peerPublicKey)) {
            "Invalid peer public key"
        }
        scope.launch {
            relay.connected.collect { connected ->
                _state.update {
                    it.copy(connection = if (connected) DesktopConnection.CONNECTED else DesktopConnection.DISCONNECTED)
                }
                if (connected) flushOutbox()
            }
        }
    }

    suspend fun connect(): Boolean {
        if (closed.get()) return false
        if (relay.connected.value) return true
        if (retryJob?.isActive == true) {
            return try {
                withTimeout(5_000) { relay.connected.first { it } }
            } catch (_: TimeoutCancellationException) {
                false
            }
        }
        retryJob = scope.launch {
            var attempt = 0
            while (isActive && !closed.get() && !relay.connected.value) {
                if (connectOnce()) break
                attempt++
                delay(retryDelay(attempt).coerceAtLeast(1))
            }
        }
        return connectOnce()
    }

    private suspend fun connectOnce(): Boolean {
        _state.update { it.copy(connection = DesktopConnection.CONNECTING) }
        return try {
            relay.connect()
            _state.update { it.copy(error = null) }
            flushOutbox()
            true
        } catch (_: RelayException) {
            _state.update { it.copy(connection = DesktopConnection.FAILED, error = PrivateChatError.RELAY_UNAVAILABLE) }
            false
        }
    }

    suspend fun send(): Boolean = sendMutex.withLock {
        val draft = _state.value.draft
        if (draft.isBlank()) return@withLock false
        val content = draft.trim()
        val events = Nip17.wrapForRecipients(
            sender = identity,
            recipients = listOf(peerPublicKey, identity.publicKeyHex),
            content = content,
            createdAt = (clock() / 1_000).toInt(),
            timeJitter = timeJitter,
        )
        val rumor = Nip17.unwrap(events.last(), identity, identity.publicKeyHex)
        val message = PrivateChatMessage(
            id = rumor.id,
            sender = identity.publicKeyHex,
            content = rumor.content,
            timestamp = rumor.createdAt * 1_000L,
            outgoing = true,
            delivery = PrivateDeliveryStatus.OUTBOX,
        )
        if (!queueOutbox(OutboxItem(message, null, draft, events))) return@withLock false
        flushOutbox()
        if (!relay.connected.value) connect()
        true
    }

    fun updateDraft(value: String) {
        _state.update { it.copy(draft = value) }
    }

    suspend fun markRead(messageId: String): Boolean = sendMutex.withLock {
        val message = _state.value.messages.firstOrNull { it.id == messageId && !it.outgoing }
        if (message == null || message.localRead) return@withLock false
        updateMessage(messageId) { it.copy(localRead = true) }
        queueOutbox(OutboxItem(null, PrivatePayload.Receipt(PrivateReceiptType.READ, messageId), null, wrapReceipt(PrivateReceiptType.READ, messageId)))
        flushOutbox()
        true
    }

    private suspend fun queueOutbox(item: OutboxItem): Boolean = queueMutex.withLock {
        if (pending.size >= 64) {
            _state.update { it.copy(error = PrivateChatError.QUEUE_FULL) }
            return@withLock false
        }
        pending.add(item)
        _state.update {
            it.copy(
                outboxCount = pending.size,
                error = null,
                messages = item.message?.let { message -> (it.messages + message).takeLast(256) } ?: it.messages,
            )
        }
        true
    }

    private suspend fun flushOutbox() = queueMutex.withLock {
        _state.update { it.copy(sending = relay.connected.value && pending.isNotEmpty()) }
        try {
            while (relay.connected.value && pending.isNotEmpty()) {
                val item = pending.first()
                try {
                    item.events.forEach { event -> relay.publish(event) }
                    pending.removeFirst()
                    item.message?.let { message ->
                        updateMessageStatus(message.id, PrivateDeliveryStatus.RELAY_ACCEPTED)
                        clearDraft(item.draft)
                    }
                } catch (error: RelayException) {
                    if (error.failure == RelayFailure.REJECTED) {
                        pending.removeFirst()
                        item.message?.let { updateMessageStatus(it.id, PrivateDeliveryStatus.FAILED) }
                        continue
                    }
                    _state.update { it.copy(error = PrivateChatError.RELAY_UNAVAILABLE) }
                    break
                }
            }
        } finally {
            _state.update { it.copy(sending = false, outboxCount = pending.size) }
        }
    }

    internal fun receive(event: NostrEvent) {
        val rumor = try {
            Nip17.unwrap(event, identity, peerPublicKey)
        } catch (_: Exception) {
            return
        }
        val payload = try {
            PrivatePayloadCodec.parse(rumor)
        } catch (_: Exception) {
            return
        }
        when (payload) {
            is PrivatePayload.Text -> {
                val outgoing = rumor.pubkey == identity.publicKeyHex
                val message = PrivateChatMessage(
                    id = rumor.id,
                    sender = rumor.pubkey,
                    content = payload.content,
                    timestamp = rumor.createdAt * 1_000L,
                    outgoing = outgoing,
                    delivery = if (outgoing) PrivateDeliveryStatus.RELAY_ACCEPTED else PrivateDeliveryStatus.RECEIVED,
                )
                _state.update {
                    if (it.messages.any { existing -> existing.id == message.id }) it
                    else it.copy(messages = (it.messages + message).takeLast(256))
                }
                if (!outgoing) scope.launch {
                    queueOutbox(OutboxItem(null, PrivatePayload.Receipt(PrivateReceiptType.DELIVERED, rumor.id), null, wrapReceipt(PrivateReceiptType.DELIVERED, rumor.id)))
                    flushOutbox()
                }
            }
            is PrivatePayload.Receipt -> {
                if (rumor.pubkey != peerPublicKey) return
                val original = _state.value.messages.firstOrNull { it.id == payload.messageId && it.outgoing } ?: return
                updateMessageStatus(
                    original.id,
                    if (payload.type == PrivateReceiptType.DELIVERED) PrivateDeliveryStatus.DELIVERED else PrivateDeliveryStatus.READ,
                )
            }
        }
    }

    private fun wrapReceipt(type: PrivateReceiptType, messageId: String): List<NostrEvent> = Nip17.wrapForRecipients(
        sender = identity,
        recipients = listOf(peerPublicKey, identity.publicKeyHex),
        content = PrivatePayloadCodec.receiptContent(type),
        createdAt = (clock() / 1_000).toInt(),
        timeJitter = timeJitter,
        additionalTags = PrivatePayloadCodec.receiptTags(messageId),
    )

    private fun clearDraft(draft: String?) {
        if (draft == null) return
        _state.update { it.copy(draft = if (it.draft == draft) "" else it.draft) }
    }

    private fun updateMessageStatus(id: String, status: PrivateDeliveryStatus) {
        updateMessage(id) {
            if (status.rank > it.delivery.rank) it.copy(delivery = status) else it
        }
    }

    private fun updateMessage(id: String, update: (PrivateChatMessage) -> PrivateChatMessage) {
        _state.update { state ->
            state.copy(messages = state.messages.map { if (it.id == id) update(it) else it })
        }
    }

    override fun close() {
        closed.set(true)
        relay.close()
        scope.cancel()
    }
}
