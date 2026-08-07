package io.github.ole.agentsdk.api

import io.github.ole.agentsdk.api.contract.*
import io.github.ole.agentsdk.api.diagnostics.*
import io.github.ole.agentsdk.api.discovery.*
import io.github.ole.agentsdk.api.invocation.*
import io.github.ole.agentsdk.api.preparation.*
import io.github.ole.agentsdk.api.schema.*
import io.github.ole.agentsdk.api.selection.*
import io.github.ole.agentsdk.api.value.*

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApiBoundaryTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    private val root: Path by lazy(::repositoryRoot)

    @Test fun sdkIsOneAndroidArtifactWithPublicContractsAndFacade() {
        val settings = root.resolve("settings.gradle.kts").readText()
        val build = root.resolve("agent-sdk-api/build.gradle.kts").readText()
        val factory = root.resolve("agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt").readText()

        assertTrue(settings.contains("include(\":agent-sdk-api\")"))
        assertFalse(settings.contains(retiredAndroidModule))
        assertFalse(settings.contains(retiredTestSupportModule))
        assertTrue(build.contains("libs.plugins.android.library"))
        assertTrue(build.contains("libs.plugins.ksp"))
        assertTrue(build.contains("libs.room.runtime"))
        assertTrue(factory.contains("fun create(context: Context): AppFunctionSdkClient"))
        assertTrue(factory.contains("fun create(context: Context, configuration: DiagnosticsConfiguration): AppFunctionSdkClient"))
        assertTrue("The facade exposes exactly its two documented factories", Regex("fun create\\(").findAll(factory).count() == 2)
    }

    @Test fun hostFixtureConsumesOnlyTheStagedSingleCoordinate() {
        assertHostFixtureIsArtifactOnly(root.resolve("agent-sdk-host-fixture"))
        val nested = root.resolve("agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts").readText()
        assertTrue(nested.contains("implementation(\"io.github.ole.agentsdk:agent-sdk-api:\$sdkArtifactVersion\")"))
        assertFalse(nested.contains(retiredAndroidModule))
    }

    @Test fun boundaryGuardRejectsRetiredSourceProjectDependencies() {
        val fixture = temporaryFolder.newFolder("fixture").toPath()
        fixture.resolve("build.gradle.kts").writeText("implementation(project(\":$retiredAndroidModule\"))")
        assertThrows(AssertionError::class.java) { assertHostFixtureIsArtifactOnly(fixture) }
    }

    private fun assertHostFixtureIsArtifactOnly(fixture: Path) {
        val build = fixture.resolve("build.gradle.kts").readText()
        assertFalse("Fixture must not retain retired coordinates", build.contains(retiredAndroidModule) || build.contains(retiredTestSupportModule))
    }

    private fun repositoryRoot(): Path {
        var candidate = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize()
        while (candidate.parent != null) {
            if (Files.exists(candidate.resolve("settings.gradle.kts"))) return candidate
            candidate = candidate.parent
        }
        error("Unable to locate repository root")
    }

    private companion object {
        const val retiredAndroidModule = "agent-sdk-" + "android"
        const val retiredTestSupportModule = "agent-sdk-" + "test-support"
    }
}
