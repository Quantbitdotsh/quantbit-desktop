# QUANTBIT desktop pilot

## Scope and privacy

- Native Windows desktop pilot built with Kotlin and Compose Multiplatform. Do not present it as a finished macOS/iOS client or a production security release.
- Use only synthetic identities, messages, geohashes, and relay fixtures in tests. Never use personal messages, contacts, account keys, live location, hostnames, device identifiers, raw logs, or local absolute paths in source, commits, fixtures, screenshots, or external reports.
- Do not publish source, artifacts, logs, or device data to an external destination without explicit owner authorization for that destination and content.
- Keep private keys out of the repository. The local relay fixture must bind to loopback and must not become a public relay.
- Do not claim physical BLE, real relay delivery, multi-hop, forward secrecy, post-quantum encryption, or production signing without the corresponding implementation and validation.
- `com.bitchat.android` packages in inherited protocol sources are compatibility identifiers, not the QUANTBIT UI brand. Preserve upstream provenance and GPL-3.0 notices.

## Build and tests

- Use JDK 21 and the versions pinned in `desktopApp/build.gradle.kts`.
- `./gradlew :desktopApp:desktopTest` runs JVM and Compose regression tests.
- `./gradlew :desktopApp:check` runs strict Kotlin compilation (warnings as errors), Compose compatibility checks, source contracts, and all tests. No standalone linter is configured.
- `./gradlew :valueCore:check` runs the value-layer crypto, backup, DPAPI, RPC and anvil integration tests.
- `./gradlew :desktopApp:run` launches the desktop app. Without a fixture it reports the local relay as unavailable.
- `./gradlew :desktopApp:runLocalRelayDemo` starts the debug-only loopback fixture and native window. Use `-PcompactDemo=true` for the compact layout. `./gradlew :desktopApp:runPrivateRelayDemo` opens two private NIP-44/NIP-17 clients against a separate loopback staging relay. Fixture identities and messages are synthetic; these tasks never contact a public relay.
- `./gradlew :desktopApp:packageDistributionForCurrentOS` creates a local application image and an unsigned per-user Windows `.exe` pilot installer. Verify installation and the installed application before publishing; this is not production signing. For unattended installation use `/quiet`, not `/S` or `/D`.
- `python scripts/audit_runtime_licenses.py` audits every runtime JAR after packaging. `python -m unittest scripts/test_audit_runtime_licenses.py` covers its parsing and normalization rules.
- `powershell -File scripts/verify-installation.ps1` installs the package with `/quiet`, checks current resources, launches and closes the installed app, then uninstalls it with `/qn`. Run this before publishing a release.
- Keep test outcomes deterministic and bounded. Do not use real relays or arbitrary sleeps.

## Code and visual rules

- Product copy belongs in `desktopApp/src/desktopMain/composeResources/values/strings.xml` and the small window-title bundle under `desktopApp/src/desktopMain/resources/desktop/`.
- Prism ground is `#0b0b0d`; white ink is limited to `1`, `0.62`, `0.50`, and `0.18` for readable text and hairlines. Spectrum colours are for text, strokes, and glows, not surface fills. Danger red is reserved for a confirmed panic wipe.
- Use Space Grotesk for display and IBM Plex Mono for body/UI. Keep bundled font licence files.
- Use 2 dp corners, accessible names, 44 dp or larger touch targets, and a complete reduced-motion path. Do not add Framer Motion or a second UI animation framework.
- The official owner-supplied pixel-arch mark is in `composeResources/drawable/quantbit_mark.png`; use it rather than redrawing the logo. The workspace follows the preview's channel / conversation / transport composition, with a pinned composer and only observed network state.
- Keep protocol logic separate from Compose code. Do not simulate a transport, delivery receipt, or observed hop count.
- Private identity is protected with per-user DPAPI; corrupt or unavailable identity data must fail closed. Outbox, message history and receipts are in-memory only. Private messages use NIP-44 v2 and NIP-17 gift wraps; keep relay acceptance distinct from signed application delivery/read receipts.
- Only loopback relay staging is implemented. kind 10050 inbox discovery, NIP-42 AUTH, public-client interoperability and Windows BLE are not implemented. Do not claim forward secrecy, post-compromise security, post-quantum security, complete metadata hiding or an independent application audit.
- Run relevant tests before small conventional commits. Record unresolved upstream failures rather than hiding them.

## Value layer (Quantbit Safe)

- Spec: `docs/value-layer-spec.md` (synced from `quantbit-contracts` before B7). Upstream reference: `docs/QRYPTUM_RESEARCH_v2.md` (Qryptum, MIT). Keep MIT notices for derived code in `THIRD_PARTY_NOTICES.md`. Do not use Qryptum names or branding in code, UI or copy.
- All value-layer protocol logic lives in the `valueCore` module. No Compose imports there.
- The OTP seed is 32 random bytes generated on the device and sealed like the identity key. Never derive it from a short password and never send it, or anything derived from it, to a server.
- No server is required for any value-layer operation. Talk to chains through JSON-RPC only.
- Every crypto primitive (keccak, ABI, EIP-712, secp256k1) must have test vectors checked against a reference implementation.
- Tests use Robinhood Chain Testnet (chain id `46630`) fixtures or a local Anvil/Hardhat node only. Never use mainnet keys, real funds or personal addresses.
- Transaction UI states: Signed, Submitted, Included, Confirmed. Never show a transfer as settled before a confirmed receipt.
- Do not claim post-quantum protection for the value layer until the hybrid suite is implemented and validated.
