# Desktop support matrix

This is a native Windows pilot, not a production security release. Checks describe only the QUANTBIT desktop module and its synthetic local fixtures.

| Capability | Status | Evidence and boundary |
| --- | --- | --- |
| Native Windows window | Verified locally | Kotlin 2.4.20, Compose Multiplatform 1.12.0, JDK 21. Default and compact native screenshots are inspected. |
| Public synthetic channel `s` | Implemented for the fixture | Signed Nostr-compatible kind 20000 events with `g=s`; no live location. |
| Local relay publication | Verified on loopback | Real WebSocket publication and `OK` handling. Acceptance means local relay acceptance, not recipient delivery. |
| Two-way fixture receipt | Verified on loopback | Two synthetic identities exchange messages in both directions; signature validation and replay deduplication are tested. |
| Composer and drafts | Verified | Blank drafts are retained without network activity. Accepted drafts clear; later edits and rejected drafts are preserved. Private drafts are retained per peer. |
| Offline outbox and reconnect | Verified on staging loopback | Up to 64 pending private items are retained in memory across an outage. Replay, retry and bounded delivery state are tested; persistence across application restart is not provided. |
| Protocol confidentiality boundary | Limited to content encryption | NIP-44/NIP-17 does not provide forward secrecy, post-compromise security or post-quantum security. Gift-wrap metadata is not completely hidden. No plaintext fallback is used for private messages. |
| Six-layer message anatomy | Verified | Native and Compose UI checks show used/unused layers for the actual relay path. Hops and TTL are not invented. |
| Keyboard and reduced motion | Verified within Compose | Accessible action names, channel selection, Ctrl+Enter, dialog Escape and immediate reduced-motion paths are tested. Compact layout retains the motion control. |
| Readable text contrast | Verified for text tokens | Ink 100/62/50 are tested at 4.5:1 or higher against the ground. Spectral colors are used for strokes/marks rather than low-contrast small text. |
| Windows image and installer | Built, installed, launched and uninstalled locally | AppImage and per-user `.exe` installer with runtime, icon and notices. `/quiet` installation and `/qn` uninstall succeed. Authenticode status is `NotSigned`; this is not a production installer. |
| Public-channel confidentiality | Not provided | Public kind 20000 content remains plaintext; selecting a private peer uses a separate encrypted flow. |
| Private peer conversations | Verified on staging loopback | NIP-44 v2 encryption and NIP-17 gift wraps are exchanged by two real native clients. Official v2 vectors are tested; this is not an independent security audit or proof of public-client interoperability. |
| Windows BLE discovery and mesh | Not available | Android Bluetooth APIs, routing and identity bridges are not reused as a Windows transport. No BLE success is simulated. |
| Recipient delivery/read receipts | Verified on staging loopback | Signed application receipts are distinct from relay acceptance. They confirm processing or a user's read action, not identity authentication or physical device possession. |
| Value layer Vault (import, create, actions, history) | Verified in Compose tests and on local anvil | Unlock a Quantbit Safe Backup v1, resync the OTP position from storage slot 1, read receipt balances, create a Safe with a DPAPI-sealed wallet key, force the backup + passphrase re-entry, and run deposit, transfer and withdraw through commit-reveal with Signed/Submitted/Included/Confirmed phases. Recharge replaces an exhausted chain and forces a new backup. History decodes Safe logs from the configured deploy block. |
| Shield Wrap v0 (offline signing, relay, gateway) | Verified in tests and the local two-client demo | Sign a Safe batch with a cached nonce, fees and block, wrap it as NIP-17 with a gateway-sealed broadcast layer and a recipient-sealed memo, queue it for a configured relay list, and move through Signed → Wrapped → Accepted → Broadcast → Confirmed only from a gateway settlement receipt. Gateway mode broadcasts only allowlisted targets and returns a signed receipt. Classical NIP-44 cryptography; not post-quantum. |
| Protected identity persistence | Verified on Windows | The per-user identity is protected with DPAPI through JNA. Corrupt or unavailable data fails closed without silently creating a replacement identity. Outbox, history and receipts are still in-memory and are lost on restart. |
| Public internet relays | Not implemented | Only loopback staging is validated. kind 10050 inbox discovery and NIP-42 AUTH are not implemented; no public relay is contacted. |
| Screen-reader validation | Not completed | Compose semantics are tested and `jdk.accessibility` is packaged. Java Access Bridge is disabled by default; no NVDA/JAWS test is claimed. |
| macOS, iOS and Linux | Not included | This pilot is built and validated for Windows only. |
| Production signing and updater | Not included | Local packaging is a debug application image, not a signed production installer. |

## Baseline and licence

- Upstream: `permissionlesstech/bitchat-android`
- Pinned commit: `b1d754870f9adad7fd7cb5004ad465a139a679ad`
- Modified Android reference: `a465c416554bcca72c2650df0b97c0149525ba5d`
- Operative licence: GNU GPL version 3, copied from the upstream `LICENSE.md` into `LICENSE.md`.
- The upstream README and privacy policy contain public-domain/Unlicense language that conflicts with its GPL file. This project follows the operative GPL-3.0 licence and does not claim that the derivative is public domain.
- Package identifiers in inherited protocol files are retained for compatibility and provenance. They are not displayed as the product name.
- Space Grotesk and IBM Plex Mono retain their bundled SIL Open Font License notices. JNA 5.19.1 is distributed under its Apache-2.0 option; other dependencies retain their respective licences.

Protocol code is adapted from the pinned baseline. Cryptographic compatibility does not constitute an independent security audit. See `docs/validation.md` for observed checks, `docs/publication.md` for external-release gates, and `THIRD_PARTY_NOTICES.md` for dependency licensing.
