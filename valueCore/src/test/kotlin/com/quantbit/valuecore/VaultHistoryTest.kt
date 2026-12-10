package com.quantbit.valuecore

import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VaultHistoryTest {
    private val token = "0x4444444444444444444444444444444444444444"
    private val receipt = "0x6666666666666666666666666666666666666666"
    private val recipient = "0x5555555555555555555555555555555555555555"

    @Test
    fun `decodes a deposit with its indexed token and receipt token`() {
        val events = VaultHistory.decode(
            listOf(
                log(
                    topic = "0xd47f8695679b1495d2b6e58da0fcdfb015b967fbb928aa9aefe25206bd0ba605",
                    indexed = listOf(token, receipt),
                    words = listOf(BigInteger.valueOf(1_500_000)),
                ),
            ),
        )

        val event = events.single()
        assertEquals(VaultEventKind.DEPOSIT, event.kind)
        assertEquals(token, event.token)
        assertEquals(receipt, event.receiptToken)
        assertEquals(BigInteger.valueOf(1_500_000), event.amount)
        assertEquals(BigInteger.valueOf(7), event.blockNumber)
    }

    @Test
    fun `decodes a transfer recipient and amount`() {
        val events = VaultHistory.decode(
            listOf(
                log(
                    topic = "0xc92b0d3b64e5c7a12e2b38695c915d8e581bfe982f3c30f9783f2eb00d011e9a",
                    indexed = listOf(token, recipient),
                    words = listOf(BigInteger.valueOf(250_000)),
                ),
            ),
        )

        val event = events.single()
        assertEquals(VaultEventKind.TRANSFER, event.kind)
        assertEquals(token, event.token)
        assertEquals(recipient, event.counterparty)
        assertEquals(BigInteger.valueOf(250_000), event.amount)
    }

    @Test
    fun `decodes a recharge head`() {
        val events = VaultHistory.decode(
            listOf(
                log(
                    topic = "0x8070c963f225325e8d44d693c372dbd8ba5a50ca93d4937c586a42b58e1fbc31",
                    indexed = emptyList(),
                    words = listOf(BigInteger.ONE),
                ),
            ),
        )

        val event = events.single()
        assertEquals(VaultEventKind.RECHARGE, event.kind)
        assertEquals("0x" + BigInteger.ONE.toString(16).padStart(64, '0'), event.newHead)
        assertNull(event.token)
    }

    @Test
    fun `ignores unknown and unindexed events`() {
        val events = VaultHistory.decode(
            listOf(
                log(topic = "0x" + "11".repeat(32), indexed = emptyList(), words = emptyList()),
            ),
        )
        assertEquals(emptyList(), events)
    }

    private fun log(topic: String, indexed: List<String>, words: List<BigInteger>) = RpcLog(
        address = "0x3333333333333333333333333333333333333333",
        topics = listOf(topic) + indexed.map { "0x" + it.removePrefix("0x").padStart(64, '0') },
        data = "0x" + words.joinToString("") { word ->
            BigInteger(word.toString()).toString(16).padStart(64, '0')
        },
        blockNumber = BigInteger.valueOf(7),
        transactionHash = "0x" + "ab".repeat(32),
        logIndex = 0,
    )
}
