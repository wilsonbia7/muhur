plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.wilsonbia7.muhur"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "io.github.wilsonbia7.muhur"
        minSdk = 30
        targetSdk = 36
        versionCode = 5
        versionName = "1.2.2"
    }

    // The signing key is never part of the repository. Without it, release builds are unsigned.
    val storePath = System.getenv("MUHUR_KEYSTORE")
    if (storePath != null) {
        signingConfigs.create("release") {
            storeFile = file(storePath)
            storePassword = System.getenv("MUHUR_KEYSTORE_PASSWORD")
            keyAlias = "muhur"
            keyPassword = System.getenv("MUHUR_KEYSTORE_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    androidResources { localeFilters += listOf("en", "tr") }
    dependenciesInfo { includeInApk = false; includeInBundle = false }
    testOptions.unitTests.isIncludeAndroidResources = true
    lint { abortOnError = true }
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.compose)
    implementation(libs.core.ktx)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    debugImplementation(libs.compose.ui.test.manifest)
}
