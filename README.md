# QUANTBIT desktop

Native Windows desktop pilot built with Kotlin 2.4.20 and Compose Multiplatform 1.12.0. The interface uses the Prism Lattice direction with local Space Grotesk and IBM Plex Mono fonts, plus the owner-supplied official pixel-arch mark. Its preview-aligned workspace places channels beside the conversation and a pinned composer, with an observed relay-transport panel on wide windows.

The pilot provides an accessible synthetic channel selector, private peer composer, connection state, scrollable message timeline and six-layer message anatomy. Public channels use signed Nostr-compatible kind 20000 events with `g=s` and remain plaintext. Private peers use NIP-44 v2 encrypted payloads in signed NIP-17 gift wraps over a loopback staging relay. Relay `OK` means **accepted by the relay**; recipient delivery and read receipts are separate application-level signals.

## Support boundary

This is not a production security release. Windows BLE and mesh routing are not implemented or simulated. Private identities are protected per Windows user with DPAPI; corrupt data fails closed rather than silently creating a new identity. Outbox, messages and receipts remain in memory and are lost when the application closes. Public-relay discovery/authentication and interoperability are not implemented or validated, and there is no independent cryptographic audit, signed installer or updater.

See `docs/desktop-support-matrix.md` for the full support matrix and `docs/publication.md` before distributing anything externally.

> **Release candidate 0.3.0-pilot.** It adds the testnet-only Vault (Quantbit Safe) and the Shield Wrap demo. It is prepared but **not published**; the public download below remains `v0.2.0-pilot` until the owner publishes the candidate. Release notes: `docs/release-notes-v0.3.0-pilot.md`; checklist: `docs/release-checklist-v0.3.0-pilot.md`.

## Install the Windows pilot

**[Download the Windows pilot installer](https://github.com/Quantbitdotsh/quantbit-desktop/releases/download/v0.2.0-pilot/QUANTBIT-Windows-0.2.0-Pilot-Setup.exe)**

Download `QUANTBIT-Windows-0.2.0-Pilot-Setup.exe` from the [v0.2.0-pilot release](https://github.com/Quantbitdotsh/quantbit-desktop/releases/tag/v0.2.0-pilot) and run it. The installer includes the Java runtime, so a separate JDK is not required. It installs for the current user and creates a Start Menu entry. The setup is unsigned; Windows may show an unknown-publisher or SmartScreen warning. This is not a signed production release.

Check the downloaded file against `SHA256SUMS.txt` in the same release:

```powershell
Get-FileHash .\QUANTBIT-Windows-0.2.0-Pilot-Setup.exe -Algorithm SHA256
```

For an unattended installation with the default per-user location, use `.\QUANTBIT-Windows-0.2.0-Pilot-Setup.exe /quiet`. Do not substitute `/S` or `/D` for this package. Installation and uninstallation were exercised locally, and the installed application was opened and inspected. See `docs/validation.md`.

The installed application supports a **local relay pilot**, not an out-of-the-box public messenger. Without a local relay it reports that the relay is unavailable. Public channel content is plaintext. Private conversations are encrypted, but relay discovery/authentication, persistent conversation history, Windows BLE and production signing remain outside this pilot.

Source: <https://github.com/Quantbitdotsh/quantbit-desktop>

## Build and verify

Requirements: JDK 21.

```bash
./gradlew :desktopApp:desktopTest
./gradlew :desktopApp:check
./gradlew :desktopApp:packageDistributionForCurrentOS
```

`check` includes strict Kotlin compilation with warnings as errors, Compose compatibility checks, source contracts, and all JVM/Compose tests. No standalone linter is configured. The current suite has **61 passing tests, zero failures and zero skipped tests**.

The packaging command creates an unsigned local application image and a per-user Windows `.exe` pilot installer:

```text
desktopApp/build/compose/binaries/main/app/QUANTBIT/QUANTBIT.exe
desktopApp/build/compose/binaries/main/exe/QUANTBIT-0.2.0.exe
```

The image and installer include the runtime, `jdk.accessibility`, QUANTBIT icon, GPL/notice files and dependency/font licences. Build outputs are ignored by Git and are only uploaded to the authorized pilot release.

## Run with a real local fixture

```bash
./gradlew :desktopApp:runLocalRelayDemo
```

This debug-only task starts a loopback MockWebServer fixture on an ephemeral port and the native application. A synthetic peer publishes a real signed event to the fixture, and the application receives it through its WebSocket subscription. You can type a synthetic message and send it with the button or Ctrl+Enter, then inspect its anatomy. No public relay, live location, personal contact or persistent private key is used.

Use `-PcompactDemo=true` for the compact window. Run `./gradlew :desktopApp:runPrivateRelayDemo` to open two native private clients against a separate loopback staging relay. A sends a disposable fixture message to B; replies, recipient delivery/read receipts and private anatomy can then be exercised. No public relay is contacted.

The fixtures, their identities, MockWebServer and the test runner stay in `desktopTest` and are not included in the packaged application.

`./gradlew :desktopApp:run` launches without starting the fixture. In that state the interface reports that the local relay is unavailable rather than simulating a connection.

## Validation

The 61 tests cover signed events, official NIP-44 v2 vectors, NIP-17 wrapping, DPAPI identity reload/tamper handling, positional Nostr request serialization, two-way private WebSocket exchange, offline replay/reconnect, signed delivery/read receipts, per-peer drafts, accessible private/public UI state, compact reduced-motion controls, contrast, security-copy boundaries and the JVM launcher entry point.

Native-window checks include actual send/receive, relay acknowledgement, anatomy, Escape, reduced motion, compact layout and execution of the packaged debug image. `powershell -File scripts/verify-installation.ps1` verifies installation, current packaged resources, application startup and clean uninstall. See `docs/validation.md` and `docs/screenshots/`. NVDA/JAWS validation is not claimed.

## Upstream and licences

Protocol adaptations use `permissionlesstech/bitchat-android` at commit `b1d754870f9adad7fd7cb5004ad465a139a679ad`. The operative licence is GNU GPL version 3; see `LICENSE.md` and `NOTICE.md`. Compatibility package identifiers in inherited protocol sources are retained and are not displayed as the product name.

Space Grotesk and IBM Plex Mono are bundled with their SIL Open Font License texts. No runtime font download is required. Runtime dependency licences are recorded in `THIRD_PARTY_NOTICES.md` and the complete 55-artifact audit in `docs/runtime-licences.md`.

After packaging, reproduce the licence audit with:

```bash
python -m unittest scripts/test_audit_runtime_licenses.py
python scripts/audit_runtime_licenses.py
```

The audit reads resolved Gradle artifacts and their POMs, including the extracted Skiko native library, and fails on unknown licences.
