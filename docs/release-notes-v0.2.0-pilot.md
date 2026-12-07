# QUANTBIT Desktop 0.2.0 Pilot

Native Windows pilot with the official QUANTBIT pixel-arch mark, a preview-aligned workspace, protected identity and private peer messaging over a local staging relay. This is an **unsigned prerelease**, not a production security release or an out-of-the-box public messenger.

## Install

Download `QUANTBIT-Windows-0.2.0-Pilot-Setup.exe` and run it. The Java runtime is included; no separate JDK is required. The installer creates a per-user Start Menu entry.

The installer is unsigned, so Windows may show an unknown-publisher or SmartScreen warning. Verify the file against `SHA256SUMS.txt` before installing:

```powershell
Get-FileHash .\QUANTBIT-Windows-0.2.0-Pilot-Setup.exe -Algorithm SHA256
```

For unattended installation with the default per-user location:

```powershell
.\QUANTBIT-Windows-0.2.0-Pilot-Setup.exe /quiet
```

Do not substitute `/S` or `/D` for this installer.

## New in this pilot

- Official owner-supplied pixel-arch logo on the interface, window and installer.
- Preview-aligned channel rail, peer conversation, bottom-aligned message bubbles and pinned composer.
- An observed relay-transport panel on wide windows; no simulated mesh hops or delivery.
- Per-user Windows DPAPI identity protection, with fail-closed handling for corrupt or unavailable identity data.
- Private peer messaging using NIP-44 v2 and NIP-17 gift wraps; public channel content remains plaintext.
- Signed application delivery/read receipts kept distinct from relay `OK` acceptance.
- Bounded in-memory private outbox, reconnect and replay handling.
- Accessible peer controls, per-peer drafts, message anatomy and reduced-motion support.

## Validation

- 61 JVM and Compose tests pass with zero failures and zero skipped tests.
- Official NIP-44 v2 vectors, NIP-17 wrapping, DPAPI reload/tamper handling and queue recovery are tested with synthetic identities.
- Two-way native private exchange, recipient delivery/read receipts, anatomy and reduced motion were inspected.
- 55 packaged runtime dependencies have recognized licence declarations.
- Installation with `/quiet`, application startup and MSI uninstall with `/qn` were exercised locally.
- Wide and compact workspace screenshots are included in `docs/screenshots/`.

## Important limitations

The installed app requires a **local staging relay**; no public relay is configured or deployed by this release.

- No Windows BLE implementation or physical BLE validation.
- No kind 10050 inbox discovery, NIP-42 AUTH or public-client interoperability validation.
- Outbox, conversation history and receipt state are in-memory; DPAPI protects the identity, not conversation history.
- NIP-44/NIP-17 does not provide forward secrecy, post-compromise security or post-quantum security. Metadata is not completely hidden.
- No independent application security audit, production signing, updater or NVDA/JAWS certification.

Source, documentation and validation evidence: <https://github.com/Quantbitdotsh/quantbit-desktop>

Protocol adaptations use `permissionlesstech/bitchat-android` at the pinned commit recorded in `NOTICE.md`. GNU GPL version 3 is preserved.
