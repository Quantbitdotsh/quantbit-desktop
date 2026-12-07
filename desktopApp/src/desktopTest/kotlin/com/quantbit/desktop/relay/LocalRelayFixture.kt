package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrFilter
import com.bitchat.android.nostr.NostrKind
import com.google.gson.JsonArray
import com.google.gson.JsonParser
import java.io.Closeable
import java.util.concurrent.ConcurrentHashMap
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class LocalRelayFixture(
    private val channel: String = "s",
    private val acceptEvents: Boolean = true,
    holdAcknowledgements: Boolean = false,
) : Closeable {
    private val server = MockWebServer()
    private val connections = ConcurrentHashMap.newKeySet<WebSocket>()
    private val seen = BoundedIdCache(512)
    private val eventCounter = AtomicInteger()
    private val eventReceived = CountDownLatch(1)
    private val acknowledgementGate = CountDownLatch(if (holdAcknowledgements) 1 else 0)
    val endpoint: String
        get() = server.url("/").toString().replaceFirst("http:", "ws:")
    val eventCount: Int
        get() = eventCounter.get()

    fun start() {
        repeat(2) {
            server.enqueue(MockResponse.Builder().webSocketUpgrade(RelaySocket()).build())
        }
        server.start(0)
    }

    fun awaitEvent(): Boolean = eventReceived.await(5, TimeUnit.SECONDS)

    fun releaseAcknowledgement() = acknowledgementGate.countDown()

    override fun close() {
        acknowledgementGate.countDown()
        connections.forEach { it.close(1000, null) }
        connections.clear()
        server.close()
    }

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
            connections.remove(webSocket)
            webSocket.close(code, reason)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            connections.remove(webSocket)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) {
            connections.remove(webSocket)
        }
    }

    private fun subscribe(socket: WebSocket, request: JsonArray) {
        if (request.size() < 3) return
        val subscription = request[1].asString
        val filter = request[2].asJsonObject
        val matches = filter.getAsJsonArray("kinds")?.map { it.asInt } == listOf(NostrKind.EPHEMERAL_EVENT) &&
            filter.getAsJsonArray("#g")?.map { it.asString } == listOf(channel)
        if (matches) socket.send(JsonArray().apply {
            add("EOSE")
            add(subscription)
        }.toString())
    }

    private fun publish(sender: WebSocket, request: JsonArray) {
        if (request.size() < 2) return
        val event = NostrEvent.fromJsonString(request[1].toString())
        if (event != null) {
            eventCounter.incrementAndGet()
            eventReceived.countDown()
        }
        val accepted = acceptEvents && event != null && event.isValid() &&
            event.kind == NostrKind.EPHEMERAL_EVENT &&
            NostrFilter.geohashMessages(channel).matches(event) && seen.add(event.id) &&
            acknowledgementGate.await(5, TimeUnit.SECONDS)
        if (event == null) {
            sender.send(JsonArray().apply {
                add("NOTICE")
                add("invalid: fixture event")
            }.toString())
            return
        }
        sender.send(JsonArray().apply {
            add("OK")
            add(event.id)
            add(accepted)
            add(if (accepted) "" else "invalid: signature, channel or duplicate")
        }.toString())
        if (!accepted) return
        connections.filter { it != sender }.forEach { peer ->
            peer.send(JsonArray().apply {
                add("EVENT")
                add("local")
                add(JsonParser.parseString(event.toJsonString()))
            }.toString())
        }
    }
}
