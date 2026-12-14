import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Release signing is read from android/keystore.properties (never committed) or
// from environment variables in CI. Without either, release builds are unsigned.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(key: String, env: String): String? =
    keystoreProps.getProperty(key) ?: System.getenv(env)

android {
    namespace  = "dev.yasir.reelcap"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.yasir.reelcap"
        minSdk        = 26
        targetSdk     = 36
        versionCode   = 1
        versionName   = "0.1.0"
    }

    flavorDimensions += "distribution"
    productFlavors {
        // Google Play build: no VPN, no Device Admin, no INTERNET permission.
        // Feature switches live in src/<flavor>/.../flavor/FlavorFeatures.kt.
        create("play") {
            dimension = "distribution"
        }
        // Self-distributed APK (GitHub Releases / F-Droid): adds the on-device DNS
        // filter and the Device Admin anti-uninstall friction.
        create("full") {
            dimension = "distribution"
            applicationIdSuffix = ".full"
            versionNameSuffix   = "-full"
        }
    }

    signingConfigs {
        val storeFilePath = signingValue("storeFile", "REELCAP_KEYSTORE_FILE")
        if (storeFilePath != null && file(storeFilePath).exists()) {
            create("release") {
                storeFile     = file(storeFilePath)
                storePassword = signingValue("storePassword", "REELCAP_KEYSTORE_PASSWORD")
                keyAlias      = signingValue("keyAlias", "REELCAP_KEY_ALIAS")
                keyPassword   = signingValue("keyPassword", "REELCAP_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled   = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    sourceSets {
        // Community-maintained reel/feed signatures are bundled as an asset so
        // detection can be updated by editing one JSON file.
        getByName("main") {
            assets.srcDir(rootProject.file("../shared/blocked-signatures"))
        }
    }

    buildFeatures {
        compose     = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError      = true
        warningsAsErrors  = false
        checkReleaseBuilds = true
        // Version-bump nags are tracked by Dependabot-style updates, not lint.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    // WorkManager declares its own foreground service and boot receiver, so it
    // stays out of the Play build.
    "fullImplementation"(libs.work.runtime.ktx)

    testImplementation(libs.junit)
    // org.json ships with Android but is stubbed in local unit tests.
    testImplementation(libs.org.json)
}
