# Desktop support matrix

This is a native Windows pilot, not a production security release. Checks describe only the QUANTBIT desktop module and its synthetic local fixtures.

| Capability | Status | Evidence and boundary |
| --- | --- | --- |
| Native Windows window | Verified locally | Kotlin 2.4.20, Compose Multiplatform 1.12.0, JDK 21. Default and compact native screenshots are inspected. |
| Public synthetic channel `s` | Implemented for the fixture | Signed Nostr-compatible kind 20000 events with `g=s`; no live location. |
| Local relay publication | Verified on loopback | Real WebSocket publication and `OK` handling. Acceptance means local relay acceptance, not recipient delivery. |
| Two-way fixture receipt | Verified on loopback | Two synthetic identities exchange messages in both directions; signature validation and replay deduplication are tested. |
| Composer and drafts | Verified | Blank drafts are retained without network activity. Accepted drafts clear; later edits and rejected drafts are preserved. |
| Six-layer message anatomy | Verified | Native and Compose UI checks show used/unused layers for the actual relay path. Hops and TTL are not invented. |
| Keyboard and reduced motion | Verified within Compose | Accessible action names, channel selection, Ctrl+Enter, dialog Escape and immediate reduced-motion paths are tested. Compact layout retains the motion control. |
| Readable text contrast | Verified for text tokens | Ink 100/62/50 are tested at 4.5:1 or higher against the ground. Spectral colors are used for strokes/marks rather than low-contrast small text. |
| Windows image and installer | Built, installed, launched and uninstalled locally | AppImage and per-user `.exe` installer with runtime, icon and notices. `/quiet` installation and `/qn` uninstall succeed. Authenticode status is `NotSigned`; this is not a production installer. |
| Public-channel confidentiality | Not provided | Public kind 20000 content is plaintext. NIP-44 primitives are ported, but a private desktop conversation flow is not implemented. |
| Windows BLE discovery and mesh | Not available | Android Bluetooth APIs, routing and identity bridges are not reused as a Windows transport. No BLE success is simulated. |
| Recipient delivery/read receipts | Not implemented | No recipient delivery, read receipt, hop count or TTL observation is inferred from relay acceptance. |
| Persistent identity/message vault | Not implemented | The pilot creates an ephemeral in-memory identity and does not persist private keys or message history. |
| Public internet relays | Not validated | No public relay is contacted by tests or the debug demonstration; the client accepts only local WebSocket endpoints. |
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
- Space Grotesk and IBM Plex Mono retain their bundled SIL Open Font License notices. Tink JVM 1.23.0 is Apache-2.0; other dependencies retain their respective licences.

Protocol code is adapted from the pinned baseline. Cryptographic compatibility does not constitute an independent security audit. See `docs/validation.md` for observed checks, `docs/publication.md` for external-release gates, and `THIRD_PARTY_NOTICES.md` for dependency licensing.
