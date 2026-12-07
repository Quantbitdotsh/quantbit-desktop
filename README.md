# QUANTBIT desktop

Native Windows desktop pilot built with Kotlin 2.4.20 and Compose Multiplatform 1.12.0. The interface uses the Prism Lattice direction with local Space Grotesk and IBM Plex Mono fonts.

The pilot provides an accessible synthetic channel selector, composer, local relay connection state, message timeline and six-layer message anatomy. It uses signed Nostr-compatible kind 20000 events with `g=s` over a loopback WebSocket relay. Public channel content is plaintext. Relay `OK` means **accepted by the local relay**, not delivered to a recipient.

## Support boundary

This is not a production security release. Windows BLE and mesh routing are not implemented or simulated. There is no persistent identity/message vault, private desktop conversation, recipient delivery/read receipt, public-relay validation, independent cryptographic audit, signed installer or updater. The application creates an ephemeral in-memory identity and stores no messages between sessions.

See `docs/desktop-support-matrix.md` for the full support matrix and `docs/publication.md` before distributing anything externally.

## Build and verify

Requirements: JDK 21.

```bash
./gradlew :desktopApp:desktopTest
./gradlew :desktopApp:check
./gradlew :desktopApp:packageDistributionForCurrentOS
```

`check` includes strict Kotlin compilation with warnings as errors, Compose compatibility checks, source contracts, and all JVM/Compose tests. No standalone linter is configured. The current suite has **27 passing tests, zero failures and zero skipped tests**.

The packaging command creates an **unsigned local debug application image**, not a production installer:

```text
desktopApp/build/compose/binaries/main/app/QUANTBIT/QUANTBIT.exe
```

The image includes its runtime, `jdk.accessibility`, GPL/notice files and font licences. Build outputs are ignored by Git and are not published automatically.

## Run with a real local fixture

```bash
./gradlew :desktopApp:runLocalRelayDemo
```

This debug-only task starts a loopback MockWebServer fixture on an ephemeral port and the native application. A synthetic peer publishes a real signed event to the fixture, and the application receives it through its WebSocket subscription. You can type a synthetic message and send it with the button or Ctrl+Enter, then inspect its anatomy. No public relay, live location, personal contact or persistent private key is used.

Use `-PcompactDemo=true` for the compact window. The fixture, its identities, MockWebServer and the test runner stay in `desktopTest` and are not included in the packaged application.

`./gradlew :desktopApp:run` launches without starting the fixture. In that state the interface reports that the local relay is unavailable rather than simulating a connection.

## Validation

The 27 tests cover signed events, NIP-44 round trips, positional Nostr request serialization, two-way WebSocket exchange, tamper rejection, replay deduplication, relay acceptance versus recipient delivery, draft preservation, bounded route metadata, accessible UI state, compact reduced-motion controls, contrast, security-copy boundaries and the JVM launcher entry point.

Native-window checks include actual send/receive, relay acknowledgement, anatomy, Escape, reduced motion, compact layout and execution of the packaged debug image. See `docs/validation.md` and `docs/screenshots/`. NVDA/JAWS validation is not claimed.

## Upstream and licences

Protocol adaptations use `permissionlesstech/bitchat-android` at commit `b1d754870f9adad7fd7cb5004ad465a139a679ad`. The operative licence is GNU GPL version 3; see `LICENSE.md` and `NOTICE.md`. Compatibility package identifiers in inherited protocol sources are retained and are not displayed as the product name.

Space Grotesk and IBM Plex Mono are bundled with their SIL Open Font License texts. No runtime font download is required. Runtime dependency licences are recorded in `THIRD_PARTY_NOTICES.md`.
