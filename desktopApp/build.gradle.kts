@file:OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)

import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvm("desktop")

    sourceSets {
        val desktopMain = named("desktopMain") {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(compose.components.resources)
                implementation(compose.material3)
                implementation("com.google.crypto.tink:tink:1.23.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
                implementation("com.google.code.gson:gson:2.14.0")
                implementation("com.squareup.okhttp3:okhttp:5.4.0")
                implementation("org.bouncycastle:bcprov-jdk18on:1.85")
            }
        }
        val desktopTest = named("desktopTest") {
            dependencies {
                implementation(kotlin("test-junit"))
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
                implementation("com.squareup.okhttp3:mockwebserver3:5.4.0")
                implementation(compose.uiTest)
            }
        }
    }
}

compose.resources {
    packageOfResClass = "com.quantbit.desktop.generated.resources"
    generateResClass = always
}

compose.desktop {
    application {
        mainClass = "com.quantbit.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.AppImage, TargetFormat.Exe)
            packageName = "QUANTBIT"
            packageVersion = "0.1.0"
            description = "Native QUANTBIT Windows desktop pilot"
            vendor = "QUANTBIT contributors"
            copyright = "QUANTBIT contributors"
        }
    }
}
