# Desktop pilot validation

## Current staging candidate

The working tree implements a native Windows private-message staging path alongside the original public local-relay flow. It is not a production security release, public messenger or signed public release. All fixtures use synthetic identities and messages; no live location, personal contact or real user key is used.

| Check | Observed result |
| --- | --- |
| Upstream baseline | `permissionlesstech/bitchat-android` commit `b1d754870f9adad7fd7cb5004ad465a139a679ad`, matched to the upstream remote. The operative GPL-3.0 file is preserved. |
| Full build and checks | `gradlew :desktopApp:desktopTest :desktopApp:check :desktopApp:packageDistributionForCurrentOS` succeeds. Kotlin warnings are errors and Compose compatibility checks pass. No standalone linter is configured. |
| JVM and Compose tests | **61 tests, 0 failures, 0 errors, 0 skipped** across 19 test suites. Five separate dependency-audit parser tests also pass. |
| Protected identity | Per-user Windows DPAPI through JNA protects the identity file. Reload returns the same identity, concurrent loads converge, plaintext is absent from the stored blob, and corrupt data fails closed without creating a replacement identity. |
| NIP-44 v2 | The official v2 vector resource is tested for conversation keys, message keys, padding, encryption/decryption, Unicode and tamper rejection. Invalid lengths and corrupted payloads fail without plaintext fallback. |
| NIP-17 | Unsigned kind 14 rumors are sealed as kind 13 and wrapped as kind 1059 with fresh random wrappers. Sender copies preserve the rumor ID. Outer signatures, seals and authorship are checked before acceptance. |
| Private two-way exchange | Two real native desktop clients exchange encrypted messages in both directions over loopback WebSocket connections. Relay replay and duplicate delivery are idempotent. |
| Receipt semantics | Relay `OK` means accepted by the relay. Signed application delivery/read receipts are separate. Native A→B and B→A exchanges, automatic delivery and user-triggered read actions were inspected. A false receipt reference is rejected. |
| Offline and reconnect | A bounded in-memory outbox survives relay outage and reconnect. Replay reaches a recipient that was offline. Queue limits and relay rejection preserve honest status; history and outbox do not survive application restart. |
| Peer/draft UI | Peer keys are validated before identity or network access. Drafts stay with their peer. Invalid identity data produces an error rather than silently replacing the key. The preview-aligned workspace uses a channel rail, conversation header, bottom-aligned message bubbles and a pinned composer. Wide windows add an observed relay-transport panel. Small windows retain the message, read/anatomy actions and composer without a zero-height timeline or page-level scrolling. |
| Private anatomy | Six layers show plaintext payload size, NIP-44 ECDH/content encryption and NIP-17 gift wrap. Noise, BLE and mesh are not shown as used on this route. Receipt limits, unknown hops and inapplicable TTL remain visible. |
| Public local flow | Signed kind 20000 `g=s` messages remain supported and plaintext. Relay acceptance is not presented as recipient delivery. |
| Native reduced motion | The native reduced-motion switch was enabled. Anatomy opens immediately, shows the private route and closes with Escape. Compose semantics and keyboard behavior are tested; NVDA/JAWS validation is not claimed. |

## Native screenshots

All screenshots contain synthetic messages and disposable fixture identities only. No live location, private contact, device identifier or local filesystem path is displayed.

The current workspace follows the preview's channel / conversation / transport composition and uses the owner-supplied official pixel-arch mark. The two-way reply, recipient read receipt, reduced motion and anatomy were exercised again after this visual redesign.

- [Wide private workspace and recipient read receipt](screenshots/desktop-workspace-private.png) — 1568×1007 pixels.
- [Compact private workspace and two-way reply](screenshots/desktop-workspace-compact.png) — 934×804 pixels.
- [Workspace anatomy and reduced motion](screenshots/desktop-workspace-anatomy.png) — 1568×1007 pixels.

The following captures document the earlier staging layout and are retained for its original protocol-validation history:

- [Private recipient delivery](screenshots/desktop-private-delivery.png) — 934×804 pixels.
- [Two-way encrypted reply](screenshots/desktop-private-reply.png) — 934×804 pixels.
- [Recipient read receipt and private composer](screenshots/desktop-private-read.png) — 934×804 pixels.
- [Private six-layer anatomy and reduced motion](screenshots/desktop-private-anatomy.png) — 934×804 pixels.
- [Private relay envelope and route metrics](screenshots/desktop-private-anatomy-route.png) — 934×804 pixels.

## Protocol and security boundaries

