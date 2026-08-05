import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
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

    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }

    ksp { arg("room.schemaLocation", "$projectDir/schemas") }

}

tasks.withType<KotlinCompile>().configureEach {
    friendPaths.from(project(":agent-sdk-api").layout.buildDirectory.file("libs/agent-sdk-api.jar"))
}

dependencies {
    implementation(project(":agent-sdk-api"))
    implementation(libs.appfunctions)
    implementation(libs.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.appfunctions.testing)

    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.room.testing)
}

tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
    dependsOn("bundleReleaseAar")
}

/** Guards the SDK diagnostic source graph against retired migration artifacts. */
val verifyCleanDiagnosticHistoryArtifacts by tasks.registering {
    group = "verification"
    description = "Verifies that only the clean diagnostic Room v1 artifact remains."
    doLast {
        val retiredSymbols = listOf(
            "ALL_MIGRATIONS",
            "MigrationTestHelper",
            "runMigrationsAndValidate",
            "LEGACY_DIAGNOSTICS_NAMESPACE",
        )
        val retiredReferences = mutableListOf<java.io.File>()
        listOf(file("src/main"), file("src/test"), file("src/androidTest")).forEach { root ->
            root.walkTopDown().filter { it.isFile }.forEach { candidate ->
                if (retiredSymbols.any { symbol -> candidate.readText().contains(symbol) }) {
                    retiredReferences += candidate
                }
            }
        }
        check(retiredReferences.isEmpty()) {
            "Retired diagnostic migration references remain: ${retiredReferences.joinToString()}"
        }
        check(!file("src/androidTest/assets/legacy-diagnostic-history").exists()) {
            "Retired diagnostic SQL fixtures remain in androidTest assets"
        }

        val expectedSchema = file(
            "schemas/io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase/1.json",
        )
        val schemas = fileTree("schemas") { include("**/*.json") }.files
        check(schemas == setOf(expectedSchema)) { "Expected exactly the clean diagnostic v1 schema, found: $schemas" }
    }
}
