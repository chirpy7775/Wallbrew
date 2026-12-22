import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val local = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "dev.wallgen"
    compileSdk = 35
    defaultConfig {
        // The former name of the app: changing it would make updates a separate app.
        applicationId = "dev.wallgen"
        minSdk = 29
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
    }
    // The shaders are shared with the web version.
    sourceSets["main"].assets.srcDir("../shared")
    buildFeatures { buildConfig = true }
    signingConfigs {
        local.getProperty("wallgen.keystore")?.let { path ->
            create("release") {
                storeFile = file(path)
                storePassword = local.getProperty("wallgen.keystore.password")
                keyAlias = "wallgen"
                keyPassword = storePassword
            }
        }
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Without the release key the build is signed with the local debug key and still installs.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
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
