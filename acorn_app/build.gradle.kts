import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.googleServices)
    alias(libs.plugins.firebaseCrashlytics)
}

val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("secret/keystore.properties")
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
} else {
    keystoreProperties.setProperty("storeFile", "/dev/null")
}

val globalVersionName: String by rootProject.extra
val globalVersionCode: Int by rootProject.extra

android {
    compileSdk = 37
    defaultConfig {
        minSdk = 24
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        versionName = globalVersionName
        versionCode = globalVersionCode
    }
    signingConfigs {
        create("release") {
            storeFile = file(keystoreProperties.getProperty("storeFile") ?: "/dev/null")
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("uploadKeyAlias")
            keyPassword = keystoreProperties.getProperty("uploadKeyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    buildFeatures {
        buildConfig = true
    }
    namespace = "net.kenstir.apps.bibliomation"
}

dependencies {
    implementation(project(":core"))
    if (findProject(":assets:pro") != null) {
        implementation(project(":assets:pro"))
    }
    implementation(platform(libs.firebaseBom))
    implementation(libs.firebaseMessaging)
    implementation(libs.coroutinesPlayServices)
    androidTestImplementation(libs.espressoCore)
    testImplementation(libs.junit)
}
