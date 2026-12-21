pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "fidel-native"

include(":fidel-engine")
project(":fidel-engine").projectDir = file("engine")

include(":fidel-keyboard")
project(":fidel-keyboard").projectDir = file("keyboard")
