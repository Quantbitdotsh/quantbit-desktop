package com.quantbit.desktop.shield

import com.bitchat.android.nostr.NostrEvent
import com.bitchat.android.nostr.NostrIdentity
import com.quantbit.desktop.relay.DesktopRelayClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sender-side Shield Wrap queue. States move Signed -> Wrapped -> Accepted by relay,
 * then Broadcast -> Confirmed only from a gateway settlement receipt.
 */
class ShieldSession(
    private val identity: NostrIdentity,
    private val gatewayPublicKey: String,
    private val relay: DesktopRelayClient,
) {
    private val _items = MutableStateFlow<List<ShieldItem>>(emptyList())
    val items: StateFlow<List<ShieldItem>> = _items.asStateFlow()

    fun signAndWrap(
        calls: List<ShieldCall>,
        privateKey: ByteArray,
        cached: CachedChainState,
        safe: String,
        recipientPublicKey: String?,
        memo: String,
        recipientAddress: String? = null,
        amount: String? = null,
        allowedTargets: List<String> = emptyList(),
    ): ShieldItem {
        val rawTxs = ShieldSigner.sign(calls, privateKey, cached)
        require(recipientPublicKey != null || memo.isBlank()) {
            "A memo needs a recipient key for the inner layer"
        }
        val inner = recipientPublicKey?.let { recipient ->
            ShieldInner(
                memo = memo,
                chainId = cached.chainId,
                safe = safe,
                to = recipientAddress,
                amount = amount,
                txHashes = rawTxs.map(ShieldSigner::txHash),
            )
        }
        val targets = (listOf(safe) + allowedTargets).distinct()
        val broadcast = ShieldBroadcast(cached.chainId, safe, targets, rawTxs, cached.toJson())
        val event = ShieldWrap.seal(identity, gatewayPublicKey, recipientPublicKey, broadcast, inner)
        val signed = ShieldItem(event.id, event.toJsonString(), rawTxs, ShieldState.SIGNED)
        _items.value = _items.value + signed
        return update(signed.copy(state = ShieldState.WRAPPED))
    }

    suspend fun send(itemId: String): ShieldItem {
        val item = _items.value.firstOrNull { it.id == itemId } ?: error("Unknown Shield item")
        return try {
            val event = NostrEvent.fromJsonString(item.eventJson) ?: error("Stored event is invalid")
            relay.publish(event)
            update(item.copy(state = ShieldState.ACCEPTED, error = null))
        } catch (error: Exception) {
            update(item.copy(state = ShieldState.FAILED, error = error.message ?: error::class.simpleName))
        }
    }

    fun onReceipt(event: NostrEvent) {
        val receipt = runCatching { ShieldWrap.openReceipt(event, identity) }.getOrNull() ?: return
        val item = _items.value.firstOrNull { candidate ->
            candidate.rawTxs.any { ShieldSigner.txHash(it).equals(receipt.txHash, ignoreCase = true) }
        } ?: return
        val state = when {
            receipt.error != null -> ShieldState.FAILED
            receipt.confirmations >= 1 -> ShieldState.CONFIRMED
            else -> ShieldState.BROADCAST
        }
        update(item.copy(state = state, receipt = receipt, error = receipt.error))
    }

    private fun update(item: ShieldItem): ShieldItem {
        _items.value = _items.value.map { if (it.id == item.id) item else it }
        return item
    }
}
