plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.ole.agentsdk.android"
    compileSdk = 37

    defaultConfig {
        minSdk = 36
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":agent-sdk-api"))
}
