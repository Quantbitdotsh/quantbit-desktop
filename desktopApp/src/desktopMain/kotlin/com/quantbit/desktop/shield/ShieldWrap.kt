package com.quantbit.desktop.shield

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrIdentity
import com.google.gson.Gson
import com.quantbit.desktop.protocol.Nip17
import com.quantbit.desktop.protocol.Nip44
import java.math.BigInteger

data class ShieldBroadcast(
    val chainId: Long,
    val safe: String,
    val allowedTargets: List<String>,
    val rawTxs: List<String>,
    val cached: CachedChainStateJson,
)

data class ShieldInner(
    val memo: String,
    val chainId: Long,
    val safe: String,
    val to: String?,
    val amount: String?,
    val txHashes: List<String>,
)

data class OpenedShield(
    val envelope: ShieldEnvelopeJson,
    val broadcast: ShieldBroadcast,
    val sender: String,
)

/**
 * Shield Wrap v0. The outer gift wrap is NIP-17; the inner (memo, recipient) and
 * broadcast (raw transactions, gateway) layers are NIP-44 ciphertexts. Classical only.
 */
object ShieldWrap {
    const val VERSION = 1
    private val gson = Gson()

    fun seal(
        sender: NostrIdentity,
        gatewayPublicKey: String,
        recipientPublicKey: String?,
        broadcast: ShieldBroadcast,
        inner: ShieldInner?,
        createdAtMillis: Long = System.currentTimeMillis(),
    ): NostrEvent {
        require(broadcast.rawTxs.isNotEmpty()) { "Shield Wrap needs at least one transaction" }
        val broadcastCipher = Nip44.encrypt(gson.toJson(broadcast), gatewayPublicKey, sender.privateKeyHex)
        val innerCipher = inner?.let {
            val recipient = requireNotNull(recipientPublicKey) { "An inner layer needs a recipient key" }
            Nip44.encrypt(gson.toJson(it), recipient, sender.privateKeyHex)
        }
        val envelope = ShieldEnvelopeJson(
            version = VERSION,
            chainId = broadcast.chainId,
            sender = sender.publicKeyHex,
            gateway = gatewayPublicKey,
            recipient = recipientPublicKey,
            createdAt = createdAtMillis,
            inner = innerCipher,
            broadcast = broadcastCipher,
        )
        return Nip17.wrap(
            sender = sender,
            recipientPublicKeyHex = gatewayPublicKey,
            content = gson.toJson(envelope),
            createdAt = (createdAtMillis / 1_000).toInt(),
        )
    }

    fun open(event: NostrEvent, gateway: NostrIdentity): OpenedShield {
        val rumor = Nip17.unwrap(event, gateway)
        return openEnvelope(rumor.content, gateway)
    }

    fun openEnvelope(envelopeJson: String, gateway: NostrIdentity): OpenedShield {
        val envelope = gson.fromJson(envelopeJson, ShieldEnvelopeJson::class.java)
            ?: throw IllegalArgumentException("Invalid Shield envelope")
        require(envelope.version == VERSION) { "Unsupported Shield Wrap version" }
        require(envelope.gateway == gateway.publicKeyHex) { "Envelope is for another gateway" }
        val broadcast = gson.fromJson(
            Nip44.decrypt(envelope.broadcast, Nip44.conversationKey(gateway.privateKeyHex, envelope.sender)),
            ShieldBroadcastJson::class.java,
        ) ?: throw IllegalArgumentException("Invalid broadcast layer")
        require(broadcast.rawTxs.isNotEmpty()) { "Broadcast layer has no transactions" }
        require(broadcast.chainId == envelope.chainId) { "Chain mismatch between layers" }
        return OpenedShield(
            envelope = envelope,
            broadcast = ShieldBroadcast(
                chainId = broadcast.chainId,
                safe = broadcast.safe,
                allowedTargets = broadcast.allowedTargets,
                rawTxs = broadcast.rawTxs,
                cached = broadcast.cached,
            ),
            sender = envelope.sender,
        )
    }

    fun openInner(envelopeJson: String, recipient: NostrIdentity): ShieldInner {
        val envelope = gson.fromJson(envelopeJson, ShieldEnvelopeJson::class.java)
            ?: throw IllegalArgumentException("Invalid Shield envelope")
        require(envelope.recipient == recipient.publicKeyHex) { "Inner layer is for another recipient" }
        val cipher = requireNotNull(envelope.inner) { "Envelope has no inner layer" }
        val inner = gson.fromJson(
            Nip44.decrypt(cipher, Nip44.conversationKey(recipient.privateKeyHex, envelope.sender)),
            ShieldInnerJson::class.java,
        ) ?: throw IllegalArgumentException("Invalid inner layer")
        return ShieldInner(
            memo = inner.memo,
            chainId = inner.chainId,
            safe = inner.safe,
            to = inner.to,
            amount = inner.amount,
            txHashes = inner.txHashes,
        )
    }

    fun receiptEvent(gateway: NostrIdentity, senderPublicKey: String, chainId: Long, receipt: ShieldReceipt): NostrEvent {
        val payload = ShieldReceiptJson(
            version = VERSION,
            chainId = chainId,
            txHash = receipt.txHash,
            blockNumber = receipt.blockNumber.toString(),
            confirmations = receipt.confirmations,
            status = receipt.status,
            error = receipt.error,
        )
        return Nip17.wrap(gateway, senderPublicKey, gson.toJson(payload))
    }

    fun openReceipt(event: NostrEvent, sender: NostrIdentity): ShieldReceipt {
        val rumor = Nip17.unwrap(event, sender)
        val payload = gson.fromJson(rumor.content, ShieldReceiptJson::class.java)
            ?: throw IllegalArgumentException("Invalid settlement receipt")
        return ShieldReceipt(
            txHash = payload.txHash,
            blockNumber = BigInteger(payload.blockNumber),
            confirmations = payload.confirmations,
            status = payload.status,
            error = payload.error,
        )
    }

    internal fun jsonOf(receipt: ShieldReceipt): String = gson.toJson(receipt)
}
