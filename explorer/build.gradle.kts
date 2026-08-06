import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
}

android {
    namespace = "io.github.ole.funcexplorer"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.ole.funcexplorer"
        minSdk = 36
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/AL2.0",
            "/META-INF/LGPL2.1",
        )
    }
}

tasks.withType<Test>().configureEach {
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

dependencies {
    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.material.icons.extended)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.coroutines.android)
    implementation(project(":agent-sdk-android"))
    implementation(libs.appfunctions)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.appfunctions.testing)
    testImplementation(libs.room.testing)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.compose.ui.test.junit4)

    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
}

val explorerReleaseApk =
    layout.buildDirectory.file("outputs/apk/release/explorer-release-unsigned.apk")
val smokeProviderReleaseApk =
    rootProject.layout.projectDirectory.file(
        "explorer-smoke-provider/build/outputs/apk/release/" +
            "explorer-smoke-provider-release-unsigned.apk",
    )
val aospPrebuiltDirectory =
    rootProject.layout.projectDirectory.dir("aosp/packages/apps/funcexplorer/prebuilt")

tasks.register("stageAospPrebuilts") {
    group = "distribution"
    description = "Builds and stages current unsigned Explorer APKs for the reusable AOSP bundle."
    dependsOn("assembleRelease", ":explorer-smoke-provider:assembleRelease")

    inputs.files(explorerReleaseApk, smokeProviderReleaseApk)
    outputs.files(
        aospPrebuiltDirectory.file("AppFunctionsExplorer-unsigned.apk"),
        aospPrebuiltDirectory.file("AppFunctionsExplorerSmokeProvider-unsigned.apk"),
    )

    doLast {
        val stagedInputs = listOf(
            explorerReleaseApk.get().asFile to "AppFunctionsExplorer-unsigned.apk",
            smokeProviderReleaseApk.asFile to "AppFunctionsExplorerSmokeProvider-unsigned.apk",
        )
        val prebuiltDirectory = aospPrebuiltDirectory.asFile

        stagedInputs.forEach { (source, _) ->
            require(source.isFile) {
                "Required unsigned release APK is missing: ${source.absolutePath}"
            }
            ZipFile(source).use { apk ->
                val signatureEntry = apk.entries().asSequence().firstOrNull { entry ->
                    val path = entry.name.uppercase()
                    path.startsWith("META-INF/") &&
                        (
                            path.endsWith(".RSA") ||
                                path.endsWith(".DSA") ||
                                path.endsWith(".EC") ||
                                path.endsWith(".SF")
                            )
                }
                require(signatureEntry == null) {
                    "Release input must be unsigned before Soong: ${source.name}"
                }
            }
        }

        prebuiltDirectory.mkdirs()
        prebuiltDirectory.listFiles()
            ?.filter { it.isFile && it.extension.equals("apk", ignoreCase = true) }
            ?.forEach { generated ->
                require(generated.delete()) {
                    "Could not replace generated staged APK: ${generated.absolutePath}"
                }
            }

        stagedInputs.forEach { (source, stableName) ->
            source.copyTo(prebuiltDirectory.resolve(stableName), overwrite = false)
        }
    }
}
