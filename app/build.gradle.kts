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
        versionCode = 5
        versionName = "1.4"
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

dependencies {
    // Only for the check that runs core.js of the web version next to the Kotlin code.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.graalvm.polyglot:polyglot:23.1.5")
    testRuntimeOnly("org.graalvm.polyglot:js-community:23.1.5")
}

// Without this a change on the site alone would leave the check "up to date" and it would not run.
tasks.withType<Test>().configureEach { inputs.files(fileTree("../web"), fileTree("../shared")) }

// A release must not go out with codes that open differently on the site.
tasks.matching { it.name == "assembleRelease" }.configureEach { dependsOn("testDebugUnitTest") }
