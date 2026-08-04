import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.ole.agentsdk.android"
    compileSdk = 37

    defaultConfig {
        minSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // The release AAR is the consumer boundary. Keep the facade explicitly and let R8
            // remove the file-private implementation graph; do not opt into access widening.
            isMinifyEnabled = true
            proguardFiles("proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

}

tasks.withType<KotlinCompile>().configureEach {
    friendPaths.from(project(":agent-sdk-api").layout.buildDirectory.file("libs/agent-sdk-api.jar"))
}

dependencies {
    implementation(project(":agent-sdk-api"))
    implementation(libs.appfunctions)
    implementation(libs.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.appfunctions.testing)

    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
    dependsOn("bundleReleaseAar")
}
