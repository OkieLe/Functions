plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.ole.agentsdk.hostfixture"
    compileSdk = 37

    defaultConfig {
        minSdk = 36
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    testImplementation(project(":agent-sdk-api"))
    testImplementation(project(":agent-sdk-android"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.coroutines.test)
}
