plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// Bump both for every release. Pushing to main publishes the version when it has no release yet.
// CI overrides them with -PappVersionCode / -PappVersionName to test updating from an older build.
val appVersionCode = (findProperty("appVersionCode") as String?)?.toInt() ?: 4
val appVersionName = findProperty("appVersionName") as String? ?: "1.2.0"

android {
    namespace = "com.example.bahrainspeedcamera"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.example.bahrainspeedcamera"
        minSdk = 24
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        create("release") {
            storeFile = file("keystore/release.jks")
            storePassword = "BahrainRadar2026!"
            keyAlias = "bahrainradar"
            keyPassword = "BahrainRadar2026!"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.work)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
