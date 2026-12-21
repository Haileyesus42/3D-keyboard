// Standalone Gradle build for the pure Kotlin engine and the Android keyboard
// library. The generated Expo app includes the same two projects (see
// plugins/with-keyboard.js), so there is one source of truth for both.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.10.1")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.1.20")
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
    }
}
