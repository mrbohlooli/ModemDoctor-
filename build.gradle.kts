plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "ir.modemdoctor"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.modemdoctor"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
}
