package com.quantbit.desktop

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopContentContractTest {
    private val copy = File("src/desktopMain/composeResources/values/strings.xml").readText()

    @Test
    fun `public copy does not contain forbidden security claims`() {
        val forbidden = listOf(
            "quantum-proof",
            "quantum-encrypted",
            "safe from quantum",
            "unhackable",
            "uses quantum technology",
            "post-quantum",
            "DELIVERED",
        )
        forbidden.forEach { phrase ->
            assertFalse(copy.contains(phrase, ignoreCase = true), "Forbidden copy: $phrase")
        }
    }

    @Test
    fun `public channel and BLE boundaries are visible`() {
        assertTrue(copy.contains("Public channel. Message content is not encrypted."))
        assertTrue(copy.contains("Windows BLE is not available in this pilot."))
        assertTrue(copy.contains("Relay acceptance does not prove that a recipient received or read"))
    }
}
