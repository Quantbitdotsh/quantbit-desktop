# Desktop support matrix

This is a native Windows pilot, not a production security release. Checks describe only the QUANTBIT desktop module and its synthetic local fixtures.

| Capability | Status | Evidence and boundary |
| --- | --- | --- |
| Native Windows window | In implementation | Kotlin 2.4.20, Compose Multiplatform 1.12.0, JDK 21. Native screenshots are required before release. |
| Public synthetic channel `s` | In implementation | Nostr-compatible kind 20000 events with `g=s`; no live location. |
| Local relay publication | In implementation | Loopback WebSocket fixture. A relay `OK` means relay acceptance, not recipient delivery. |
| Two-way fixture receipt | In implementation | Two synthetic identities, real WebSocket connections, signature validation and event deduplication. |
| Six-layer message anatomy | In implementation | Describes the actual public-relay path. Unused and unknown layers must not be presented as observed. |
| Public-channel confidentiality | Not provided | Public kind 20000 content is plaintext. NIP-44 primitives are ported, but a private desktop conversation flow is not implemented. |
| Windows BLE discovery and mesh | Not available | Android Bluetooth APIs, routing and identity bridges are not reused as a Windows transport. No BLE success is simulated. |
| Recipient delivery/read receipts | Not implemented | No `DELIVERED`, `READ`, hop count or TTL observation is inferred from relay acceptance. |
| Persistent identity/message vault | Not implemented | The pilot creates an ephemeral in-memory identity and does not persist private keys or message history. |
| Public internet relays | Not validated | No public relay is contacted by tests or the debug demonstration. |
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

Protocol code is adapted from the pinned baseline. Cryptographic compatibility does not constitute an independent security audit. The final build, test, screenshot and packaging results must replace the implementation-stage entries above before publication.
