package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrFilter
import com.bitchat.android.nostr.NostrIdentity
import com.bitchat.android.nostr.NostrKind
import com.bitchat.android.nostr.NostrRequest
import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopRelayWireTest {
    private val identity = NostrIdentity.fromSeed("desktop-fixture-wire-v1")
    private val event = identity.signEvent(
        NostrEvent(
            pubkey = identity.publicKeyHex,
            createdAt = 1_700_000_000,
            kind = NostrKind.EPHEMERAL_EVENT,
            tags = listOf(listOf("g", "s")),
            content = "Synthetic wire fixture",
        ),
    )

    @Test
    fun `publication is a positional Nostr EVENT frame`() {
        val frame = JsonParser.parseString(NostrRequest.toJson(NostrRequest.Event(event))).asJsonArray

        assertEquals("EVENT", frame[0].asString)
        assertEquals(event.id, frame[1].asJsonObject.get("id").asString)
    }

    @Test
    fun `signed event survives the relay response parser`() {
        val envelope = com.google.gson.JsonArray().apply {
            add("EVENT")
            add("local")
            add(JsonParser.parseString(event.toJsonString()))
        }
        val parsed = com.bitchat.android.nostr.NostrResponse.fromJsonArray(envelope)
            as com.bitchat.android.nostr.NostrResponse.Event

        kotlin.test.assertTrue(event.isValid(), event.toString())
        kotlin.test.assertTrue(parsed.event.isValid(), parsed.event.toString())
        assertEquals(event.computeEventIdHex(), parsed.event.computeEventIdHex())
    }

    @Test
    fun `subscription carries the kind and synthetic channel filter`() {
        val frame = JsonParser.parseString(
            NostrRequest.toJson(
                NostrRequest.Subscribe("local", listOf(NostrFilter.geohashMessages("s"))),
            ),
        ).asJsonArray

        assertEquals("REQ", frame[0].asString)
        assertEquals("local", frame[1].asString)
        assertEquals(20_000, frame[2].asJsonObject.getAsJsonArray("kinds")[0].asInt)
        assertEquals("s", frame[2].asJsonObject.getAsJsonArray("#g")[0].asString)
    }
}
