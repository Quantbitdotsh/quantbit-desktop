package com.quantbit.desktop.relay

import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.identity.IdentityStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PrivateChatControllerTest {
    private lateinit var fixture: LocalRelayFixture
    private lateinit var controller: PrivateChatController
    private val alice = NostrIdentity.fromSeed("controller-alice-v1")
    private val bob = NostrIdentity.fromSeed("controller-bob-v1")
    private val charlie = NostrIdentity.fromSeed("controller-charlie-v1")

    @BeforeTest
    fun start() {
        fixture = LocalRelayFixture().apply { start() }
    }

    @AfterTest
    fun cleanup() {
        controller.close()
        fixture.close()
    }

    @Test
    fun `invalid peer never touches identity or relay`() = runTest {
        val store = FakeIdentityStore(alice)
        controller = PrivateChatController(fixture.endpoint, store, backgroundScope)

        assertFalse(controller.connectPeer("not-a-key"))
        assertEquals(0, store.loads)
        assertEquals(0, fixture.eventCount)
        assertEquals(PrivateChatError.INVALID_PEER, controller.state.value.error)
    }

    @Test
    fun `sent message is exposed through the controller UI state`() = runTest {
        controller = PrivateChatController(fixture.endpoint, FakeIdentityStore(alice), backgroundScope)
        assertTrue(controller.connectPeer(bob.publicKeyHex))
        controller.updateDraft("Synthetic controller message")

        assertTrue(controller.send())

        val state = controller.state.first { it.conversation?.messages?.isNotEmpty() == true }
        assertEquals("Synthetic controller message", state.conversation?.messages?.single()?.content)
        assertTrue(state.conversation?.messages?.single()?.outgoing == true)
    }

    @Test
    fun `drafts stay with their peer across connections`() = runTest {
        val store = FakeIdentityStore(alice)
        controller = PrivateChatController(fixture.endpoint, store, backgroundScope)
        controller.updatePeerDraft(bob.publicKeyHex)
        controller.updateDraft("Draft for Bob")

        assertTrue(controller.connectPeer(bob.publicKeyHex))
        controller.state.first { it.conversation?.connection == DesktopConnection.CONNECTED }
        assertEquals("Draft for Bob", controller.state.value.conversation?.draft)

        controller.connectPeer(charlie.publicKeyHex)
        controller.state.first { it.conversation?.connection == DesktopConnection.CONNECTED }
        controller.updateDraft("Draft for Charlie")

        controller.connectPeer(bob.publicKeyHex)
        controller.state.first { it.conversation?.connection == DesktopConnection.CONNECTED }
        assertEquals("Draft for Bob", controller.state.value.conversation?.draft)
        assertEquals(alice.publicKeyHex, controller.state.value.identity?.publicKeyHex)
        assertNull(controller.state.value.error)
    }
}

private class FakeIdentityStore(private val identity: NostrIdentity) : IdentityStore {
    var loads = 0
    override fun loadOrCreate(): NostrIdentity {
        loads++
        return identity
    }

    override fun clear(): Boolean = true
}
