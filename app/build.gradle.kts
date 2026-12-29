plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ai.venice.rbxexec"
    compileSdk = 34

    defaultConfig {
        applicationId = "ai.venice.rbxexec"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        ndk { abiFilters += "arm64-v8a" }   // wajib 64-bit, jangan v7a
        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++20", "-fno-exceptions", "-fno-rtti", "-O2")
                arguments += "-DANDROID_STL=c++_static"
            }
        }
    }

    externalNativeBuild {
        cmake { path = file("src/main/cpp/CMakeLists.txt") }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore.jks")
            storePassword = System.getenv("KEYSTORE_PASS") ?: "android"
            keyAlias = "rbxexec"
            keyPassword = System.getenv("KEY_PASS") ?: "android"
        }
    }

    packaging {
        jniLibs { useLegacyPackaging = true }  // biar .so ke-extract, bisa di-copy
    }
}

dependencies {
    implementation("com.github.topjohnwu.libsu:core:5.2.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.material3:material3:1.2.1")
}
