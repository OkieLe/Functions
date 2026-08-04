plugins {
    id("com.android.library") version "9.3.0"
}

android {
    namespace = "io.github.ole.agentsdk.isolatedconsumer"
    compileSdk = 37

    defaultConfig { minSdk = 36 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    implementation("io.github.ole.agentsdk:agent-sdk-android:2.3.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}

tasks.register("assertArtifactOnlyResolution") {
    doLast {
        val expected = setOf("io.github.ole.agentsdk:agent-sdk-android:2.3.0", "io.github.ole.agentsdk:agent-sdk-api:2.3.0")
        val resolved = configurations.getByName("debugRuntimeClasspath").resolvedConfiguration.resolvedArtifacts
            .filter { it.moduleVersion.id.group == "io.github.ole.agentsdk" }
            .map { "${it.moduleVersion.id.group}:${it.name}:${it.moduleVersion.id.version}" }
            .toSet()
        check(resolved == expected) { "SDK dependencies must resolve only from staged artifacts: $resolved" }
    }
}

tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
    dependsOn("assertArtifactOnlyResolution")
}
