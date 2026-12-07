package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrIdentity
import com.bitchat.android.nostr.NostrKind
import com.bitchat.android.nostr.NostrRequest
import com.bitchat.android.nostr.NostrResponse
import com.google.gson.JsonParser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs

class LocalRelayFixtureSecurityTest {
    @Test
    fun `fixture rejects a tampered signature instead of relaying it`() {
        val fixture = LocalRelayFixture().apply { start() }
        val client = OkHttpClient()
        val identity = NostrIdentity.fromSeed("desktop-fixture-tamper-v1")
        val signed = identity.signEvent(
            NostrEvent(
                pubkey = identity.publicKeyHex,
                createdAt = 1_700_000_000,
                kind = NostrKind.EPHEMERAL_EVENT,
                tags = listOf(listOf("g", "s")),
                content = "Original synthetic message",
            ),
        )
        val response = CompletableDeferred<NostrResponse.Ok>()
        val socket = client.newWebSocket(
            Request.Builder().url(fixture.endpoint).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    webSocket.send(
                        NostrRequest.toJson(
                            NostrRequest.Event(signed.copy(content = "Tampered synthetic message")),
                        ),
                    )
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val reply = NostrResponse.fromJsonArray(JsonParser.parseString(text).asJsonArray)
                    if (reply is NostrResponse.Ok) response.complete(reply)
                }
            },
        )
        try {
            runBlocking {
                withContext(Dispatchers.Default) {
                    withTimeout(5_000) {
                        assertIs<NostrResponse.Ok>(response.await())
                        assertFalse(response.await().accepted)
                    }
                }
            }
        } finally {
            socket.close(1000, null)
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
            fixture.close()
        }
    }
}
