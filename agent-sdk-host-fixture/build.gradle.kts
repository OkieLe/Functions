import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.Exec
import java.io.ByteArrayOutputStream
import java.io.File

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

val authorityForgeryCompiler by configurations.creating
val authorityForgeryClasspath by configurations.creating
val releasedApiArtifacts by configurations.creating {
    isTransitive = false
}
val releasedAndroidArtifacts by configurations.creating
val sdkArtifactVersion = providers.gradleProperty("sdkArtifactVersion").get()
// Kept outside Android's default variants so the fixture is compiled only by its negative check.
val authorityForgerySourceSet = layout.projectDirectory.dir("src/authority-forgery/kotlin")
val phase22VerifyLegalPublicFakes by tasks.registering(JavaExec::class) {
    dependsOn("stagePhase22ArtifactRepository")
    val source = authorityForgerySourceSet.file("io/github/ole/agentsdk/hostfixture/ForgedAuthorityConsumer.kt")
    val output = layout.buildDirectory.dir("authority-forgery/classes")
    classpath = authorityForgeryCompiler
    mainClass.set("org.jetbrains.kotlin.cli.jvm.K2JVMCompiler")
    args(
        source.asFile.absolutePath,
        "-no-stdlib",
        "-no-reflect",
        "-d", output.get().asFile.absolutePath,
    )
    doFirst {
        args(
            "-classpath", listOf(
                releasedApiArtifacts.singleFile.absolutePath,
                authorityForgeryClasspath.asPath,
            ).joinToString(File.pathSeparator),
        )
    }
}

// Phase 22 proves a future host consumes the packaged outputs, not this build's SDK projects.
val phase22ArtifactRepository = layout.buildDirectory.dir("phase22-artifact-repository")
val stagePhase22ArtifactRepository by tasks.registering(Sync::class) {
    dependsOn(":agent-sdk-api:jar", ":agent-sdk-android:bundleReleaseAar")
    into(phase22ArtifactRepository)
    from(rootProject.project(":agent-sdk-api").layout.buildDirectory.file("libs/agent-sdk-api.jar")) {
        into("io/github/ole/agentsdk/agent-sdk-api/$sdkArtifactVersion")
        rename { "agent-sdk-api-$sdkArtifactVersion.jar" }
    }
    from(rootProject.project(":agent-sdk-android").layout.buildDirectory.file("outputs/aar/agent-sdk-android-release.aar")) {
        into("io/github/ole/agentsdk/agent-sdk-android/$sdkArtifactVersion")
        rename { "agent-sdk-android-$sdkArtifactVersion.aar" }
    }
    doLast {
        val repository = phase22ArtifactRepository.get().asFile
        fun pom(coordinates: String, packaging: String = "jar", body: String) = File(repository, coordinates).apply {
            parentFile.mkdirs()
            writeText("""<project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion><groupId>io.github.ole.agentsdk</groupId><artifactId>${name.substringBeforeLast('-')}</artifactId><version>$sdkArtifactVersion</version><packaging>$packaging</packaging>$body</project>""")
        }
        pom("io/github/ole/agentsdk/agent-sdk-api/$sdkArtifactVersion/agent-sdk-api-$sdkArtifactVersion.pom", body = """
            <dependencies>
              <dependency><groupId>org.jetbrains.kotlinx</groupId><artifactId>kotlinx-serialization-core</artifactId><version>1.8.1</version></dependency>
              <dependency><groupId>org.jetbrains.kotlinx</groupId><artifactId>kotlinx-coroutines-core</artifactId><version>1.10.2</version></dependency>
            </dependencies>
        """.trimIndent())
        pom("io/github/ole/agentsdk/agent-sdk-android/$sdkArtifactVersion/agent-sdk-android-$sdkArtifactVersion.pom", "aar", """
            <dependencies>
              <dependency><groupId>io.github.ole.agentsdk</groupId><artifactId>agent-sdk-api</artifactId><version>$sdkArtifactVersion</version></dependency>
              <dependency><groupId>androidx.appfunctions</groupId><artifactId>appfunctions</artifactId><version>1.0.0-alpha10</version></dependency>
              <dependency><groupId>org.jetbrains.kotlinx</groupId><artifactId>kotlinx-coroutines-android</artifactId><version>1.10.2</version></dependency>
              <dependency><groupId>org.jetbrains.kotlinx</groupId><artifactId>kotlinx-serialization-json</artifactId><version>1.8.1</version></dependency>
              <dependency><groupId>androidx.room</groupId><artifactId>room-runtime</artifactId><version>2.8.4</version></dependency>
              <dependency><groupId>androidx.room</groupId><artifactId>room-ktx</artifactId><version>2.8.4</version></dependency>
            </dependencies>
        """.trimIndent())
    }
}

val phase22ExtractedAndroidClasses = layout.buildDirectory.file("phase22-android-classes/classes.jar")
val phase22StagedAndroidAar = phase22ArtifactRepository.map {
    it.file("io/github/ole/agentsdk/agent-sdk-android/$sdkArtifactVersion/agent-sdk-android-$sdkArtifactVersion.aar")
}
val phase22ExtractAndroidClasses by tasks.registering(Sync::class) {
    dependsOn(stagePhase22ArtifactRepository)
    from({ zipTree(phase22StagedAndroidAar.get().asFile) }) { include("classes.jar") }
    into(phase22ExtractedAndroidClasses.get().asFile.parentFile)
}

