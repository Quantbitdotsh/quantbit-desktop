package com.quantbit.desktop.identity

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowsDpapiTest {
    @Test
    fun `DPAPI protects and restores a synthetic payload on Windows`() {
        val dpapi = WindowsDpapi()
        val plaintext = "synthetic-dpapi-fixture".toByteArray()
        val protected = dpapi.protect(plaintext)

        assertTrue(protected.isNotEmpty())
        assertFalse(protected.contentEquals(plaintext))
        assertFalse(String(protected).contains("synthetic-dpapi-fixture"))
        assertContentEquals(plaintext, dpapi.unprotect(protected))
        plaintext.fill(0)
        protected.fill(0)
    }
}
