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
| Tink JVM | 1.23.0 | Apache-2.0 |
| Bouncy Castle `bcprov-jdk18on` | 1.85 | MIT |

The versions and module coordinates are recorded in `desktopApp/build.gradle.kts` and the root build files. Transitive dependency jars retain their respective licence and notice entries. JetBrains runtime components distributed by the packaging toolchain retain their separate notices in the application runtime.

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
