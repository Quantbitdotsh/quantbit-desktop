package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrFilter
import com.bitchat.android.nostr.NostrKind
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.Closeable
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.Dispatcher
import mockwebserver3.RecordedRequest
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class LocalRelayFixture(
    private val channel: String = "s",
    private val acceptEvents: Boolean = true,
    holdAcknowledgements: Boolean = false,
) : Closeable {
    private var server = MockWebServer()
    private val connections = ConcurrentHashMap.newKeySet<WebSocket>()
    private val subscriptions = ConcurrentHashMap<WebSocket, MutableMap<String, NostrFilter>>()
    private val stored = mutableListOf<NostrEvent>()
    private val seen = BoundedIdCache(512)
    private val eventCounter = AtomicInteger()
    private val eventReceived = CountDownLatch(1)
    private val acknowledgementGate = CountDownLatch(if (holdAcknowledgements) 1 else 0)
    private var boundPort = 0
    val endpoint: String
        get() = server.url("/").toString().replaceFirst("http:", "ws:")
    val eventCount: Int
        get() = eventCounter.get()
    val storedEvents: List<NostrEvent>
        get() = synchronized(stored) { stored.toList() }

    fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse.Builder().webSocketUpgrade(RelaySocket()).build()
        }
        server.start(0)
        boundPort = server.port
    }

    fun restart() {
        require(boundPort > 0)
        if (server.started) stop()
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse.Builder().webSocketUpgrade(RelaySocket()).build()
        }
        server.start(boundPort)
    }

    fun stop() {
        acknowledgementGate.countDown()
        connections.forEach { it.close(1000, null) }
        connections.clear()
        subscriptions.clear()
        server.close()
    }

    override fun close() = stop()

    fun awaitEvent(): Boolean = eventReceived.await(5, TimeUnit.SECONDS)

    fun releaseAcknowledgement() = acknowledgementGate.countDown()

    private inner class RelaySocket : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: okhttp3.Response) {
            connections.add(webSocket)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val message = runCatching { JsonParser.parseString(text).asJsonArray }.getOrNull() ?: return
            when (message.firstOrNull()?.asString) {
                "REQ" -> subscribe(webSocket, message)
                "EVENT" -> publish(webSocket, message)
            }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            remove(webSocket)
            webSocket.close(code, reason)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = remove(webSocket)

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) = remove(webSocket)

        private fun remove(webSocket: WebSocket) {
            connections.remove(webSocket)
            subscriptions.remove(webSocket)
        }
    }

    private fun subscribe(socket: WebSocket, request: JsonArray) {
        if (request.size() < 3) return
        val subscription = request[1].asString
        val json = request[2].asJsonObject
        if (!validFilter(json)) return
        val filter = parseFilter(json)
        subscriptions.computeIfAbsent(socket) { Collections.synchronizedMap(mutableMapOf()) }[subscription] = filter
        socket.send(JsonArray().apply {
            add("EOSE")
            add(subscription)
        }.toString())
        synchronized(stored) {
            stored.filter { it.kind == NostrKind.GIFT_WRAP && filter.matches(it) }
                .takeLast(filter.limit ?: 100)
                .forEach { event -> sendEvent(socket, subscription, event) }
        }
    }

    private fun validFilter(json: JsonObject): Boolean {
        val kinds = json.getAsJsonArray("kinds")?.map { it.asInt } ?: return false
        return when (kinds) {
            listOf(NostrKind.EPHEMERAL_EVENT) -> json.getAsJsonArray("#g")?.map { it.asString } == listOf(channel)
            listOf(NostrKind.GIFT_WRAP) -> json.getAsJsonArray("#p")?.map { it.asString }?.singleOrNull()
                ?.matches(Regex("[0-9a-f]{64}")) == true
            else -> false
        }
    }

    private fun parseFilter(json: JsonObject): NostrFilter {
        val tags = json.entrySet().filter { it.key.startsWith("#") }.associate { entry ->
            entry.key.substring(1) to entry.value.asJsonArray.map { it.asString }
        }
        return NostrFilter(
            kinds = json.getAsJsonArray("kinds").map { it.asInt },
            since = json.get("since")?.asInt,
            until = json.get("until")?.asInt,
            limit = json.get("limit")?.asInt,
            tagFilters = tags,
        )
    }

    private fun publish(sender: WebSocket, request: JsonArray) {
        if (request.size() < 2) return
        val event = NostrEvent.fromJsonString(request[1].toString())
        if (event == null) {
            sender.send(JsonArray().apply {
                add("NOTICE")
                add("invalid: fixture event")
            }.toString())
            return
        }
        eventCounter.incrementAndGet()
        eventReceived.countDown()
        val valid = event.isValid() && (
            (event.kind == NostrKind.EPHEMERAL_EVENT && NostrFilter.geohashMessages(channel).matches(event)) ||
                (event.kind == NostrKind.GIFT_WRAP && event.tags.any {
                    it.size >= 2 && it[0] == "p" && it[1].matches(Regex("[0-9a-f]{64}"))
                })
            )
        val fresh = valid && seen.add(event.id)
        val accepted = acceptEvents && valid && acknowledgementGate.await(5, TimeUnit.SECONDS)
        sender.send(JsonArray().apply {
            add("OK")
            add(event.id)
            add(accepted)
            add(if (accepted) "" else "invalid: signature, channel or duplicate")
        }.toString())
        if (!accepted || !fresh) return
        if (event.kind == NostrKind.GIFT_WRAP) {
            synchronized(stored) {
                stored.add(event)
                while (stored.size > 256) stored.removeFirst()
            }
        }
        connections.filter { it != sender }.forEach { peer ->
            subscriptions[peer]?.forEach { (subscription, filter) ->
                if (filter.matches(event)) sendEvent(peer, subscription, event)
            }
        }
    }

    private fun sendEvent(socket: WebSocket, subscription: String, event: NostrEvent) {
        socket.send(JsonArray().apply {
            add("EVENT")
            add(subscription)
            add(JsonParser.parseString(event.toJsonString()))
        }.toString())
    }
}
