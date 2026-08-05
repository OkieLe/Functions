plugins {
    id("com.android.library") version "9.3.0"
}

val directApiArtifacts by configurations.creating
val sdkArtifactVersion = providers.gradleProperty("sdkArtifactVersion").get()

android {
    namespace = "io.github.ole.agentsdk.isolatedconsumer"
    compileSdk = 37

    defaultConfig { minSdk = 36 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    implementation("io.github.ole.agentsdk:agent-sdk-api:$sdkArtifactVersion")
    directApiArtifacts("io.github.ole.agentsdk:agent-sdk-api:$sdkArtifactVersion")
    implementation("io.github.ole.agentsdk:agent-sdk-android:$sdkArtifactVersion")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
}

tasks.register("assertArtifactOnlyResolution") {
    doLast {
        val expected = setOf("io.github.ole.agentsdk:agent-sdk-android:$sdkArtifactVersion", "io.github.ole.agentsdk:agent-sdk-api:$sdkArtifactVersion")
        val resolved = configurations.getByName("debugRuntimeClasspath").resolvedConfiguration.resolvedArtifacts
            .filter { it.moduleVersion.id.group == "io.github.ole.agentsdk" }
            .map { "${it.moduleVersion.id.group}:${it.name}:${it.moduleVersion.id.version}" }
            .toSet()
        check(resolved == expected) { "SDK dependencies must resolve only from staged artifacts: $resolved" }
        val serializationCore = directApiArtifacts.resolvedConfiguration.firstLevelModuleDependencies
            .flatMap { dependency -> dependency.allModuleArtifacts.toList() }
            .any { artifact ->
                artifact.moduleVersion.id.group == "org.jetbrains.kotlinx" &&
                    artifact.name == "kotlinx-serialization-core-jvm" &&
                    artifact.moduleVersion.id.version == "1.8.1"
            }
        check(serializationCore) { "Direct staged API dependency must resolve kotlinx-serialization-core:1.8.1" }
    }
}

val phase23RuntimeFixtureSource = layout.projectDirectory.file(
    "src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedReleaseDiagnosticsRuntimeTest.kt",
)
tasks.register("assertReleaseRuntimeUsesPublicSdkOnly") {
    doLast {
        val source = phase23RuntimeFixtureSource.asFile.readText()
        val forbidden = listOf(
            "io.github.ole.agentsdk.android.internal",
            "DiagnosticHistoryDatabase",
            "Class.forName",
            "getDeclared",
        )
        forbidden.forEach { token ->
            check(token !in source) { "Release runtime fixture must use only public SDK types; found $token" }
        }
    }
}

tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
    dependsOn("assertArtifactOnlyResolution", "assertReleaseRuntimeUsesPublicSdkOnly")
}
