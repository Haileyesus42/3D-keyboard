plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

group = "et.fidel"
version = "1.0.0"

android {
    namespace = "et.fidel.keyboard"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = false
    }
}

dependencies {
    implementation(project(":fidel-engine"))
    implementation("androidx.core:core-ktx:1.16.0")
}
