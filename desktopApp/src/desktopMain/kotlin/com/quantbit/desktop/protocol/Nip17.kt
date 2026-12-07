package com.quantbit.desktop.protocol

import com.bitchat.android.nostr.NostrCrypto
import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrIdentity
import com.bitchat.android.nostr.NostrKind

object Nip17 {
    fun wrap(
        sender: NostrIdentity,
        recipientPublicKeyHex: String,
        content: String,
        createdAt: Int = (System.currentTimeMillis() / 1_000).toInt(),
        wrapperIdentity: NostrIdentity = NostrIdentity.generate(),
        timeJitter: (Long) -> Int = { NostrCrypto.randomizeTimestampUpToPast() },
        additionalTags: List<List<String>> = emptyList(),
        roomParticipants: List<String> = listOf(recipientPublicKeyHex, sender.publicKeyHex),
    ): NostrEvent {
        require(content.isNotBlank()) { "Private message content cannot be blank" }
        require(NostrCrypto.isValidPublicKey(recipientPublicKeyHex)) { "Invalid recipient" }
        require(createdAt > 0) { "Invalid message timestamp" }
        val participants = (roomParticipants + recipientPublicKeyHex + sender.publicKeyHex).distinct()
        val rumor = NostrEvent(
            pubkey = sender.publicKeyHex,
            createdAt = createdAt,
            kind = NostrKind.DIRECT_MESSAGE,
            tags = participants.map { listOf("p", it) } + additionalTags,
            content = content,
        ).let { it.copy(id = it.computeEventIdHex(), sig = null) }
        return wrapRumor(sender, rumor, recipientPublicKeyHex, wrapperIdentity, timeJitter)
    }

    fun wrapForRecipients(
        sender: NostrIdentity,
        recipients: List<String>,
        content: String,
        createdAt: Int = (System.currentTimeMillis() / 1_000).toInt(),
        timeJitter: (Long) -> Int = { NostrCrypto.randomizeTimestampUpToPast() },
        additionalTags: List<List<String>> = emptyList(),
        wrapperFactory: () -> NostrIdentity = { NostrIdentity.generate() },
    ): List<NostrEvent> = recipients.distinct().map { recipient ->
        wrap(sender, recipient, content, createdAt, wrapperFactory(), timeJitter, additionalTags, recipients)
    }

    internal fun wrapRumor(
        sender: NostrIdentity,
        rumor: NostrEvent,
        recipientPublicKeyHex: String,
        wrapperIdentity: NostrIdentity,
        timeJitter: (Long) -> Int,
    ): NostrEvent {
        validateRumor(rumor, sender.publicKeyHex, recipientPublicKeyHex)
        val seal = sender.signEvent(
            NostrEvent(
                pubkey = sender.publicKeyHex,
                createdAt = timeJitter(System.currentTimeMillis() / 1_000),
                kind = NostrKind.SEAL,
                tags = emptyList(),
                content = Nip44.encrypt(rumor.toJsonString(), recipientPublicKeyHex, sender.privateKeyHex),
            ),
        )
        return wrapperIdentity.signEvent(
            NostrEvent(
                pubkey = wrapperIdentity.publicKeyHex,
                createdAt = timeJitter(System.currentTimeMillis() / 1_000),
                kind = NostrKind.GIFT_WRAP,
                tags = listOf(listOf("p", recipientPublicKeyHex)),
                content = Nip44.encrypt(seal.toJsonString(), recipientPublicKeyHex, wrapperIdentity.privateKeyHex),
            ),
        )
    }

    fun unwrap(event: NostrEvent, recipient: NostrIdentity, expectedSender: String? = null): NostrEvent {
        require(event.kind == NostrKind.GIFT_WRAP) { "Not a gift wrap" }
        require(event.isValid()) { "Invalid gift wrap signature" }
        require(event.tags.any { it.size >= 2 && it[0] == "p" && it[1] == recipient.publicKeyHex }) {
            "Gift wrap is not addressed to this identity"
        }
        val seal = NostrEvent.fromJsonString(Nip44.decrypt(event.content, Nip44.conversationKey(recipient.privateKeyHex, event.pubkey)))
            ?: throw IllegalArgumentException("Invalid seal")
        require(seal.kind == NostrKind.SEAL && seal.isValid() && seal.tags.isEmpty()) { "Invalid seal signature" }
        if (expectedSender != null) require(seal.pubkey == expectedSender) { "Unexpected sender" }
        val rumor = NostrEvent.fromJsonString(Nip44.decrypt(seal.content, Nip44.conversationKey(recipient.privateKeyHex, seal.pubkey)))
            ?: throw IllegalArgumentException("Invalid rumor")
        validateRumor(rumor, seal.pubkey, recipient.publicKeyHex)
        return rumor
    }

    private fun validateRumor(rumor: NostrEvent, sender: String, recipient: String) {
        require(rumor.kind == NostrKind.DIRECT_MESSAGE) { "Not a direct-message rumor" }
        require(rumor.pubkey == sender) { "Rumor and seal authors differ" }
        require(rumor.sig.isNullOrEmpty()) { "Rumor must be unsigned" }
        require(rumor.id == rumor.computeEventIdHex()) { "Invalid rumor id" }
        require(rumor.createdAt > 0) { "Invalid rumor timestamp" }
        require(rumor.content.isNotBlank()) { "Rumor content cannot be blank" }
        require(rumor.tags.any { it.size >= 2 && it[0] == "p" && it[1] == recipient }) {
            "Rumor is not addressed to this recipient"
        }
    }
}
