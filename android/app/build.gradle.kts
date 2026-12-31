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
        versionCode = 42
        versionName = "2.18.6"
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

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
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
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.media:media:1.7.0")
    implementation("androidx.media3:media3-session:1.3.1")
}

// Clean obsolete WebView and real vehicle image assets (app uses vector top-down blueprint only)
tasks.register<Delete>("cleanLegacyWebAssets") {
    delete("src/main/assets/web")
}

tasks.register<Delete>("cleanLegacyVehicleAssets") {
    dependsOn("cleanLegacyWebAssets")
    delete("src/main/assets/vehicles")
}

tasks.named("preBuild") {
    dependsOn("cleanLegacyVehicleAssets")
}
