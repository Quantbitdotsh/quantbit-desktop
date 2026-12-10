# QUANTBIT Desktop 0.3.0 Pilot

**Status: release candidate, not published.** This is an unsigned Windows pilot. It is not a
production security release, not audited, and the value layer is testnet-only.

## What is new since 0.2.0-pilot

### Quantbit Safe (Vault) — In development, testnet only

- A **Vault** channel in the rail with a `VAULT` conversation mode.
- Open a `Quantbit Safe Backup v1` file or create a Safe with a DPAPI-sealed wallet key. Creation
  forces a backup file and a passphrase re-entry before the Safe is used.
- Reads the OTP position from storage slot 1 and rejects a backup from another seed.
- Deposit, transfer and withdraw run through approve → commit → reveal with
  Signed / Submitted / Included / Confirmed phases and per-phase error copy.
- Recharge consumes H0, writes a fresh seed backup and forces re-entry when the chain is exhausted.
- History decodes Safe events from `eth_getLogs` over a configured deploy block.

Verified on a local anvil node (chain id 46630): create → backup → deposit → transfer → withdraw →
history, plus a controller integration test. **No testnet factory is deployed yet**, so the Vault
has no public network to point at.

### Shield Wrap v0 — In development, protocol and demo only

- Offline signing with a cached nonce, fee estimate and block reference; the cache age is shown.
- Three layers: NIP-17 outer gift wrap, a gateway-sealed broadcast layer with ordered raw
  transactions, and a recipient-sealed memo layer.
- Gateway mode broadcasts only allowlisted targets and returns a signed settlement receipt.
- States: Signed → Wrapped → Accepted by relay → Broadcast → Confirmed. Relay acceptance is never
  shown as delivery.

Verified by the local two-client demo and unit/integration tests. There is **no Shield Wrap panel in
the window yet** and **no public relay is deployed**.

### Relay configuration

`quantbit-relay` now contains the deployable nostr-rs-relay configuration, Dockerfile, Railway
config, retention and smoke test. It is not deployed; the Railway trial expired.

## Unchanged

- Private conversations use NIP-44 v2 inside NIP-17 gift wraps over a loopback staging relay.
- Public channels are signed kind 20000 events and remain plaintext.
- Identity is protected per Windows user with DPAPI; corrupt data fails closed.
- Outbox, messages and receipts are in memory only.

## Checks and limits

- Desktop tests: 84 tests, one known pre-existing failure (`Nip44Test` checksum on a Windows CRLF
  checkout; the Git blob matches the expected SHA-256 and the file is unchanged by this release).
- `valueCore`: 19+ tests, including keccak/ABI/EIP-712/secp256k1 vectors, Backup v1, DPAPI and RPC.
- Anvil integration: valueCore create/deposit/transfer/withdraw; VaultController; Shield gateway.
- Packaging produces an unsigned per-user installer; Authenticode reports `NotSigned`.
- Classical cryptography only. The OTP chain is hash-based, but the account signature is ECDSA and
  the backup and transport are not post-quantum.
- The voucher/air-budget path remains one-factor; the emergency path is wallet-key only after 180
  days. Prism Notes is Research and not implemented.
- No independent audit, no signed installer, no updater, no Windows BLE, no mesh transport, no
  public relay discovery or NIP-42 AUTH.

## Install

Download `QUANTBIT-Windows-0.3.0-Pilot-Setup.exe` from the release assets and run it. The Java
runtime is included. The installer is per-user, unsigned, and may trigger a SmartScreen or
unknown-publisher warning.

```powershell
Get-FileHash .\QUANTBIT-Windows-0.3.0-Pilot-Setup.exe -Algorithm SHA256
```

Compare with `SHA256SUMS.txt` in the same release. Unattended install: `/quiet`. Do not substitute
`/S` or `/D`.

The Vault requires a JSON-RPC endpoint and a factory address supplied through
`quantbit.vault.rpc`, `quantbit.vault.factory`, `quantbit.vault.tokens` and
`quantbit.vault.deployBlock` (or the matching `QUANTBIT_VAULT_*` environment variables). Without
them the channel reports that the Vault is not configured.
