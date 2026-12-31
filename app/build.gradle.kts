plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.offlineplayer"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.example.offlineplayer"
        minSdk = 26
        targetSdk = 37
        // Grows with every build, so a new APK always installs over the old one as an update.
        versionCode = (System.currentTimeMillis() / 60_000).toInt()
        versionName = "2.0"
    }

    // The same key for every build. Without it each GitHub build is signed with a new random key,
    // and Android refuses to install it over the previous one.
    signingConfigs {
        getByName("debug") {
            storeFile = file("update.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        // A release build runs far smoother than a debug one, above all the lists and the glass.
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    lint {
        checkReleaseBuilds = false
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":backdrop"))
    implementation("io.github.kyant0:shapes:1.2.1")

    implementation("org.jetbrains.compose.ui:ui:1.13.0")
    implementation("org.jetbrains.compose.ui:ui-graphics:1.13.0")
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
}
