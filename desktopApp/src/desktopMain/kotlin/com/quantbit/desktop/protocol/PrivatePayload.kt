package com.quantbit.desktop.protocol

import com.bitchat.android.nostr.NostrEvent

sealed interface PrivatePayload {
    data class Text(val content: String) : PrivatePayload
    data class Receipt(val type: PrivateReceiptType, val messageId: String) : PrivatePayload
}

enum class PrivateReceiptType {
    DELIVERED,
    READ,
}

object PrivatePayloadCodec {
    private const val RECEIPT_PREFIX = "quantbit.receipt.v1:"
    private val messageIdPattern = Regex("[0-9a-f]{64}")

    fun receiptContent(type: PrivateReceiptType): String = RECEIPT_PREFIX + type.name.lowercase()

    fun receiptTags(messageId: String): List<List<String>> {
        require(messageIdPattern.matches(messageId)) { "Invalid referenced message id" }
        return listOf(listOf("e", messageId, "", "reply"))
    }

    fun parse(rumor: NostrEvent): PrivatePayload {
        if (!rumor.content.startsWith(RECEIPT_PREFIX)) return PrivatePayload.Text(rumor.content)
        val typeText = rumor.content.removePrefix(RECEIPT_PREFIX)
        val type = PrivateReceiptType.entries.firstOrNull { it.name.equals(typeText, ignoreCase = true) }
            ?: throw IllegalArgumentException("Unknown receipt type")
        val references = rumor.tags.filter { it.firstOrNull() == "e" }
        require(references.size == 1 && references[0].size >= 2) { "Receipt must reference one message" }
        val messageId = references[0][1]
        require(messageIdPattern.matches(messageId)) { "Invalid referenced message id" }
        return PrivatePayload.Receipt(type, messageId)
    }
}
