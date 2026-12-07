# QUANTBIT provenance and modification notice

Notice date: 7 December 2026

QUANTBIT desktop is a modified work that adapts selected protocol and visual concepts from:

- `permissionlesstech/bitchat-android`, commit `b1d754870f9adad7fd7cb5004ad465a139a679ad`
- QUANTBIT Android, commit `a465c416554bcca72c2650df0b97c0149525ba5d`

The upstream Android project is licensed under GNU GPL version 3. That licence is preserved in `LICENSE.md`. The desktop modifications, adapters, native window/application code, relay fixture, and regression tests are dated 7 December 2026 and are marked through the source history. JVM adaptations replace Android Base64 and logging and make Nostr request serialization explicitly use the sealed request type so the intended positional protocol frames are emitted. The desktop NIP-44 implementation is written against the current official v2 vectors; the inherited XChaCha payload helper is not used for new private messages. Windows identity persistence uses DPAPI through JNA rather than Android-specific identity storage. Private peer messages implement NIP-44 v2 content encryption, NIP-17 gift wraps and signed application delivery/read receipts over a loopback staging relay. Relay acceptance is kept distinct from recipient receipts; outbox and message history remain in memory. These changes do not imply an independent security audit.

The desktop pilot does not claim that Android Bluetooth transports, identities, or routing services work unchanged on Windows. Its support matrix must distinguish implemented local-relay behavior from unimplemented Windows BLE.

## Fonts and build tooling

Space Grotesk and IBM Plex Mono are sourced from `google/fonts` commit `4662aa00aa3cbe69de11428b65ead922c2ab9683`. Their SIL Open Font License texts are bundled under `desktopApp/src/desktopMain/resources/licenses/`.

The Gradle wrapper is retained from the pinned upstream. Third-party dependency versions are pinned in `desktopApp/build.gradle.kts` and retain their respective licences.

No private keys, credentials, local machine paths, device identifiers, personal messages, live location, or raw logs are included in this publication.

The official QUANTBIT pixel-arch mark was supplied by the project owner on 7 December 2026. The bundled interface, window and installer icons preserve its colours and transparency, with empty outer bounds trimmed and display sizes derived from that source. No third-party logo asset is used.

Corresponding source and release documentation are published at <https://github.com/Quantbitdotsh/quantbit-desktop>.
