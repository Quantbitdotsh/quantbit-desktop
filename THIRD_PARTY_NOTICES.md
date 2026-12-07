# Third-party notices

The application and its protocol adaptations are distributed under GNU GPL version 3. See `LICENSE.md` and `NOTICE.md`. This file supplements those notices; it does not replace the licences of bundled dependencies.

## Runtime dependencies

| Component | Pinned version | Licence |
| --- | --- | --- |
| Kotlin standard library | 2.4.20 | Apache-2.0 |
| Compose Multiplatform UI and resources | 1.12.0 | Apache-2.0 |
| Compose Material 3 | 1.9.0 | Apache-2.0 |
| Kotlin coroutines | 1.11.0 | Apache-2.0 |
| Gson | 2.14.0 | Apache-2.0 |
| OkHttp JVM and Okio | 5.4.0 / transitive pinned artifacts | Apache-2.0 |
| Java Native Access (JNA) | 5.19.1 | Apache-2.0, selected from its dual Apache-2.0/LGPL-2.1-or-later offer |
| Bouncy Castle `bcprov-jdk18on` | 1.85 | MIT |

The versions and module coordinates are recorded in `desktopApp/build.gradle.kts` and the root build files. Transitive dependency jars retain their respective licence and notice entries. JetBrains runtime components distributed by the packaging toolchain retain their separate notices in the application runtime.

Every runtime third-party JAR is audited in `docs/runtime-licences.md`. `scripts/audit_runtime_licenses.py` resolves the actual Gradle artifacts and fails on missing or unrecognized licence declarations. Its offline parser/normalization tests are in `scripts/test_audit_runtime_licenses.py`. JNA's POM explicitly permits choosing Apache-2.0 from its dual-licence offer; that option is selected for this distribution.

Standard Apache-2.0, MIT and BSD-3-Clause texts are bundled from `spdx/license-list-data` commit `cc4fe1ac462bd3ad3c81a07234baf7d9541ee871`. Bouncy Castle's original notice is extracted from its packaged JAR. Protobuf's notice is preserved from `protocolbuffers/protobuf` commit `6e1998413a5bca7c058b85999667893f167434bc`.

## Fonts

Space Grotesk and IBM Plex Mono are bundled locally under the SIL Open Font License. Their unmodified licence texts are in `desktopApp/src/desktopMain/resources/licenses/` and `packaging/common/licenses/`.

## Development-only dependencies

The loopback fixture uses OkHttp MockWebServer 5.4.0. Compose UI test, Kotlin test and JUnit are test-scoped. The fixture, its synthetic identity seeds, MockWebServer and the test runner are not packaged into the application image. Gradle and its plugins are build tools, not runtime dependencies.

## Licence sources

- <https://www.apache.org/licenses/LICENSE-2.0>
- <https://www.bouncycastle.org/license/>
- <https://opensource.org/license/mit>
- <https://www.gnu.org/licenses/gpl-3.0>

Before an external release, verify the packaged dependency notices and provide the corresponding GPL source and modification notice to recipients. Do not publish this local debug image as a signed production release.
