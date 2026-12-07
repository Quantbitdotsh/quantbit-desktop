package com.bitchat.android.nostr

import java.security.MessageDigest

data class NostrIdentity(
    val privateKeyHex: String,
    val publicKeyHex: String,
    val npub: String,
    val createdAt: Long,
) {
    companion object {
        fun generate(): NostrIdentity {
            val (privateKeyHex, publicKeyHex) = NostrCrypto.generateKeyPair()
            return create(privateKeyHex, publicKeyHex)
        }

        fun fromPrivateKey(privateKeyHex: String): NostrIdentity {
            require(NostrCrypto.isValidPrivateKey(privateKeyHex)) { "Invalid private key" }
            return create(privateKeyHex, NostrCrypto.derivePublicKey(privateKeyHex))
        }

        fun fromSeed(seed: String): NostrIdentity {
            val seedBytes = seed.toByteArray(Charsets.UTF_8)
            val privateKeyBytes = MessageDigest.getInstance("SHA-256").digest(seedBytes)
            return fromPrivateKey(privateKeyBytes.toHexString())
        }

        private fun create(privateKeyHex: String, publicKeyHex: String) = NostrIdentity(
            privateKeyHex = privateKeyHex,
            publicKeyHex = publicKeyHex,
            npub = Bech32.encode("npub", publicKeyHex.hexToByteArray()),
            createdAt = System.currentTimeMillis(),
        )
    }

    fun signEvent(event: NostrEvent): NostrEvent = event.sign(privateKeyHex)

    fun getShortNpub(): String = if (npub.length > 16) {
        "${npub.take(8)}...${npub.takeLast(8)}"
    } else {
        npub
    }
}
