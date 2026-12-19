plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.gacaion.vlauncher"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.gacaion.vlauncher"
        minSdk = 26 // Supports Android 8.0 through Android 13/14 AI Boxes (CarlinKit / Ottocast)
        targetSdk = 34
        versionCode = 7
        versionName = "1.6.0"
    }

    val keystoreFile = rootProject.file("aion-v-release.jks")
    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = keystoreFile
                storePassword = "aionv8168"
                keyAlias = "aionv"
                keyPassword = "aionv8168"
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystoreFile.exists()) {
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
}

dependencies {
    implementation("androidx.core:core:1.13.1")
}

// Automatically sync latest web/ UI assets into Android APK assets before every build
tasks.register<Copy>("syncWebCockpitAssets") {
    from("../../web")
    into("src/main/assets/web")
}

tasks.named("preBuild") {
    dependsOn("syncWebCockpitAssets")
}
