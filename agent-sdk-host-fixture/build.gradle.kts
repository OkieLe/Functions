import org.gradle.api.tasks.JavaExec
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
val apiProject = checkNotNull(rootProject.findProject(":agent-sdk-api"))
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
                apiProject.layout.buildDirectory.file("libs/agent-sdk-api.jar").get().asFile.absolutePath,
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

tasks.matching { it.name == "test" || it.name == "testDebugUnitTest" }.configureEach {
    dependsOn(verifyAuthorityForgery)
}

dependencies {
    authorityForgeryCompiler("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.2.10")
    authorityForgeryClasspath("org.jetbrains.kotlin:kotlin-stdlib:2.2.10")
    testImplementation(project(":agent-sdk-api"))
    testImplementation(project(":agent-sdk-test-support"))
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}
