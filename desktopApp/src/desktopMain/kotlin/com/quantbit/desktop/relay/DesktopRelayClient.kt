package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrFilter
import com.bitchat.android.nostr.NostrIdentity
import com.bitchat.android.nostr.NostrKind
import com.bitchat.android.nostr.NostrRequest
import com.bitchat.android.nostr.NostrResponse
import com.google.gson.JsonParser
import java.io.Closeable
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class DesktopRelayClient(
    private val endpoint: String,
    private val identity: NostrIdentity,
    private val channel: String = "s",
    private val onEvent: (NostrEvent) -> Unit = {},
    private val clock: () -> Long = System::currentTimeMillis,
    private val timeoutMillis: Long = 5_000,
    private val filters: List<NostrFilter>? = null,
    private val allowRemote: Boolean = false,
) : Closeable {
    private val subscriptionFilters = filters ?: listOf(NostrFilter.geohashMessages(channel))
    private val client = OkHttpClient()
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
    private val seen = BoundedIdCache(512)
    private val connectMutex = Mutex()
    private val closed = AtomicBoolean(false)
    private var socket: WebSocket? = null
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    init {
        requireRelayEndpoint(endpoint, allowRemote)
        if (filters == null) require(channel == "s") { "Only the synthetic fixture channel is supported" }
        require(subscriptionFilters.isNotEmpty()) { "A relay subscription is required" }
    }

    suspend fun connect() = withContext(Dispatchers.Default) {
        if (closed.get()) throw RelayException(RelayFailure.CLOSED)
        connectMutex.withLock {
            if (_connected.value) return@withLock
            _connected.value = false
            try {
                withTimeout(timeoutMillis) {
                    suspendCancellableCoroutine { continuation ->
                        lateinit var openingSocket: WebSocket
                        val listener = object : WebSocketListener() {
                            override fun onOpen(webSocket: WebSocket, response: Response) {
                                if (closed.get()) {
                                    webSocket.cancel()
                                    return
                                }
                                val subscribed = webSocket.send(
                                    NostrRequest.toJson(
                                        NostrRequest.Subscribe("local", subscriptionFilters),
                                    ),
                                )
                                if (!subscribed) {
                                    continuation.resumeWithException(RelayException(RelayFailure.CONNECTION_FAILED))
                                    return
                                }
                                socket = webSocket
                                _connected.value = true
                                if (continuation.isActive) continuation.resume(Unit)
                            }

                            override fun onMessage(webSocket: WebSocket, text: String) = receive(text)

                            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                                _connected.value = false
                                webSocket.close(code, reason)
                            }

                            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                                _connected.value = false
                                pending.values.forEach { it.completeExceptionally(RelayException(RelayFailure.NOT_CONNECTED)) }
                            }

                            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                                _connected.value = false
                                pending.values.forEach { it.completeExceptionally(RelayException(RelayFailure.CONNECTION_FAILED)) }
                                if (continuation.isActive) {
                                    continuation.resumeWithException(RelayException(RelayFailure.CONNECTION_FAILED))
                                }
                            }
                        }
                        openingSocket = client.newWebSocket(Request.Builder().url(endpoint).build(), listener)
                        continuation.invokeOnCancellation { openingSocket.cancel() }
                    }
                }
            } catch (error: TimeoutCancellationException) {
                socket?.cancel()
                throw RelayException(RelayFailure.TIMEOUT)
            }
        }
    }

    suspend fun publish(content: String): String = withContext(Dispatchers.Default) {
        if (closed.get()) throw RelayException(RelayFailure.CLOSED)
        val activeSocket = socket?.takeIf { _connected.value }
            ?: throw RelayException(RelayFailure.NOT_CONNECTED)
        val event = identity.signEvent(
            NostrEvent(
                pubkey = identity.publicKeyHex,
                createdAt = (clock() / 1_000).toInt(),
                kind = NostrKind.EPHEMERAL_EVENT,
                tags = listOf(listOf("g", channel)),
                content = content,
            ),
        )
        publish(event)
    }

    suspend fun publish(event: NostrEvent): String = withContext(Dispatchers.Default) {
        require(event.isValid()) { "Cannot publish an invalid event" }
        if (closed.get()) throw RelayException(RelayFailure.CLOSED)
        val activeSocket = socket?.takeIf { _connected.value }
            ?: throw RelayException(RelayFailure.NOT_CONNECTED)
        val acknowledgement = CompletableDeferred<Boolean>()
        pending[event.id] = acknowledgement
        try {
            if (!activeSocket.send(NostrRequest.toJson(NostrRequest.Event(event)))) {
                throw RelayException(RelayFailure.NOT_CONNECTED)
            }
            val accepted = try {
                withTimeout(timeoutMillis) { acknowledgement.await() }
            } catch (error: TimeoutCancellationException) {
                throw RelayException(RelayFailure.TIMEOUT)
            }
            if (!accepted) throw RelayException(RelayFailure.REJECTED)
            event.id
        } finally {
            pending.remove(event.id)
        }
    }

    internal fun receive(text: String) {
        if (closed.get()) return
        val array = runCatching { JsonParser.parseString(text).asJsonArray }.getOrNull() ?: return
        when (val response = NostrResponse.fromJsonArray(array)) {
            is NostrResponse.Ok -> pending[response.eventId]?.complete(response.accepted)
            is NostrResponse.Event -> {
                val event = response.event
                if (event.isValid() && subscriptionFilters.any { it.matches(event) } && seen.add(event.id)) {
                    onEvent(event)
                }
            }
            else -> Unit
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        _connected.value = false
        socket?.close(1000, null)
        pending.values.forEach { it.completeExceptionally(RelayException(RelayFailure.CLOSED)) }
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
    }
}

enum class RelayFailure {
    NOT_CONNECTED,
    CONNECTION_FAILED,
    REJECTED,
    TIMEOUT,
    CLOSED,
}

class RelayException(val failure: RelayFailure) : Exception(failure.name)

private fun requireRelayEndpoint(endpoint: String, allowRemote: Boolean) {
    val uri = runCatching { URI(endpoint) }.getOrNull()
    require(uri != null && uri.userInfo == null && uri.query == null && uri.fragment == null) {
        "The relay endpoint must not carry credentials, a query or a fragment"
    }
    val loopback = uri.scheme == "ws" && uri.host in setOf("127.0.0.1", "localhost", "::1") && uri.port > 0
    val secure = uri.scheme == "wss" && !uri.host.isNullOrBlank() && uri.port in 0..65535
    require(if (allowRemote) loopback || secure else loopback) {
        if (allowRemote) "The relay endpoint must be ws://loopback or wss://" else "The pilot only supports a local WebSocket relay"
    }
}
