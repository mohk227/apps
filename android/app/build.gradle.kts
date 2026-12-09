import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mohk227.glassdepth"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mohk227.glassdepth"
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "2.0"
    }

    // Signing key lives OUTSIDE the repo (never committed). Point
    // GLASSDEPTH_KEYSTORE_DIR at the folder holding glassdepth.jks and
    // keystore.properties (storePassword / keyPassword / keyAlias).
    val keyDir = file(System.getenv("GLASSDEPTH_KEYSTORE_DIR") ?: "${rootProject.projectDir}/../.keys")
    val keystoreFile = File(keyDir, "glassdepth.jks")
    val keyPropsFile = File(keyDir, "keystore.properties")
    val keyProps = Properties()
    if (keyPropsFile.exists()) keyPropsFile.inputStream().use { keyProps.load(it) }

    signingConfigs {
        create("release") {
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = keyProps.getProperty("storePassword", "")
                keyAlias = keyProps.getProperty("keyAlias", "glassdepth")
                keyPassword = keyProps.getProperty("keyPassword", "")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystoreFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.systemProperty("robolectric.logging", "stdout") }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.gms:play-services-mlkit-subject-segmentation:16.0.0-beta1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.11.1")
}
