plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Číslo sestavení dodává GitHub Actions, aby šla novější verze nainstalovat přes starší.
val buildNumber = providers.environmentVariable("VISTIO_BUILD").orNull?.toIntOrNull() ?: 1

// Trvalý podpisový klíč se čte jen z prostředí (GitHub Secrets), nikdy z repozitáře.
val keystorePath = providers.environmentVariable("VISTIO_KEYSTORE_PATH").orNull

android {
    namespace = "cz.vistio.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "cz.vistio.app"
        minSdk = 28
        targetSdk = 36
        versionCode = buildNumber
        versionName = "0.2.$buildNumber"
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.environmentVariable("VISTIO_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("VISTIO_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("VISTIO_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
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
}

kotlin {
    compilerOptions {
        optIn.add("androidx.tv.material3.ExperimentalTvMaterial3Api")
    }
}

dependencies {
    implementation(project(":ui"))
    implementation(project(":data"))
    implementation(project(":providers"))
    implementation(project(":player"))
    implementation(project(":storage"))
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.core.splashscreen)
}
