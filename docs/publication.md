# Publication

## Official destination

- Source: <https://github.com/Quantbitdotsh/quantbit-desktop>
- Windows pilot prerelease: <https://github.com/Quantbitdotsh/quantbit-desktop/releases/tag/v0.2.0-pilot>
- Installer asset: [`QUANTBIT-Windows-0.2.0-Pilot-Setup.exe`](https://github.com/Quantbitdotsh/quantbit-desktop/releases/download/v0.2.0-pilot/QUANTBIT-Windows-0.2.0-Pilot-Setup.exe)
- Checksum asset: [`SHA256SUMS.txt`](https://github.com/Quantbitdotsh/quantbit-desktop/releases/download/v0.2.0-pilot/SHA256SUMS.txt)

The owner authorized publication of the sanitized QUANTBIT desktop source and a user-installable Windows pilot to the official QUANTBIT GitHub account. This is an unsigned prerelease, not a production security release or a signed installer.

## Included evidence

- `docs/desktop-support-matrix.md` separates implemented behavior from unsupported transports and claims.
- `docs/validation.md` records the executed build, test, installation, uninstall and native-window checks.
- `docs/screenshots/` contains native screenshots with synthetic messages only.
- `docs/runtime-licences.md` audits every runtime third-party JAR against resolved dependency metadata.
- `LICENSE.md`, `NOTICE.md` and `THIRD_PARTY_NOTICES.md` preserve GPL provenance, modifications and dependency licence information.
- `packaging/common/` places licences, modification notices and the installation boundary inside the application image.

## Release checks

Before creating the release:

1. Inspect the complete source history for credentials, private data and local machine paths.
2. Run the full Gradle checks and packaging, plus the dependency-audit unit tests and runtime audit.
3. Verify the installer with `/quiet`, open the installed application and uninstall it with the registered MSI product command plus `/qn`.
4. Preserve the pinned upstream GPL-3.0 provenance and include all resolved dependency licence results and required notices.
5. Upload only the unsigned pilot installer, its SHA-256 file and sanitized source/release notes. No signing identity, device log, credential or personal content is included.
6. Verify the public repository, release metadata, public asset download and checksum after publication.

## Accessibility validation boundary

Compose semantics and keyboard tests cover channel selection, composer state, accessible action names, dialog dismissal and reduced-motion settings. The native package includes `jdk.accessibility`. Java Access Bridge is disabled by default on Windows, and no NVDA/JAWS test has been performed. Do not claim screen-reader certification or complete WCAG conformance from the current evidence.

## Cryptography and protocol boundary

The pilot retains selected Nostr protocol implementations and their compatibility identifiers from the pinned upstream. The current prerelease implements NIP-44 v2 and NIP-17 private messaging over a loopback staging relay, with official encryption vectors, signed application receipts and DPAPI-protected identity. Public kind 20000 messages remain plaintext. Relay `OK` is only relay acceptance, not recipient delivery.

The `v0.2.0-pilot` prerelease includes private conversations and the preview-aligned official-brand workspace. The older `v0.1.0-pilot` remains a separate public-channel-only release. No public deployment of the staging relay is authorized or performed. kind 10050 inbox discovery and NIP-42 AUTH are absent; public-client interoperability is not validated. NIP-44/NIP-17 does not provide forward secrecy, post-compromise security or post-quantum security, and metadata is not completely hidden. No independent application security audit or physical BLE test is claimed.

## Installation boundary

The installer includes a Java runtime and creates a per-user Start Menu entry. Windows may warn about the unsigned publisher. Users should verify the SHA-256 checksum. `/quiet` selects unattended installation with the default per-user location; `/S` and `/D` are not supported substitutions. The installed app requires a local relay fixture for messaging; it does not provide an out-of-the-box public messenger or Windows BLE transport.

## Public verification — v0.2.0-pilot

- Release target: `55e705feb5193170279110e16ea347486094fd0e`.
- `v0.2.0-pilot` is a public prerelease, not a draft, with the friendly Windows installer and `SHA256SUMS.txt`.
- Both public assets return HTTP 200 without authentication. The installer is 77,780,992 bytes and its SHA-256 is `1216d90a2588822957efaf178e05a62c4d4c82603dfe3209c0dd5a9a8983231a`.
- The public installer passes the published checksum and matches the locally installed, launched and uninstalled package.
- The official pixel-arch source mark is publicly accessible and byte-identical to the local bundled asset.

## Future external changes

New destinations, production signing, update services, paid services or expanded transport claims require separate authorization and validation. Do not reuse another project's signing identity or publishing credentials.
