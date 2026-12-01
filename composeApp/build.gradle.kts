import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.sqldelight)
}

kotlin {
    jvmToolchain(17)

    androidTarget {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
            }
        }
    }

    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.sqldelight.runtime)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.navigation.compose)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
        val desktopTest by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.compose.ui.test)
            }
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqldelight.android)
            implementation(compose.uiTooling)
            implementation(libs.androidx.activity.compose)
        }
        val desktopMain by getting
        desktopMain.dependencies {
            implementation(libs.ktor.client.cio)
            implementation(libs.sqldelight.sqlite)
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
        }
    }
}

sqldelight {
    databases {
        create("BancoLocal") {
            packageName.set("br.ufrn.tanalista.data.local")
        }
    }
}

tasks.withType<org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask>().configureEach {
    exclude { it.file.absolutePath.replace('\\', '/').contains("/generated/") }
    // O formatter KMP também recebe fontes adicionadas por outros plugins.
    if (name.endsWith("OverCommonMainSourceSet")) {
        setSource(fileTree("src/commonMain/kotlin") { include("**/*.kt") })
    }
}

val releaseSigning =
    listOf("TANALISTA_KEYSTORE_PATH", "TANALISTA_KEYSTORE_PASSWORD", "TANALISTA_KEY_ALIAS", "TANALISTA_KEY_PASSWORD")
        .associateWith { providers.environmentVariable(it).orNull }
val hasReleaseSigning = releaseSigning.values.all { !it.isNullOrBlank() }
require(hasReleaseSigning || releaseSigning.values.all { it == null }) {
    "Assinatura incompleta: configure as quatro variaveis TANALISTA_KEYSTORE_PATH, " +
        "TANALISTA_KEYSTORE_PASSWORD, TANALISTA_KEY_ALIAS e TANALISTA_KEY_PASSWORD."
}
require(!hasReleaseSigning || !gradle.startParameter.isConfigurationCacheRequested) {
    "Use --no-configuration-cache ao fornecer credenciais de assinatura."
}

android {
    namespace = "br.ufrn.tanalista"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    sourceSets.getByName("debug").manifest.srcFile("src/androidDebug/AndroidManifest.xml")

    defaultConfig {
        applicationId = "br.ufrn.tanalista"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }

    if (hasReleaseSigning) {
        signingConfigs.create("release") {
            storeFile = file(requireNotNull(releaseSigning["TANALISTA_KEYSTORE_PATH"]))
            storePassword = releaseSigning["TANALISTA_KEYSTORE_PASSWORD"]
            keyAlias = releaseSigning["TANALISTA_KEY_ALIAS"]
            keyPassword = releaseSigning["TANALISTA_KEY_PASSWORD"]
            storeType = "JKS"
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

val checkReleaseSigning =
    tasks.register("checkReleaseSigning") {
        doLast {
            check(hasReleaseSigning) {
                "Configure as quatro variaveis de assinatura descritas em docs/release-android.md."
            }
        }
    }

tasks.matching { it.name == "assembleRelease" }.configureEach {
    mustRunAfter(checkReleaseSigning)
}

tasks.register("assembleSignedRelease") {
    group = "build"
    description = "Gera o APK release com a chave externa; exige as quatro variaveis de assinatura."
    dependsOn(checkReleaseSigning, "assembleRelease")
}

compose.desktop {
    application {
        mainClass = "br.ufrn.tanalista.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "br.ufrn.tanalista"
            packageVersion = "1.0.0"
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("detekt.yml"))
    source.setFrom(
        "src/commonMain/kotlin",
        "src/commonTest/kotlin",
        "src/desktopTest/kotlin",
        "src/androidMain/kotlin",
        "src/desktopMain/kotlin",
    )
}
