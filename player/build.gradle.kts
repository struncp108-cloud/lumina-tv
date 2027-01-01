plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "cz.vistio.player"
    compileSdk = 37

    defaultConfig {
        minSdk = 28
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":storage"))
    implementation(libs.activity)
    implementation(libs.core)
    implementation(libs.webkit)
}