val phase22VerifyUnauthorizedApiIssuerAccess by tasks.registering(JavaExec::class) {
    dependsOn(phase22VerifyLegalPublicFakes, phase22ExtractAndroidClasses)
    val source = authorityForgerySourceSet.file("io/github/ole/agentsdk/hostfixture/UnauthorizedApiIssuerAccessConsumer.kt")
    val output = layout.buildDirectory.dir("phase22-unauthorized-api-issuer/classes")
    val diagnostics = ByteArrayOutputStream()
    classpath = authorityForgeryCompiler
    mainClass.set("org.jetbrains.kotlin.cli.jvm.K2JVMCompiler")
    args(source.asFile.absolutePath, "-no-stdlib", "-no-reflect", "-d", output.get().asFile.absolutePath)
    isIgnoreExitValue = true
    standardOutput = diagnostics
    errorOutput = diagnostics
    doFirst {
        args("-classpath", listOf(releasedApiArtifacts.singleFile.absolutePath, authorityForgeryClasspath.asPath).joinToString(File.pathSeparator))
    }
    doLast {
        check(executionResult.get().exitValue != 0) {
            "Unauthorized API issuer consumer unexpectedly accessed StagedWorkflowIssuer from the staged API artifact"
        }
        check(diagnostics.toString().contains("StagedWorkflowIssuer")) {
            "Unauthorized API issuer diagnostics did not name StagedWorkflowIssuer: ${diagnostics}"
        }
    }
}

val phase22VerifyUnauthorizedAndroidMinterAccess by tasks.registering(JavaExec::class) {
    dependsOn(phase22VerifyLegalPublicFakes, phase22ExtractAndroidClasses)
    val source = authorityForgerySourceSet.file("io/github/ole/agentsdk/hostfixture/UnauthorizedAndroidMinterAccessConsumer.kt")
    val output = layout.buildDirectory.dir("phase22-unauthorized-android-minter/classes")
    val diagnostics = ByteArrayOutputStream()
    classpath = authorityForgeryCompiler
    mainClass.set("org.jetbrains.kotlin.cli.jvm.K2JVMCompiler")
    args(source.asFile.absolutePath, "-no-stdlib", "-no-reflect", "-d", output.get().asFile.absolutePath)
    isIgnoreExitValue = true
    standardOutput = diagnostics
    errorOutput = diagnostics
    doFirst {
        args("-classpath", listOf(releasedApiArtifacts.singleFile.absolutePath, phase22ExtractedAndroidClasses.get().asFile.absolutePath, authorityForgeryClasspath.asPath).joinToString(File.pathSeparator))
    }
    doLast {
        check(executionResult.get().exitValue != 0) {
            "Unauthorized Android minter consumer unexpectedly accessed StagedAndroidClient from staged artifacts"
        }
        check(diagnostics.toString().contains("StagedAndroidClient")) {
            "Unauthorized Android minter diagnostics did not name StagedAndroidClient: ${diagnostics}"
        }
    }
}

val phase22VerifyUnauthorizedArtifactAccess by tasks.registering {
    dependsOn(
        phase22VerifyLegalPublicFakes,
        phase22VerifyUnauthorizedApiIssuerAccess,
        phase22VerifyUnauthorizedAndroidMinterAccess,
    )
}

val phase22IsolatedArtifactConsumerProbe by tasks.registering(Exec::class) {
    dependsOn(stagePhase22ArtifactRepository)
    workingDir(layout.projectDirectory.dir("isolated-artifact-consumer"))
    commandLine(rootProject.file("gradlew").absolutePath, "testDebugUnitTest", "--no-daemon", "--stacktrace", "-PartifactRepository=${phase22ArtifactRepository.get().asFile.absolutePath}", "-PsdkArtifactVersion=$sdkArtifactVersion")
}

val phase24IsolatedReleaseDiagnosticsRuntimeProbe by tasks.registering(Exec::class) {
    dependsOn(stagePhase22ArtifactRepository)
    val java21 = javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
    workingDir(layout.projectDirectory.dir("isolated-artifact-consumer"))
    environment("JAVA_HOME", java21.get().metadata.installationPath.asFile.absolutePath)
    commandLine(rootProject.file("gradlew").absolutePath, "testDebugUnitTest", "--no-daemon", "--stacktrace", "-PartifactRepository=${phase22ArtifactRepository.get().asFile.absolutePath}", "-PsdkArtifactVersion=$sdkArtifactVersion", "--tests", "io.github.ole.agentsdk.isolatedconsumer.IsolatedReleaseDiagnosticsRuntimeTest")
}

tasks.matching { it.name == "test" || it.name == "testDebugUnitTest" }.configureEach {
    dependsOn(phase22VerifyLegalPublicFakes, phase22VerifyUnauthorizedArtifactAccess, stagePhase22ArtifactRepository)
}

tasks.configureEach {
    if (name.endsWith("UnitTestAarMetadata")) {
        dependsOn(stagePhase22ArtifactRepository)
    }
}

dependencies {
    authorityForgeryCompiler("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.2.10")
    authorityForgeryClasspath("org.jetbrains.kotlin:kotlin-stdlib:2.2.10")
    releasedApiArtifacts("io.github.ole.agentsdk:agent-sdk-api:$sdkArtifactVersion")
    releasedAndroidArtifacts("io.github.ole.agentsdk:agent-sdk-android:$sdkArtifactVersion")
    testImplementation("io.github.ole.agentsdk:agent-sdk-android:$sdkArtifactVersion")
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.coroutines.test)
}
