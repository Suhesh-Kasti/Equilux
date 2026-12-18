plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.equilux.benchmark"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        minSdk = 33
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    targetProjectPath = ":app"
}

dependencies {
    implementation(libs.benchmark.macro.junit4)
    implementation(libs.junit)
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.arch.core.runtime)
    implementation(libs.androidx.concurrent.futures)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.profileinstaller)
    implementation(libs.androidx.startup.runtime)
    implementation(libs.tracing)
    implementation(libs.guava.listenablefuture)
    implementation(libs.errorprone.annotations)
    implementation(libs.androidx.collection)
}
