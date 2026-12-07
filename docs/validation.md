# Desktop pilot validation

## Verified result

The local Windows pilot is implemented and validated against its stated scope. It is not a production security release or a signed public release.

| Check | Observed result |
| --- | --- |
| Upstream baseline | `permissionlesstech/bitchat-android` commit `b1d754870f9adad7fd7cb5004ad465a139a679ad`, matched to the upstream remote. The operative GPL-3.0 file is preserved; conflicting public-domain statements are not relied on. |
| Full build and checks | `gradlew :desktopApp:check :desktopApp:packageDistributionForCurrentOS` succeeds. |
| JVM and Compose tests | **28 tests, 0 failures, 0 errors, 0 skipped** across 12 test suites. |
| Static checks | Kotlin warnings are errors; Compose compatibility checks pass. Security-copy contracts and readable-ink contrast checks pass. No standalone linter is configured. |
| Real relay exchange | Two synthetic clients exchange signed messages in both directions through real loopback WebSocket connections. Invalid signatures and non-loopback endpoints are rejected. |
| Delivery boundary | An accepted local relay `OK` produces `Sent`/“accepted by local relay”, never a recipient delivery or read claim. Route metadata is limited to 256 IDs and contains no message bodies. |
| Draft behavior | Empty input does not publish. Accepted input clears only after `OK`; subsequent edits and rejected input are preserved. |
| Native send/receive | A synthetic peer publishes through the fixture. A message typed into the native composer and submitted with Ctrl+Enter is accepted by the fixture and shown in the timeline. |
| Anatomy | Six layers show the observed relay path. The public payload is plaintext; BLE and mesh layers are not used. Route, payload size, unobserved hops and inapplicable TTL are visible. |
| Reduced motion | The switch works in default and compact layouts. Layer entry uses no spatial transition in reduced mode, the pointer effect is disabled, and the settled frame after Escape contains no dialog overlay. |
| Packaged application | The generated Windows AppImage opens the native interface and reports `LOCAL RELAY / UNAVAILABLE` when no fixture is running. |
| Windows installer | `scripts/verify-installation.ps1` passes `/quiet` installation, current README/licence checks, a working Start Menu target and application startup with the QUANTBIT icon. `/S` and `/D` are not supported substitutions for this installer. |
| Uninstall | The registered MSI product command with `/qn` exits 0 and removes the installed executable and Start Menu shortcut; the verification script confirms clean removal. |
| Accessibility module | `jdk.accessibility` is present in the packaged runtime image. Compose semantics and keyboard behavior are tested; NVDA/JAWS validation is not claimed. |
| Signing | Authenticode reports `NotSigned`. No production signing, installer or update channel is claimed. |

## Native screenshots

All screenshots contain synthetic messages and ephemeral/test identities only. No live location, private contact, device identifier or local filesystem path is displayed.

- [Packaged application without a fixture](screenshots/desktop-packaged-offline.png) — 1568×1007 pixels.
- [Application installed through the Windows installer](screenshots/desktop-installed.png) — 1568×1007 pixels.
- [Compact channel and BLE boundary](screenshots/desktop-compact.png) — 1059×867 pixels.
- [Real relay receipt, accepted composer send and reduced motion](screenshots/desktop-local-relay.png) — 1059×867 pixels.
- [Six-layer anatomy](screenshots/desktop-anatomy.png) — 1059×867 pixels.
- [Relay route and payload metrics](screenshots/desktop-anatomy-route.png) — 1059×867 pixels.

## Packaging and licence audit

- The application jar contains `desktop/strings.properties` and both bundled font licences.
- `LICENSE.md`, `NOTICE.md` and `THIRD_PARTY_NOTICES.md` are included in the image's resource directory.
- `LocalRelayFixture`, `LocalRelayDemoMain` and MockWebServer are not packaged.
- All 57 third-party runtime JARs are mapped to resolved Gradle artifacts and their POM licence declarations in `docs/runtime-licences.md`. Apache-2.0, MIT and BSD-3-Clause are the observed licences; no unknown declarations were accepted. Skiko's extracted DLL is matched to its original native artifact.
- The four dependency-audit parser/normalization tests pass. Standard licence texts, Bouncy Castle's original notice and Protobuf's original notice are bundled.
- No credential, private key, personal message, live location or local absolute path was found in the source/history scan.
- Authorized publication destination: <https://github.com/Quantbitdotsh/quantbit-desktop>, with the `v0.1.0-pilot` prerelease.

## Public verification

- The repository is public and GitHub detects its license as GNU GPL-3.0. The release source commit is `f189d471a2dc8d00762c44385e64ffadb8b4972f`.
- `v0.1.0-pilot` is marked as a prerelease and contains the Windows installer and `SHA256SUMS.txt`.
- Public, unauthenticated downloads of both assets return HTTP 200. The downloaded installer passes `sha256sum -c SHA256SUMS.txt` and the checksum file is identical to the local release file.
- Installer size: **79,218,176 bytes**. SHA-256: `46c4e6773230df93bc03586da205804735fcefbdeed058c0305b04d60f95e983`. The size and digest match the release metadata.
- The local installation verification finishes with `Installed=True`, `RuntimeLicencesIncluded=True`, `ReadMeUpdated=True`, `Launched=True`, and `Uninstalled=True`. No test application process remains.
- [Source repository](https://github.com/Quantbitdotsh/quantbit-desktop) · [Pilot release](https://github.com/Quantbitdotsh/quantbit-desktop/releases/tag/v0.1.0-pilot) · [Installer download](https://github.com/Quantbitdotsh/quantbit-desktop/releases/download/v0.1.0-pilot/QUANTBIT-Windows-0.1.0-Pilot-Setup.exe) · [SHA-256 file](https://github.com/Quantbitdotsh/quantbit-desktop/releases/download/v0.1.0-pilot/SHA256SUMS.txt)

## Remaining boundaries

Windows BLE, public-relay interoperability, persistent secure identity storage, private desktop conversations, recipient receipts, physical-device validation, production signing and a full screen-reader audit remain outside this pilot. Future destinations or expanded transport claims require separate authorization and validation.
