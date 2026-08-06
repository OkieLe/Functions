plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.ole.agentsdk"
    compileSdk = 37

    defaultConfig {
        minSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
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
        getByName("androidTest").assets.srcDir("schemas")
    }
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    api(libs.kotlinx.serialization.core)
    implementation(libs.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.appfunctions)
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

tasks.matching { it.name == "testDebugUnitTest" }.configureEach { dependsOn("bundleReleaseAar") }

val verifyCleanDiagnosticHistoryArtifacts by tasks.registering {
    group = "verification"
    description = "Verifies that only the clean diagnostic Room v1 artifact remains."
    doLast {
        val retiredSymbols = listOf("ALL_MIGRATIONS", "MigrationTestHelper", "runMigrationsAndValidate", "LEGACY_DIAGNOSTICS_NAMESPACE")
        val retiredReferences = mutableListOf<java.io.File>()
        listOf(file("src/main"), file("src/test"), file("src/androidTest")).forEach { root ->
            root.walkTopDown().filter { it.isFile }.forEach { candidate ->
                if (retiredSymbols.any { symbol -> candidate.readText().contains(symbol) }) retiredReferences += candidate
            }
        }
        check(retiredReferences.isEmpty()) { "Retired diagnostic migration references remain: ${retiredReferences.joinToString()}" }
        val expectedSchema = file("schemas/io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase/1.json")
        check(fileTree("schemas") { include("**/*.json") }.files == setOf(expectedSchema)) { "Expected exactly the clean diagnostic v1 schema" }
    }
}
