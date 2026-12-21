plugins {
    id("org.jetbrains.kotlin.jvm")
}

group = "et.fidel"
version = "1.0.0"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

tasks.named<Test>("test") {
    useJUnit()
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

tasks.register<JavaExec>("benchmark") {
    group = "verification"
    description = "Runs the transliteration latency benchmark."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("et.fidel.engine.TransliterationBenchmarkKt")
}
