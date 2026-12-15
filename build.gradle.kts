plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "de.openai.nestetris"
    compileSdk = 35
    defaultConfig {
        applicationId = "de.openai.nestetris"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
