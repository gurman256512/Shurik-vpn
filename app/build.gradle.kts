plugins {
    id("com.android.application")
}

android {
    namespace = "com.shurikvpn.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.shurikvpn.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "0.2.1"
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
    // Official sing-box Android core (libbox). VPN lifecycle integration follows in the next implementation step.
    implementation("com.github.singbox-libbox:libbox-android:1.14.11")
}
