plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing comes only from a dedicated owner-held keystore, injected as environment
// variables or Gradle properties (CI uses encrypted GitHub Actions secrets). Never commit a
// keystore/password and never fall back to the debug key for release builds.
fun releaseSetting(name: String): String =
    (System.getenv(name) ?: providers.gradleProperty(name).orNull)?.trim().orEmpty()

val releaseStoreFile = releaseSetting("NBTUBE_RELEASE_STORE_FILE")
val releaseStorePassword = releaseSetting("NBTUBE_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = releaseSetting("NBTUBE_RELEASE_KEY_ALIAS")
val releaseKeyPassword = releaseSetting("NBTUBE_RELEASE_KEY_PASSWORD")
val releaseSigningPartial = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).any { it.isNotEmpty() }
val releaseSigningReady = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).all { it.isNotEmpty() } &&
    file(releaseStoreFile).isFile
if (releaseSigningPartial && !releaseSigningReady) {
    throw GradleException(
        "Release signing is partially configured or the keystore file is missing. Set all four of " +
            "NBTUBE_RELEASE_STORE_FILE, NBTUBE_RELEASE_STORE_PASSWORD, NBTUBE_RELEASE_KEY_ALIAS, " +
            "NBTUBE_RELEASE_KEY_PASSWORD (environment or Gradle properties), or leave all unset for an unsigned release build.",
    )
}

android {
    namespace = "com.nbtube.app"
    compileSdk = 36

    // Unit tests run code that logs through AppLog (android.util.Log): stubbed, it answers 0 instead of throwing.
    testOptions { unitTests.isReturnDefaultValues = true }

    defaultConfig {
        applicationId = "com.nbtube.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 183
        versionName = "1.9.11"
    }

    signingConfigs {
        // Created only when a dedicated release keystore is supplied; otherwise release is unsigned.
        if (releaseSigningReady) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            // All Android phones (64- and 32-bit ARM); x86/x86_64 are only emulators.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
        release {
            // Judge speed and smoothness on this build type, never on debug.
            isMinifyEnabled = true
            isShrinkResources = true
            // Signed only with the dedicated release keystore when configured; otherwise AGP
            // emits app-release-unsigned.apk, clearly not a debug-signed production release.
            if (releaseSigningReady) signingConfig = signingConfigs.getByName("release")
            // ML Kit's translator (captions) is the app's only native code, ~16 MB per CPU type: phones only
            // (64- and 32-bit ARM). Debug keeps x86 for the emulator.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // NewPipeExtractor uses java.nio / java.time APIs that need desugaring below API 33.
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }

    packaging {
        // Compressed in the APK (unpacked on install): the translator's library shrinks from 16 MB to under 7.
        jniLibs { useLegacyPackaging = true }
        resources {
            excludes += listOf("META-INF/AL2.0", "META-INF/LGPL2.1", "META-INF/*.kotlin_module", "META-INF/DEPENDENCIES")
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    val media3 = "1.10.1"

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-dash:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-datasource-okhttp:$media3")
    implementation("androidx.media3:media3-session:$media3")
    implementation("androidx.media3:media3-ui-compose:$media3")

    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.26.5")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.google.guava:guava:33.3.1-android")
    // Captions translated on the phone (YouTube refuses its own auto-translate): a model per language, downloaded on first use.
    implementation("com.google.mlkit:translate:17.0.3")
    // What language a comment is written in, so "Translate" only shows when it is another one.
    implementation("com.google.mlkit:language-id:17.0.6")
    // The bell's new-video check runs every 15 minutes with no window open (NewVideos).
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    // Foldables: where the fold runs and whether the phone is half open (Adaptive.kt).
    implementation("androidx.window:window:1.3.0")

    // Parser tests run on the JVM against real InnerTube responses (src/test/resources).
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
