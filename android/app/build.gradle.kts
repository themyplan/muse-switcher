import java.io.File
import org.gradle.api.GradleException

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val appVersionName: String = providers.gradleProperty("appVersionName").orElse("1.0.0").get()
val appVersionCode: Int = providers.gradleProperty("appVersionCode").map { it.toInt() }.orElse(1).get()

// True when the invoked tasks would produce/install a release artifact
// (assembleRelease, bundleRelease, packageRelease, installRelease, or the
// aggregate build/assemble/bundle tasks). Used to fail release builds without
// a real keystore instead of silently signing them with the debug key, while
// leaving assembleDebug, lint and unit tests untouched.
val releaseTaskRequested: Boolean = gradle.startParameter.taskNames.any { raw ->
    val task = raw.substringAfterLast(':').lowercase()
    task == "build" || task == "assemble" || task == "bundle" ||
        (task.contains("release") &&
            listOf("assemble", "bundle", "package", "install", "sign", "publish").any { task.contains(it) })
}

android {
    namespace = "org.museswitcher.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.museswitcher.android"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val keystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
    val hasReleaseSigning = !keystorePath.isNullOrBlank() && File(keystorePath).exists() &&
        !System.getenv("ANDROID_KEYSTORE_PASSWORD").isNullOrBlank() &&
        !System.getenv("ANDROID_KEY_ALIAS").isNullOrBlank() &&
        !System.getenv("ANDROID_KEY_PASSWORD").isNullOrBlank()

    val allowDebugSignedRelease = System.getenv("ALLOW_DEBUG_SIGNED_RELEASE") == "true"
    if (!hasReleaseSigning && !allowDebugSignedRelease && releaseTaskRequested) {
        throw GradleException(
            "Release build requires a real signing keystore: set ANDROID_KEYSTORE_PATH " +
                "(to an existing file), ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS and " +
                "ANDROID_KEY_PASSWORD. Refusing to sign a release build with the debug key."
        )
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = File(keystorePath!!)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Never fall back to the debug signing config for release. When no
            // keystore is configured the release build type stays unsigned and
            // any release task fails above with a clear error; debug builds
            // are unaffected.
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            } else if (allowDebugSignedRelease) {
                // Explicit opt-in only (personal fork CI without a keystore);
                // never a silent fallback.
                signingConfig = signingConfigs.getByName("debug")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation(platform("androidx.compose:compose-bom:2024.11.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.webkit:webkit:1.12.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
