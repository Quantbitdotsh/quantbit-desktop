# Runtime dependency licence audit

This report covers all 57 third-party JARs in the Windows application image. Coordinates come from resolved Gradle artifacts and each licence is read from its resolved POM or an inherited parent POM, with public Maven fallback when required. Unknown or missing licence declarations fail the audit.

JAR contents are matched to the resolved Gradle artifacts. For Skiko, the native DLL extracted by packaging is matched to the original JAR's embedded DLL. Embedded JAR notices are preserved. Standard licence texts are also bundled under `packaging/common/licenses/`. Build tools and test-only dependencies are excluded from this runtime list.

| Coordinate | Licence | Metadata |
| --- | --- | --- |
| `androidx.annotation:annotation-jvm:1.9.1` | Apache-2.0 | Resolved Gradle POM |
| `androidx.arch.core:core-common:2.2.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.collection:collection-jvm:1.5.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.compose.runtime:runtime-annotation-jvm:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.compose.runtime:runtime-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.compose.runtime:runtime-retain-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.compose.runtime:runtime-saveable-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.lifecycle:lifecycle-common-jvm:2.11.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.lifecycle:lifecycle-runtime-compose-desktop:2.11.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.lifecycle:lifecycle-runtime-desktop:2.11.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.lifecycle:lifecycle-viewmodel-compose-desktop:2.11.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.lifecycle:lifecycle-viewmodel-desktop:2.11.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.lifecycle:lifecycle-viewmodel-savedstate-desktop:2.11.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.navigationevent:navigationevent-compose-desktop:1.1.1` | Apache-2.0 | Resolved Gradle POM |
| `androidx.navigationevent:navigationevent-desktop:1.1.1` | Apache-2.0 | Resolved Gradle POM |
| `androidx.savedstate:savedstate-compose-desktop:1.4.0` | Apache-2.0 | Resolved Gradle POM |
| `androidx.savedstate:savedstate-desktop:1.4.0` | Apache-2.0 | Resolved Gradle POM |
| `com.google.code.findbugs:jsr305:3.0.2` | Apache-2.0 | Resolved Gradle POM |
| `com.google.code.gson:gson:2.14.0` | Apache-2.0 | Resolved Gradle POM |
| `com.google.crypto.tink:tink:1.23.0` | Apache-2.0 | Resolved Gradle POM |
| `com.google.errorprone:error_prone_annotations:2.48.0` | Apache-2.0 | Resolved Gradle POM |
| `com.google.protobuf:protobuf-java:4.33.6` | BSD-3-Clause | Resolved Gradle POM |
| `com.squareup.okhttp3:okhttp-jvm:5.4.0` | Apache-2.0 | Resolved Gradle POM |
| `com.squareup.okio:okio-jvm:3.17.0` | Apache-2.0 | Resolved Gradle POM |
| `org.bouncycastle:bcprov-jdk18on:1.85` | MIT | Resolved Gradle POM |
| `org.jetbrains:annotations:23.0.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose-desktop:2.9.6` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.androidx.navigationevent:navigationevent-compose-desktop:1.1.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.androidx.savedstate:savedstate-compose-desktop:1.3.6` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.animation:animation-core-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.animation:animation-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.components:components-resources-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.desktop:desktop-jvm:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.foundation:foundation-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.foundation:foundation-layout-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.material:material-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.material:material-ripple-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.material3:material3-desktop:1.9.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.runtime:runtime-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.runtime:runtime-saveable-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.ui:ui-backhandler-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.ui:ui-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.ui:ui-geometry-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.ui:ui-graphics-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.ui:ui-text-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.ui:ui-tooling-preview-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.ui:ui-unit-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.compose.ui:ui-util-desktop:1.12.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.kotlin:kotlin-stdlib:2.4.20` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.kotlinx:atomicfu-jvm:0.28.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.11.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.kotlinx:kotlinx-datetime-jvm:0.7.1` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.runtime:jbr-api:1.9.0` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.skiko:skiko-awt:0.150.1` | Apache-2.0 | Resolved Gradle POM |
| `org.jetbrains.skiko:skiko-awt-runtime-windows-x64:0.150.1` | Apache-2.0 | Resolved Gradle POM |
| `org.jspecify:jspecify:1.0.0` | Apache-2.0 | Resolved Gradle POM |
