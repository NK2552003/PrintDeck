plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.printdeck"; compileSdk = 35; ndkVersion = "26.1.10909125"
    defaultConfig { applicationId = "com.printdeck"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "0.1"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") } }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("androidx.appcompat:appcompat:1.7.0") }
