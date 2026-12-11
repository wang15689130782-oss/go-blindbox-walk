import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Read Amap keys from local.properties (AMAP_KEY=xxx); never hard-coded into git
val localProps = Properties()
val localPropsFile = rootProject.file("local.properties")
if (localPropsFile.exists()) localPropsFile.inputStream().use { localProps.load(it) }

android {
    namespace = "com.example.go"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.go"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // arm64-only: all phones since ~2016 are arm64; dropping armeabi-v7a halves the APK size
        ndk { abiFilters += listOf("arm64-v8a") }
        buildConfigField("String", "AMAP_KEY", "\"${localProps.getProperty("AMAP_KEY", "")}\"")
        // Amap Android SDK key (AMAP_ANDROID_KEY=xxx, different from the Web service key)
        buildConfigField("String", "AMAP_ANDROID_KEY", "\"${localProps.getProperty("AMAP_ANDROID_KEY", "")}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("go-debug.keystore")
            storePassword = "android"
            keyAlias = "go"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.gson)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    implementation(libs.glide)
    // 3dmap bundles the full com.amap.api.location API set; no separate location SDK needed
    implementation(libs.amap3dmap)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
