plugins {
    // Android plugins for application and library modules
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false

    // Kotlin serialization plugin
    alias(libs.plugins.kotlinSerialization) apply false

    // Google Services plugin
    alias(libs.plugins.googleServices) apply false

    // Firebase Crashlytics plugin
    alias(libs.plugins.firebaseCrashlytics) apply false
}

// Top-level build file where you can add configuration options common to all sub-projects/modules.

// TEST VARIABLES
// --------------
// test* variables are defaulted here,
// passed as arguments to instrumented tests in core/build.gradle, and
// passed as system properties to unit tests in core/build.gradle.
// They can be overridden in (git-ignored) secret.gradle
extra["testServer"] = "https://demo.evergreencatalog.com"
extra["testUsername"] = "hemlock"
extra["testPassword"] = "1234"
extra["testHttpbinServer"] = "https://httpbin.org"

val secretGradleKts = rootProject.file("secret/secret.gradle.kts")
val secretGradle = rootProject.file("secret/secret.gradle")
if (secretGradleKts.exists()) {
    apply(mapOf("from" to secretGradleKts))
} else if (secretGradle.exists()) {
    apply(mapOf("from" to secretGradle))
}

apply(mapOf("from" to rootProject.file("version.gradle.kts")))

allprojects {
    repositories {
        google()
        mavenCentral()
    }
}
