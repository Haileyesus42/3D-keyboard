plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

group = "et.fidel"
version = "1.0.0"

// Central Fidel backend. Production builds must provide this property or
// environment variable; the default is intentionally a placeholder.
val fidelBackendUrl = providers.gradleProperty("FIDEL_BACKEND_URL")
    .orElse(providers.environmentVariable("FIDEL_BACKEND_URL"))
    .orElse("https://fidel-backend.example.com")

android {
    namespace = "et.fidel.keyboard"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
        buildConfigField("String", "FIDEL_BACKEND_URL", "\"${fidelBackendUrl.get()}\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":fidel-engine"))
    implementation("androidx.core:core-ktx:1.16.0")
}
