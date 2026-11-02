import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

fun getGitCommitCount(): Int {
    return try {
        val stdout = ByteArrayOutputStream()
        project.exec {
            commandLine("git", "rev-list", "--count", "HEAD")
            standardOutput = stdout
        }
        stdout.toString().trim().toInt()
    } catch (_: Exception) {
        1
    }
}

val versionPropertiesFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionPropertiesFile.exists()) {
        load(FileInputStream(versionPropertiesFile))
    }
}

val wearVersionMajor = versionProps.getProperty("wear.versionMajor", "1").toInt()
val wearVersionMinor = versionProps.getProperty("wear.versionMinor", "0").toInt()
val wearVersionPatch = versionProps.getProperty("wear.versionPatch", "0").toInt()
val commitCount = getGitCommitCount()

val computedVersionName = "$wearVersionMajor.$wearVersionMinor.$wearVersionPatch.$commitCount"
// Format: Type(2 for Wear) 00(Major) 00(Minor) 0000(Patch+Commit) -> 201000023
// Type Prefix: 2 (Wearable) ensures it never collides with Phone's Type 1
val computedVersionCode = 2 * 100_00_0000 + wearVersionMajor * 100_0000 + wearVersionMinor * 10000 + wearVersionPatch * 1000 + commitCount

android {
    namespace = "com.letter.alphapro.wear"
    compileSdk = 37

    val keystorePropertiesFile = rootProject.file("keystore/keystore.properties")
    val releaseKeyFile = rootProject.file("keystore/release.jks")
    val hasReleaseKey = releaseKeyFile.exists()

    val keystoreProperties = Properties().apply {
        if (keystorePropertiesFile.exists()) {
            load(FileInputStream(keystorePropertiesFile))
        }
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = releaseKeyFile
                storePassword = keystoreProperties.getProperty("storePassword") ?: System.getenv("ALPHA_KEYSTORE_PASSWORD") ?: ""
                keyAlias = keystoreProperties.getProperty("keyAlias") ?: System.getenv("ALPHA_KEY_ALIAS") ?: "letter"
                keyPassword = keystoreProperties.getProperty("keyPassword") ?: System.getenv("ALPHA_KEY_PASSWORD") ?: ""
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    defaultConfig {
        applicationId = "com.letter.alphapro.wear"
        minSdk = 26
        targetSdk = 37
        versionCode = computedVersionCode
        versionName = computedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseKey) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            if (hasReleaseKey) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    applicationVariants.all {
        val variant = this
        variant.outputs.all {
            val output = this as? com.android.build.gradle.internal.api.BaseVariantOutputImpl
            val baseName = "AlphaPro-Wear-v${variant.versionName}"
            val fileName = if (variant.buildType.name == "release") {
                "$baseName.apk"
            } else {
                "$baseName-${variant.buildType.name}.apk"
            }
            output?.outputFileName = fileName
        }
    }
}

dependencies {
    implementation(project(":core:bluetooth"))
    implementation(project(":core:location"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation("junit:junit:4.13.2")
    debugImplementation(libs.androidx.ui.tooling)
}
