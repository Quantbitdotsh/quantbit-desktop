# QUANTBIT Desktop 0.1.0 Pilot

Native Windows pilot with the Prism interface, a synthetic public channel and protocol-backed local relay messaging. This is an **unsigned prerelease**, not a production security release or a complete public messenger.

## Install

Download `QUANTBIT-Windows-0.1.0-Pilot-Setup.exe` and run it. The Java runtime is included; no separate JDK is required. The installer creates a per-user Start Menu entry.

The installer is unsigned, so Windows may show an unknown-publisher or SmartScreen warning. Verify the file against `SHA256SUMS.txt` before installing:

```powershell
Get-FileHash .\QUANTBIT-Windows-0.1.0-Pilot-Setup.exe -Algorithm SHA256
```

For unattended installation with the default per-user location:

```powershell
.\QUANTBIT-Windows-0.1.0-Pilot-Setup.exe /quiet
```

Do not substitute `/S` or `/D` for this installer.

## Included

- Synthetic channel `s`, composer, connection status and message timeline.
- Signed Nostr-compatible kind 20000 events over a local WebSocket relay.
- Relay-acknowledgement state that is explicitly not recipient delivery.
- Six-layer message anatomy with used, unused and unknown layers.
- Compact layout, local fonts, keyboard controls and reduced-motion support.
- Java runtime, QUANTBIT icon, GPL provenance and dependency/font notices.

## Validation

- 28 JVM and Compose tests pass with zero failures and zero skipped tests.
- Strict Kotlin compilation and Compose compatibility checks pass.
- Two-way real WebSocket exchange through a loopback fixture is verified.
- Installation with `/quiet`, launching the installed app, and MSI uninstall with `/qn` were exercised locally.
- Default and compact native windows, anatomy and reduced-motion behavior were inspected.

## Important limitations

The installed app reports an unavailable relay unless a local fixture is running. It is not an out-of-the-box public messenger.

- No Windows BLE implementation or physical BLE validation.
- No public-relay interoperability validation.
- Public channel content is plaintext.
- No private desktop conversation flow, persistent identity vault or recipient delivery/read receipts.
- No production signing, updater or NVDA/JAWS certification.

Source and documentation: <https://github.com/Quantbitdotsh/quantbit-desktop>

Protocol adaptations use `permissionlesstech/bitchat-android` at the pinned commit recorded in `NOTICE.md`. GNU GPL version 3 is preserved.
