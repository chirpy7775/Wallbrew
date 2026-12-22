plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.wallgen"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.wallgen"
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }
    // The shaders are shared with the web version.
    sourceSets["main"].assets.srcDir("../shared")
    buildFeatures { buildConfig = true }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Personal build: signed with the local debug key so it installs directly.
            signingConfig = signingConfigs.getByName("debug")
        }
        // Release code under another package name: measuring it leaves the user's data alone.
        create("bench") {
            initWith(getByName("release"))
            applicationIdSuffix = ".bench"
            matchingFallbacks += "release"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
