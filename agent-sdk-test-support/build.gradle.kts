import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
}

tasks.withType<KotlinCompile>().configureEach {
    friendPaths.from(project(":agent-sdk-api").layout.buildDirectory.file("libs/agent-sdk-api.jar"))
}

dependencies {
    api(project(":agent-sdk-api"))
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}
