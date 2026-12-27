plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.shurikvpn.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.shurikvpn.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 5
        versionName = "0.2.3"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation("com.github.singbox-libbox:libbox-android:1.14.11")
}
