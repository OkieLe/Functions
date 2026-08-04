import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.Exec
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
// Kept outside Android's default variants so the fixture is compiled only by its negative check.
val authorityForgerySourceSet = layout.projectDirectory.dir("src/authority-forgery/kotlin")
val verifyAuthorityForgery by tasks.registering(JavaExec::class) {
    dependsOn(":agent-sdk-api:jar")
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
    isIgnoreExitValue = true
    doFirst {
        args(
            "-classpath", listOf(
                releasedApiArtifacts.singleFile.absolutePath,
                authorityForgeryClasspath.asPath,
            ).joinToString(File.pathSeparator),
        )
    }
    doLast {
        check(executionResult.get().exitValue != 0) {
            "Hostile consumer unexpectedly compiled staged authority implementations"
        }
    }
}

// Wave 0 proves a future host consumes the packaged outputs, not this build's SDK projects.
val phase21ArtifactRepository = layout.buildDirectory.dir("phase21-artifact-repository")
val stagePhase21ArtifactRepository by tasks.registering(Sync::class) {
    dependsOn(":agent-sdk-api:jar", ":agent-sdk-android:bundleReleaseAar")
    into(phase21ArtifactRepository)
    from(rootProject.project(":agent-sdk-api").layout.buildDirectory.file("libs/agent-sdk-api.jar")) {
        into("io/github/ole/agentsdk/agent-sdk-api/2.3.0")
        rename { "agent-sdk-api-2.3.0.jar" }
    }
    from(rootProject.project(":agent-sdk-android").layout.buildDirectory.file("outputs/aar/agent-sdk-android-release.aar")) {
        into("io/github/ole/agentsdk/agent-sdk-android/2.3.0")
        rename { "agent-sdk-android-2.3.0.aar" }
    }
    doLast {
        val repository = phase21ArtifactRepository.get().asFile
        fun pom(coordinates: String, packaging: String = "jar", body: String) = File(repository, coordinates).apply {
            parentFile.mkdirs()
            writeText("""<project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion><groupId>io.github.ole.agentsdk</groupId><artifactId>${name.substringBeforeLast('-')}</artifactId><version>2.3.0</version><packaging>$packaging</packaging>$body</project>""")
        }
        pom("io/github/ole/agentsdk/agent-sdk-api/2.3.0/agent-sdk-api-2.3.0.pom", body = """
            <dependencies>
              <dependency><groupId>org.jetbrains.kotlinx</groupId><artifactId>kotlinx-serialization-core</artifactId><version>1.8.1</version></dependency>
              <dependency><groupId>org.jetbrains.kotlinx</groupId><artifactId>kotlinx-coroutines-core</artifactId><version>1.10.2</version></dependency>
            </dependencies>
        """.trimIndent())
        pom("io/github/ole/agentsdk/agent-sdk-android/2.3.0/agent-sdk-android-2.3.0.pom", "aar", """
            <dependencies>
              <dependency><groupId>io.github.ole.agentsdk</groupId><artifactId>agent-sdk-api</artifactId><version>2.3.0</version></dependency>
              <dependency><groupId>androidx.appfunctions</groupId><artifactId>appfunctions</artifactId><version>1.0.0-alpha10</version></dependency>
              <dependency><groupId>org.jetbrains.kotlinx</groupId><artifactId>kotlinx-coroutines-android</artifactId><version>1.10.2</version></dependency>
              <dependency><groupId>org.jetbrains.kotlinx</groupId><artifactId>kotlinx-serialization-json</artifactId><version>1.8.1</version></dependency>
              <dependency><groupId>androidx.room</groupId><artifactId>room-runtime</artifactId><version>2.8.4</version></dependency>
              <dependency><groupId>androidx.room</groupId><artifactId>room-ktx</artifactId><version>2.8.4</version></dependency>
            </dependencies>
        """.trimIndent())
    }
}

val phase21IsolatedArtifactConsumerProbe by tasks.registering(Exec::class) {
    dependsOn(stagePhase21ArtifactRepository)
    workingDir(layout.projectDirectory.dir("isolated-artifact-consumer"))
    commandLine(rootProject.file("gradlew").absolutePath, "testDebugUnitTest", "--no-daemon", "--stacktrace", "-PartifactRepository=${phase21ArtifactRepository.get().asFile.absolutePath}")
}

tasks.matching { it.name == "test" || it.name == "testDebugUnitTest" }.configureEach {
    dependsOn(verifyAuthorityForgery, stagePhase21ArtifactRepository)
}

dependencies {
    authorityForgeryCompiler("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.2.10")
    authorityForgeryClasspath("org.jetbrains.kotlin:kotlin-stdlib:2.2.10")
    releasedApiArtifacts("io.github.ole.agentsdk:agent-sdk-api:2.3.0")
    releasedAndroidArtifacts("io.github.ole.agentsdk:agent-sdk-android:2.3.0")
    testImplementation("io.github.ole.agentsdk:agent-sdk-android:2.3.0")
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.coroutines.test)
}
