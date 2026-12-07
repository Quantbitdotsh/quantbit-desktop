package com.quantbit.desktop.protocol

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopMessageAnatomyTest {
    private val message = DesktopMessage(
        sender = "FIXTURE-A",
        content = "Synthetic public message",
        timestamp = 1_700_000_000_000,
    )

    @Test
    fun `public relay message exposes its plaintext and relay envelope`() {
        val anatomy = desktopAnatomy(message, DesktopRoute(DesktopTransport.NOSTR))

        assertEquals(AnatomyDetail.PUBLIC_PLAINTEXT, anatomy.layers[2].detail)
        assertEquals(AnatomyDetail.GEOHASH_EPHEMERAL, anatomy.layers[5].detail)
        assertEquals(LayerUsage.UNUSED, anatomy.layers[3].usage)
        assertNull(anatomy.initialTtl)
        assertNull(anatomy.observedHops)
    }

    @Test
    fun `private relay anatomy identifies its own key agreement and wrapping`() {
        val anatomy = desktopAnatomy(message.copy(isPrivate = true, isEncrypted = true), DesktopRoute(DesktopTransport.NOSTR))

        assertEquals(AnatomyDetail.NIP44_ECDH, anatomy.layers[1].detail)
        assertEquals(AnatomyDetail.NIP44_CIPHER, anatomy.layers[2].detail)
        assertEquals(AnatomyDetail.NIP17_GIFT_WRAP, anatomy.layers[5].detail)
        assertEquals(LayerUsage.UNUSED, anatomy.layers[3].usage)
        assertEquals(LayerUsage.UNUSED, anatomy.layers[4].usage)
    }

    @Test
    fun `mesh anatomy reports its configured TTL but never invents hops`() {
        val anatomy = desktopAnatomy(
            message.copy(isPrivate = true),
            DesktopRoute(DesktopTransport.MESH, initialTtl = 7),
        )

        assertEquals(AnatomyDetail.NOISE_XX, anatomy.layers[1].detail)
        assertEquals(AnatomyDetail.BLE_PACKET, anatomy.layers[3].detail)
        assertEquals(7, anatomy.initialTtl)
        assertNull(anatomy.observedHops)
    }

    @Test
    fun `unobserved route leaves transport layers unknown`() {
        val anatomy = desktopAnatomy(message, DesktopRoute())

        assertEquals(LayerUsage.UNKNOWN, anatomy.layers[1].usage)
        assertEquals(LayerUsage.UNKNOWN, anatomy.layers[5].usage)
        assertEquals(AnatomyDetail.UNKNOWN, anatomy.layers[2].detail)
    }
}
