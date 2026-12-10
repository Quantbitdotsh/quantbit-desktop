import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvm("desktop")

    compilerOptions {
        allWarningsAsErrors.set(true)
    }

    sourceSets {
        val desktopMain = named("desktopMain") {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation("org.jetbrains.compose.components:components-resources:1.12.0")
                implementation("org.jetbrains.compose.material3:material3:1.9.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
                implementation("com.google.code.gson:gson:2.14.0")
                implementation("com.squareup.okhttp3:okhttp:5.4.0")
                implementation("org.bouncycastle:bcprov-jdk18on:1.85")
                implementation("net.java.dev.jna:jna:5.19.1")
                implementation(project(":valueCore"))
            }
        }
        val desktopTest = named("desktopTest") {
            dependencies {
                implementation(kotlin("test-junit"))
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
                implementation("com.squareup.okhttp3:mockwebserver3:5.4.0")
                implementation("org.jetbrains.compose.ui:ui-test:1.12.0")
                implementation("org.jetbrains.compose.ui:ui-test-junit4:1.12.0")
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
            packageVersion = "0.3.0"
            description = "Native QUANTBIT Windows desktop pilot"
            vendor = "QUANTBIT contributors"
            copyright = "QUANTBIT contributors"
            modules("jdk.accessibility")
            appResourcesRootDir = rootProject.layout.projectDirectory.dir("packaging")

            windows {
                iconFile.set(rootProject.file("packaging/windows/quantbit.ico"))
                perUserInstall = true
                dirChooser = true
                menuGroup = "QUANTBIT"
                upgradeUuid = "1b4880c8-dedd-416b-98c1-f86dda52411a"
            }
        }
    }
}

tasks.configureEach {
    if (name == "packageAppImage" || name == "packageExe") {
        dependsOn("prepareAppResources")
        inputs.dir(rootProject.file("packaging"))
    }
}

tasks.register<JavaExec>("runPrivateRelayDemo") {
    group = "application"
    description = "Run two native private-message windows against a loopback staging relay"
    val testCompilation = kotlin.targets["desktop"].compilations["test"]
    classpath = files(testCompilation.output.allOutputs, testCompilation.runtimeDependencyFiles)
    mainClass = "com.quantbit.desktop.fixture.PrivateRelayDemoMainKt"
    dependsOn("desktopTestClasses")
}

tasks.register<JavaExec>("runShieldWrapDemo") {
    group = "application"
    description = "Client A signs a Safe deposit offline and client B gateways it to a local anvil node"
    val testCompilation = kotlin.targets["desktop"].compilations["test"]
    classpath = files(testCompilation.output.allOutputs, testCompilation.runtimeDependencyFiles)
    mainClass = "com.quantbit.desktop.fixture.ShieldWrapDemoMainKt"
    dependsOn("desktopTestClasses")
}

tasks.register<JavaExec>("runLocalRelayDemo") {
    group = "application"
    description = "Run the native window with a synthetic loopback relay fixture"
    val testCompilation = kotlin.targets["desktop"].compilations["test"]
    classpath = files(testCompilation.output.allOutputs, testCompilation.runtimeDependencyFiles)
    mainClass = "com.quantbit.desktop.fixture.LocalRelayDemoMainKt"
    systemProperty("quantbit.demo.compact", providers.gradleProperty("compactDemo").orElse("false").get())
    dependsOn("desktopTestClasses")
}
