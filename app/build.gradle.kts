plugins {
    id("com.android.application")
}

android {
    namespace = "com.minsoojun.kakaostickerstudio"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.minsoojun.kakaostickerstudio"
        minSdk = 24
        targetSdk = 36
        versionCode = 28
        versionName = "7.2"
    }

    androidResources {
        noCompress += listOf("ttf", "otf")
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore/release-key.jks")
            storePassword = "kakaoSticker2026"
            keyAlias = "kakaosticker"
            keyPassword = "kakaoSticker2026"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.core:core:1.15.0")
    implementation("com.google.android.gms:play-services-mlkit-subject-segmentation:16.0.0-beta1")
    implementation("com.google.android.gms:play-services-mlkit-face-detection:17.1.0")
    implementation("com.android.billingclient:billing:8.3.0")
}
