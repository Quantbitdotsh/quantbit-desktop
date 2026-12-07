# QUANTBIT desktop

Native Windows desktop pilot built with Kotlin and Compose Multiplatform.

## Current stage

The project is being built and validated locally. It is not a production security release and does not claim physical BLE delivery, real public-relay delivery, multi-hop routing, or post-quantum encryption.

The initial architecture separates JVM protocol components, a desktop-specific local relay client, and a native Compose interface. Android Bluetooth code is not assumed to work on Windows.

## Build

Requirements: JDK 21.

```bash
./gradlew :desktopApp:desktopTest
./gradlew :desktopApp:run
./gradlew :desktopApp:packageDistributionForCurrentOS
```

The last command creates a local debug application image, not a signed production installer.

## Validation

The current relay stage passes 17 JVM tests. They cover signed events, NIP-44 round trips, positional Nostr request serialization, two-way WebSocket exchange through a loopback fixture, tamper rejection, replay deduplication, relay acceptance versus recipient delivery, draft preservation, and bounded route metadata. All identities and messages are synthetic; tests never contact a public relay.

The native interface and application image are still being implemented and are not yet validated.

## Upstream and licences

Protocol adaptations use `permissionlesstech/bitchat-android` at commit `b1d754870f9adad7fd7cb5004ad465a139a679ad`. The operative licence is GNU GPL version 3; see `LICENSE.md` and `NOTICE.md`.

Space Grotesk and IBM Plex Mono are bundled with their SIL Open Font License texts. No runtime download of these fonts is required.
