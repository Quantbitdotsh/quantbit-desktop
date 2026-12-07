# Publication readiness

## Local pilot boundary

QUANTBIT desktop is a native Windows debug pilot for a synthetic public channel over a local relay. It is not a production security release. The application does not provide Windows BLE, persistent identity or message storage, private desktop conversations, recipient delivery/read receipts, public-relay validation, an updater, or production signing.

No desktop repository or binary has been published by this work. There is no authorized download URL for this pilot yet. Do not create a public repository, release, deployment, or update channel without the owner's authorization for that destination and the exact content.

## Evidence included with the source

- `docs/desktop-support-matrix.md` separates implemented behavior from unsupported transports and claims.
- `docs/validation.md` records the executed build, test and native-window checks.
- `docs/screenshots/` contains native screenshots with synthetic messages only.
- `LICENSE.md`, `NOTICE.md` and `THIRD_PARTY_NOTICES.md` preserve GPL provenance, modifications and dependency licence information.
- `packaging/common/` places the licence, modification notice, font licences and debug-build explanation into the application image.

## Before an authorized external release

1. Obtain owner approval for the public repository destination and the sanitized source, history, documents and screenshots.
2. Publish corresponding GPL source with the same protocol baseline, modifications and dependency records. A binary-only release is not the intended distribution model for this derivative.
3. Inspect packaged third-party notices and verify that the image contains the expected GPL, modification and font licence files.
4. Record a fresh `gradlew :desktopApp:check :desktopApp:packageDistributionForCurrentOS` result and execute the produced image on the supported Windows target.
5. Keep the debug pilot label until the remaining transport and security limitations are explicitly addressed. Do not label the image as a signed production installer; the observed Authenticode status is `NotSigned`.
6. Choose signing, update and distribution mechanisms separately. Do not reuse another project's signing identity or publishing credentials.

## Accessibility validation boundary

Compose semantics and keyboard tests cover channel selection, composer state, accessible action names, dialog dismissal and reduced-motion settings. The native package includes the `jdk.accessibility` module. Java Access Bridge is disabled by default on Windows, and no NVDA/JAWS test has been performed. Do not claim screen-reader certification or complete WCAG conformance from the current evidence.

## Cryptography and protocol boundary

The pilot retains selected Nostr protocol implementations and their compatibility identifiers from the pinned upstream. NIP-44 primitives have a JVM round-trip test, but no private desktop conversation is implemented. Public kind 20000 messages are plaintext. Relay `OK` is only an acceptance signal from the local fixture. No independent cryptographic audit, public relay interoperability test, physical BLE test or recipient delivery proof is claimed.
