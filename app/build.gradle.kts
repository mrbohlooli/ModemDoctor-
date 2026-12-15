
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ir.modemdoctor"
    compileSdk = 35

    defaultConfig {
        applicationId = "ir.modemdoctor"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.2-alpha"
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
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
}
