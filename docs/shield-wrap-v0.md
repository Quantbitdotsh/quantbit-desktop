# Shield Wrap v0

Status: **In development**. Classical cryptography only (NIP-44 v2 + NIP-17). This is not post-quantum.

Shield Wrap carries a signed Safe transaction from an offline desktop client through a Nostr relay to a
gateway that broadcasts it. The relay stores an opaque gift wrap; it never sees the chain transaction,
the sender identity or the memo.

## Layers

```
outer     NIP-17 gift wrap (kind 1059), ephemeral wrapper key -> gateway pubkey
            content = NIP-44(envelope JSON, wrapper/gateway conversation key)
              envelope:
                version, chainId, sender (Nostr pubkey), gateway pubkey, createdAt
                inner      NIP-44(signed tx summary + memo, sender/recipient key)
                broadcast  NIP-44(raw signed transactions + cache reference, sender/gateway key)
```

- **Inner layer.** `{memo, chainId, safe, to, amount, txHashes}` sealed to the recipient's Nostr key. The
  gateway cannot read it. The sender may forward the envelope to the recipient out of band; the recipient
  opens it with `openInner`.
- **Broadcast layer.** `{chainId, safe, rawTxs: [hex], cached: {...}}` sealed to the gateway. `rawTxs`
  is ordered: for a commit-reveal Safe action it holds the commit transaction and the pre-signed reveal.
- **Outer layer.** Reuses `Nip17.wrap`. The wrapper key is ephemeral, so the relay cannot link the event
  to the sender's identity key.

The memo is never sent to the relay in plaintext, and the relay never receives an OTP seed or a wallet
private key. Every ciphertext uses NIP-44 v2, which is classical ECDH + ChaCha20; a future hybrid suite
replaces it.

## Offline signing

1. While online, the client caches `nonce`, `maxPriorityFeePerGas`, `maxFeePerGas`, `blockNumber`,
   `blockHash`, `chainId` and the capture time. The UI shows the cache age.
2. Offline, the user signs with the cached values:
   - transfer: `commitAction(transferHash(...))` and `finalizeTransfer(...)` with nonces `n` and `n+1`;
   - deposit: `approve`, `commitAction(depositHash(...))`, `deposit(...)` with `n`, `n+1`, `n+2`;
   - withdraw: `commitAction(withdrawHash(...))` and `withdraw(...)`.
3. The signed envelope enters a local queue with state `SIGNED`.

A stale cache can make the nonce wrong; the transaction then fails at the gateway and the sender sees
`Failed` with the RPC reason. Never hide the age.

## States

Sender:

| State | Meaning |
|---|---|
| `SIGNED` | raw transactions signed locally |
| `WRAPPED` | gift wrap built, queued for a relay |
| `ACCEPTED` | the relay returned `OK true`; not delivery, not broadcast |
| `BROADCAST` | the gateway returned a settlement receipt with a tx hash |
| `CONFIRMED` | the receipt reports at least one confirmation |
| `FAILED` | relay rejection, gateway error, revert or timeout, with a reason |

Recipient: `RECEIVED` (inner layer opened) is local to the recipient; the recipient does not observe
relay or gateway states.

Relay acceptance is never shown as delivery. The gateway receipt is the only evidence of broadcast.

## Gateway

Opt-in (`quantbit.gateway.enabled=true` plus a dedicated gateway Nostr key). The gateway:

1. subscribes to kind 1059 events tagged `#p` = its pubkey;
2. unwraps the gift wrap, decrypts the broadcast layer, checks `chainId` and that every `to` is the Safe;
3. broadcasts `rawTxs` in order, waiting for a receipt after each; when a later transaction needs a newer
   block timestamp, it waits for `block.timestamp` to advance;
4. publishes a settlement receipt to the sender as a NIP-17 gift wrap:
   `{txHash, blockNumber, status, confirmations}`.

The gateway never holds the OTP seed, cannot build new proofs, and cannot spend. It can only broadcast
transactions the owner already signed.

## Open questions

- Receipt signing: v0 signs the receipt with the gateway's Nostr key. A chain-anchored receipt is future work.
- Confirmation depth: v0 reports the receipt block and `latest - receipt + 1`; the sender waits for one
  confirmation before `CONFIRMED`.
- Relay list: v0 sends to the first reachable relay from the configured list. Multi-relay fan-out and
  dedupe are future work.
- The relay URL list is a client setting; the demo uses the loopback fixture.

## Run the two-client demo

Requires the local anvil fixture from `docs/value-core-e2e.md` (factory, token, mint to the
controller key) and a fresh chain per run:

```bash
ANVIL_RPC=http://127.0.0.1:8545 \
ANVIL_FACTORY=<FACTORY> \
ANVIL_TOKEN=<TOKEN> \
ANVIL_CONTROLLER_PK=0x59c6995e998f97a5a0044966f0945389dc9e86dae88c7a8412f4603b6b78690d \
./gradlew :desktopApp:runShieldWrapDemo
```

Client A creates the Safe if needed, caches nonce/fees/block, signs `approve + commit + deposit`
offline in one envelope, and publishes it to the loopback fixture. Client B is the gateway: it
unwraps the envelope, checks the chain id and the target allowlist, broadcasts in order, and
returns a settlement receipt. The demo prints the cache age and every state transition; the run
passes when the receipt is `CONFIRMED` and the Safe receipt balance is `1000000`.

`ShieldGatewayIntegrationTest` runs the same flow with assertions and is skipped unless the
`ANVIL_*` variables are set.