Only **loopback staging** is implemented and validated. No relay has been deployed publicly. kind 10050 inbox discovery and NIP-42 AUTH are not implemented, and interoperability with public relays or other NIP-17 clients has not been tested.

NIP-44/NIP-17 does not provide forward secrecy, post-compromise security or post-quantum security. This work has not received an independent application security audit. Gift wraps reduce content exposure but do not completely hide metadata. Receipts prove receipt and validation of an application event, not physical device possession or the real-world identity of its author.

DPAPI protects the private identity, not the entire conversation. Outbox, history and receipt state are in-memory. Windows BLE and mesh are unavailable and are never simulated as delivered. The installer remains unsigned and is not a production updater.

## Previously published v0.1.0-pilot

The following evidence belongs to the earlier public-channel pilot and must not be read as validation of this newer private-message candidate:

- The public repository is <https://github.com/Quantbitdotsh/quantbit-desktop>; the release is `v0.1.0-pilot`, marked as a prerelease.
- The previous suite had 28 tests. The release source commit is `f189d471a2dc8d00762c44385e64ffadb8b4972f`.
- Its unsigned installer and `SHA256SUMS.txt` were downloaded unauthenticated with HTTP 200. The installer size was 79,218,176 bytes and SHA-256 was `46c4e6773230df93bc03586da205804735fcefbdeed058c0305b04d60f95e983`.
- Installation with `/quiet`, application startup and uninstall with `/qn` were verified locally. No production signing was claimed.
- The old installer does **not** include the DPAPI, NIP-44/NIP-17 private conversation, outbox or recipient-receipt candidate described above.

## Current packaging evidence

The current candidate has been packaged locally. The runtime licence audit identifies **55 third-party JARs** from the actual packaged image and resolved Gradle artifacts, with no unknown licences. Tink is no longer present. JNA 5.19.1 is included under its Apache-2.0 option. The final verification script returned `Installed=True`, `RuntimeLicencesIncluded=True`, `ReadMeUpdated=True`, `Launched=True` and `Uninstalled=True`. The current local installer is **77,780,992 bytes**, with SHA-256 `1216d90a2588822957efaf178e05a62c4d4c82603dfe3209c0dd5a9a8983231a`; Authenticode reports `NotSigned`.

The unsigned local installer is `desktopApp/build/compose/binaries/main/exe/QUANTBIT-0.2.0.exe`.

The [`v0.2.0-pilot` prerelease](https://github.com/Quantbitdotsh/quantbit-desktop/releases/tag/v0.2.0-pilot) targets source commit `55e705feb5193170279110e16ea347486094fd0e`. Its friendly installer asset and `SHA256SUMS.txt` both returned HTTP 200 to unauthenticated downloads. The downloaded installer passed `sha256sum -c SHA256SUMS.txt`, its 77,780,992-byte size matched, and the checksum file was identical to the locally verified asset. The official logo downloaded from the public source repository was also byte-identical to the bundled source asset.

The older `v0.1.0-pilot` remains a separate public-channel-only release. No staging relay is publicly deployed, and no production signing or out-of-the-box public-messenger capability is claimed.

## v0.3.0-pilot release candidate (not published)

Local evidence only; no asset was uploaded.

- Version `0.3.0` (release tag planned: `v0.3.0-pilot`).
- Desktop tests: 84 tests, 1 pre-existing failure (`Nip44Test` CRLF checksum; Git blob unchanged), 2 skipped anvil tests.
- `valueCore`: crypto, backup, DPAPI, RPC and anvil integration suites pass.
- Packaging: `desktopApp/build/compose/binaries/main/exe/QUANTBIT-0.3.0.exe`, **78,047,232 bytes**.
- Local release asset: `dist/QUANTBIT-Windows-0.3.0-Pilot-Setup.exe`, SHA-256 `6098a9cf266170eddeb059cad054f1c0056ce08b205e718987e194a7e9cb6dfd`; Authenticode `NotSigned`.
- `scripts/verify-installation.ps1`: `Installed=True`, `RuntimeLicencesIncluded=True`, `ReadMeUpdated=True`, `Launched=True`, `Uninstalled=True`.
- `python scripts/audit_runtime_licenses.py`: 55 third-party JARs, no unknown licences; first-party `valueCore` is excluded and covered by the repository licence.
- The Vault is testnet-only and unconfigured without a factory address. No public relay is deployed. This candidate is not an audited or signed release.

Publication is gated on owner approval and must follow `docs/release-checklist-v0.3.0-pilot.md`.
