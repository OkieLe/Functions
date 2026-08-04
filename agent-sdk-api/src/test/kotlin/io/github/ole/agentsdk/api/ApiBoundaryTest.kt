package io.github.ole.agentsdk.api

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApiBoundaryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val root: Path by lazy(::repositoryRoot)

    @Test
    fun sdkModulesHaveOneWayAndroidToApiDependency() {
        val settings = root.resolve("settings.gradle.kts").readText()
        assertTrue(settings.contains("include(\":agent-sdk-api\")"))
        assertTrue(settings.contains("include(\":agent-sdk-android\")"))

        assertSdkModuleBoundary(root.resolve("agent-sdk-api"), root.resolve("agent-sdk-android"))
        assertApiSourcesIndependent(root.resolve("agent-sdk-api/src/main/kotlin"))
    }

    @Test
    fun moduleBoundaryRejectsReversedAndProductProjectDependencies() {
        val fixtureRoot = temporaryFolder.newFolder("sdk-fixture").toPath()
        val apiRoot = fixtureRoot.resolve("agent-sdk-api")
        val androidRoot = fixtureRoot.resolve("agent-sdk-android")

        writeBuildFile(apiRoot, "implementation(project(\":agent-sdk-android\"))")
        writeBuildFile(androidRoot, "implementation(project(\":agent-sdk-api\"))")
        assertThrows(AssertionError::class.java) {
            assertSdkModuleBoundary(apiRoot, androidRoot)
        }

        writeBuildFile(apiRoot, "")
        writeBuildFile(androidRoot, "implementation(project(\":explorer\"))")
        assertThrows(AssertionError::class.java) {
            assertSdkModuleBoundary(apiRoot, androidRoot)
        }
    }

    @Test
    fun hostFixtureUsesOnlyGeneratedArtifactSdkDependencies() {
        assertTrue(root.resolve("settings.gradle.kts").readText().contains("include(\":agent-sdk-host-fixture\")"))
        assertHostFixtureBuildIsIsolated(root.resolve("agent-sdk-host-fixture"))
    }

    @Test
    fun testSupportHasOnlyApiAndPortableJvmDependencies() {
        assertTrue(root.resolve("settings.gradle.kts").readText().contains("include(\":agent-sdk-test-support\")"))
        assertTestSupportBuildIsIsolated(root.resolve("agent-sdk-test-support"))
        assertTestSupportSourcesAreIsolated(root.resolve("agent-sdk-test-support"))
    }

    @Test
    fun hostFixtureHasOnlyPortableUnitTestSources() {
        assertHostFixtureSourcesAreIsolated(root.resolve("agent-sdk-host-fixture"))
    }

    @Test
    fun hostFixtureBoundaryRejectsHostileDependenciesImportsAndSourceRoots() {
        val fixtureRoot = temporaryFolder.newFolder("host-fixture").toPath()
        writeHostFixtureBuild(
            fixtureRoot,
            """
            dependencies {
                testImplementation(project(\":agent-sdk-api\"))
                implementation(project(\":explorer\"))
            }
            """.trimIndent(),
        )
        assertThrows(AssertionError::class.java) { assertHostFixtureBuildIsIsolated(fixtureRoot) }

        writeHostFixtureBuild(
            fixtureRoot,
            """
            dependencies {
                testImplementation(project(\":agent-sdk-api\"))
                testImplementation(project(\":agent-sdk-android\"))
            }
            """.trimIndent(),
        )
        writeHostFixtureSource(fixtureRoot, "import io.github.ole.agentsdk.android.internal.AndroidClient")
        assertThrows(AssertionError::class.java) { assertHostFixtureSourcesAreIsolated(fixtureRoot) }

        writeHostFixtureSource(fixtureRoot, "import io.github.ole.agentsdk.testsupport.ScriptedAppFunctionSdkClient")
        fixtureRoot.resolve("src/androidTest/kotlin").createDirectories()
        assertThrows(AssertionError::class.java) { assertHostFixtureSourcesAreIsolated(fixtureRoot) }
    }

    @Test
    fun artifactOnlyFixtureBoundaryRejectsSdkSourceAndTestSupportLeakage() {
        val fixtureRoot = temporaryFolder.newFolder("artifact-only-host-fixture").toPath()
        writeHostFixtureBuild(
            fixtureRoot,
            """
            dependencies {
                testImplementation(project(\":agent-sdk-test-support\"))
            }
            """.trimIndent(),
        )
        assertThrows(AssertionError::class.java) { assertHostFixtureBuildIsIsolated(fixtureRoot) }

        writeHostFixtureBuild(
            fixtureRoot,
            """
            dependencies {
                testImplementation(\"io.github.ole.agentsdk:agent-sdk-android:2.3.0\")
            }
            """.trimIndent(),
        )
        writeHostFixtureSource(fixtureRoot, "import io.github.ole.agentsdk.testsupport.ScriptedAppFunctionSdkClient")
        assertThrows(AssertionError::class.java) { assertHostFixtureSourcesAreIsolated(fixtureRoot) }
    }

    @Test
    fun directApiArtifactConsumerRequiresPublishedCoordinatesAndSerializationMetadata() {
        val fixtureBuild = root.resolve("agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts").readText()
        val stagingBuild = root.resolve("agent-sdk-host-fixture/build.gradle.kts").readText()

        assertTrue(fixtureBuild.contains("implementation(\"io.github.ole.agentsdk:agent-sdk-api:2.3.0\")"))
        assertTrue(fixtureBuild.contains("kotlinx-serialization-core-jvm"))
        assertTrue(stagingBuild.contains("<artifactId>kotlinx-serialization-core</artifactId><version>1.8.1</version>"))

        val fixtureRoot = temporaryFolder.newFolder("direct-api-leakage").toPath()
        writeHostFixtureBuild(
            fixtureRoot,
            "testImplementation(project(\":agent-sdk-api\"))",
        )
        assertThrows(AssertionError::class.java) { assertHostFixtureBuildIsIsolated(fixtureRoot) }
        writeHostFixtureBuild(
            fixtureRoot,
            "testImplementation(\"io.github.ole.agentsdk:agent-sdk-api:2.3.0\")",
        )
        assertHostFixtureBuildIsIsolated(fixtureRoot)
    }

    @Test
    fun artifactOnlyFixtureDeclaresProducedArtifactsAndAllPublicScenarios() {
        val build = root.resolve("agent-sdk-host-fixture/build.gradle.kts").readText()
        val fixture = root.resolve(
            "agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt",
        ).readText()

        listOf(
            "releasedApiArtifacts",
            "releasedAndroidArtifacts",
            "stagePhase21ArtifactRepository",
            "bundleReleaseAar",
            "agent-sdk-android:2.3.0",
        ).forEach { required -> assertTrue("Fixture must declare $required", build.contains(required)) }
        listOf(
            "catalogDiscoveryScenario",
            "confirmationChooseAndPrepareScenario",
            "invocationOneShotScenario",
            "diagnosticsConfigurationScenario",
            "historyQueryScenario",
        ).forEach { scenario ->
            assertTrue("Fixture must declare exactly one $scenario method", Regex("fun\\s+$scenario\\s*\\(").findAll(fixture).count() == 1)
        }
    }

    @Test
    fun testSupportBoundaryRejectsAndroidAndProductDependenciesAndImports() {
        val fixtureRoot = temporaryFolder.newFolder("test-support").toPath()
        writeBuildFile(fixtureRoot, "implementation(project(\":agent-sdk-android\"))")
        assertThrows(AssertionError::class.java) { assertTestSupportBuildIsIsolated(fixtureRoot) }

        writeBuildFile(fixtureRoot, "api(project(\":agent-sdk-api\"))")
        writeSourceFile(fixtureRoot.resolve("src/main/kotlin"), "import android.os.Bundle")
        assertThrows(AssertionError::class.java) { assertTestSupportSourcesAreIsolated(fixtureRoot) }
    }

    @Test
    fun apiBoundaryRejectsPlatformAndProductImports() {
        val fixtureRoot = temporaryFolder.newFolder("source-fixture").toPath()
        writeSourceFile(fixtureRoot, "import android.os.Bundle")
        assertThrows(AssertionError::class.java) { assertApiSourcesIndependent(fixtureRoot) }

        writeSourceFile(fixtureRoot, "import androidx.room.Room")
        assertThrows(AssertionError::class.java) { assertApiSourcesIndependent(fixtureRoot) }

        writeSourceFile(fixtureRoot, "import androidx.appfunctions.AppFunctionData")
        assertThrows(AssertionError::class.java) { assertApiSourcesIndependent(fixtureRoot) }

        writeSourceFile(fixtureRoot, "import androidx.appsearch.app.GenericDocument")
        assertThrows(AssertionError::class.java) { assertApiSourcesIndependent(fixtureRoot) }

        writeSourceFile(fixtureRoot, "import io.github.ole.todo.domain.Todo")
        assertThrows(AssertionError::class.java) { assertApiSourcesIndependent(fixtureRoot) }

        writeSourceFile(fixtureRoot, "import kotlinx.serialization.Serializable")
        assertApiSourcesIndependent(fixtureRoot)
    }

    @Test
    fun invocationContractAndPortableClientSignatureStayAndroidFree() {
        val apiRoot = root.resolve("agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api")
        val models = apiRoot.resolve("InvocationModels.kt").readText()
        val client = apiRoot.resolve("AppFunctionSdkClient.kt").readText()
        val diagnostics = apiRoot.resolve("DiagnosticModels.kt").readText()

        assertTrue(models.contains("@Serializable\nsealed interface InvocationOutcome"))
        assertTrue(models.contains("data class Success("))
        assertTrue(models.contains("data class LocalRejection"))
        assertTrue(models.contains("data class AvailabilityOrPolicy"))
        assertTrue(models.contains("data class ProviderFailure"))
        assertTrue(models.contains("data class SystemFailure"))
        assertTrue(models.contains("data class UncertainAfterDispatch"))
        assertTrue(models.contains("data class CancelledBeforeDispatch"))
        assertTrue(models.contains("data class CancelledAfterDispatch"))
        assertTrue(client.contains("interface AppFunctionSdkClient"))
        assertTrue(client.contains("suspend fun discover(packageName: String): DiscoveryOutcome"))
        assertTrue(!client.contains("suspend fun invoke("))
        assertTrue(client.contains("fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration)"))
        assertTrue(client.contains("suspend fun diagnosticHistory(") && client.contains("limit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT"))
        assertTrue(client.contains("suspend fun close()"))
        assertTrue(diagnostics.contains("data class DiagnosticRecord("))
        assertTrue(diagnostics.contains("val correlationId: String"))
        assertTrue(diagnostics.contains("val diagnosticMessage: String"))
        assertTrue(diagnostics.contains("enum class DiagnosticOutcomeCategory"))
        assertTrue(diagnostics.contains("enum class CaptureProvenance"))
        assertTrue(diagnostics.contains("const val DEFAULT_DIAGNOSTIC_HISTORY_LIMIT = 20"))
        assertTrue(diagnostics.contains("const val MAX_DIAGNOSTIC_HISTORY_LIMIT = 100"))
        assertTrue(diagnostics.contains("data class DiagnosticsConfiguration("))
        assertTrue(diagnostics.contains("data class DiagnosticHistoryViewport("))
        assertApiSourcesIndependent(apiRoot)

        listOf("CancellationSignal", "OutcomeReceiver", "TerminalScheduler", "ElapsedClock", "Executor").forEach { control ->
            assertTrue("Public API must not expose Android invocation control $control", !models.contains(control))
            assertTrue("Public client must not expose Android invocation control $control", !client.contains(control))
        }
    }

    @Test
    fun portableInvocationFacadeDoesNotPublishAndroidWitnessOrRaceControlTypes() {
        val apiRoot = root.resolve("agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api")
        val publicSources = listOf(
            apiRoot.resolve("AppFunctionSdkClient.kt"),
            apiRoot.resolve("CapabilityModels.kt"),
            apiRoot.resolve("InvocationModels.kt"),
            apiRoot.resolve("WorkflowOutcomes.kt"),
        )

        listOf(
            "android.app.appfunctions",
            "androidx.appfunctions",
            "AppFunctionMetadata",
            "IssuedSelection",
            "AndroidInvocationTestDiscovery",
            "AndroidInvocationDependencies",
            "CancellationSignal",
            "OutcomeReceiver",
            "TerminalScheduler",
            "ElapsedClock",
            "Executor",
        ).forEach { privateSeam ->
            publicSources.forEach { source ->
                assertTrue(
                    "Portable public source $source must not publish private invocation seam $privateSeam",
                    !source.readText().contains(privateSeam),
                )
            }
        }
        assertApiSourcesIndependent(apiRoot)
    }

    @Test
    fun publicFacadeRetiresDirectSelectionValidationAndInvocationChoreography() {
        val apiRoot = root.resolve("agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api")
        val stagedClient = apiRoot.resolve("AppFunctionSdkClient.kt").readText()
        val retiredClient = apiRoot.resolve("AppFunctionClient.kt").readText()
        val retiredSelection = apiRoot.resolve("SelectionModels.kt").readText()

        listOf("fun select(", "fun validateArguments(", "fun revalidate(", "suspend fun invoke(").forEach { directOperation ->
            assertTrue("Staged client must not publish $directOperation", !stagedClient.contains(directOperation))
            assertTrue("Retired v2.2 client must not publish $directOperation", !retiredClient.contains(directOperation))
        }
        listOf("data class SelectedFunction", "sealed interface SelectionResult", "sealed interface RevalidationResult").forEach { structuralAuthority ->
            assertTrue("Public API must not publish $structuralAuthority", !retiredSelection.contains(structuralAuthority))
        }
    }

    @Test
    fun diagnosticsContractIsPortableBoundedAndReadOnly() {
        val apiRoot = root.resolve("agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api")
        val client = apiRoot.resolve("AppFunctionSdkClient.kt").readText()
        val diagnostics = apiRoot.resolve("DiagnosticModels.kt").readText()

        assertTrue(diagnostics.contains("const val MAX_DIAGNOSTIC_NAMESPACE_LENGTH = 160"))
        assertTrue(diagnostics.contains("data class DiagnosticHistoryQuery("))
        assertTrue(diagnostics.contains("sealed interface DiagnosticHistoryResult"))
        assertTrue(diagnostics.contains("data class Page("))
        assertTrue(diagnostics.contains("data object InvalidCursor"))
        assertTrue(diagnostics.contains("data object Unavailable"))
        assertTrue(client.contains("fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration)"))
        assertTrue(client.contains("suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult"))

        listOf("fun delete", "fun clear", "fun retention", "fun health", "fun search", "fun replay", "fun batch", "fun fallback").forEach { forbidden ->
            assertTrue("Public diagnostics API must not expose $forbidden", !client.contains(forbidden))
            assertTrue("Public diagnostics models must not expose $forbidden", !diagnostics.contains(forbidden))
        }
        assertApiSourcesIndependent(apiRoot)
    }

    @Test
    fun legacyAbiBaselineTracksTheApprovedStagedClientContract() {
        val apiModule = root.resolve("agent-sdk-api")
        val buildScript = apiModule.resolve("build.gradle.kts").readText()
        val baseline = apiModule.resolve("api/agent-sdk-api.api")

        assertTrue(buildScript.contains("ExperimentalAbiValidation"))
        assertTrue(buildScript.contains("abiValidation") && buildScript.contains("enabled.set(true)"))
        assertTrue("The v2.3 ABI reference must be checked in", Files.isRegularFile(baseline))

        val contract = baseline.readText()
        assertTrue(contract.contains("interface class io/github/ole/agentsdk/api/AppFunctionSdkClient"))
        assertTrue(contract.contains("discover"))
        assertTrue(contract.contains("updateDiagnosticsConfiguration"))
        assertTrue(contract.contains("diagnosticHistory"))
    }

    @Test
    fun legacyAbiBaselineHasAnExplicitReviewedUpdateProcedure() {
        val waveRecord = root.resolve(".planning/phases/21-consumer-release-readiness/21-WAVE-0.md")
        val migrationGuide = root.resolve("docs/sdk-v2.3-migration.md")

        assertTrue("The release record must document the normal ABI gate", Files.isRegularFile(waveRecord))
        assertTrue("An intentional ABI update must include migration guidance", Files.isRegularFile(migrationGuide))

        val procedure = waveRecord.readText()
        assertTrue(procedure.contains(":agent-sdk-api:checkLegacyAbi"))
        assertTrue(procedure.contains(":agent-sdk-api:updateLegacyAbi"))
        assertTrue(procedure.contains("review the generated API diff"))
        assertTrue(procedure.contains("docs/sdk-v2.3-migration.md"))
    }

    @Test
    fun migrationGuideMapsTheRetiredDirectClientToThePublicStagedWorkflow() {
        val guide = root.resolve("docs/sdk-v2.3-migration.md")
        assertTrue("The v2.3 host migration guide must be published", Files.isRegularFile(guide))

        val migration = guide.readText()
        listOf("discover", "select", "validateArguments", "revalidate", "invoke").forEach { operation ->
            assertTrue("Guide must identify retired v2.2 $operation", migration.contains("`$operation"))
        }
        listOf("DiscoverySession.choose", "ChosenFunction.prepare", "PreparedInvocation.invoke").forEach { stagedOperation ->
            assertTrue("Guide must identify staged $stagedOperation", migration.contains("`$stagedOperation"))
        }
        listOf(
            "re-prepare",
            "consumed before every terminal outcome",
            "client or process recreation",
            "safe to render",
            "same configured AppFunctionSdkClient",
            "never requests an automatic retry",
            "no compatibility shim",
        ).forEach { contract ->
            assertTrue("Guide must state $contract", migration.contains(contract))
        }

        val fixture = root.resolve("agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt").readText()
        listOf("catalogDiscoveryScenario", "confirmationChooseAndPrepareScenario", "invocationOneShotScenario", "diagnosticsConfigurationScenario", "historyQueryScenario").forEach { identifier ->
            assertTrue("Public fixture must compile the guide flow via $identifier", fixture.contains(identifier))
        }
    }

    @Test
    fun androidResultConversionStaysPrivateAndBuildDoesNotRewriteReleasedArtifacts() {
        val factory = root.resolve("agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt")
        val buildScript = root.resolve("agent-sdk-android/build.gradle.kts").readText()

        assertTrue("Result transport conversion must remain implementation-private", factory.readText().contains("private object AndroidResultDecoder"))
        assertTrue("Android factory must keep the portable staged return type", factory.readText().contains("fun create(context: Context): AppFunctionSdkClient"))
        assertTrue("Release AAR must be verified as assembled, never rewritten", !buildScript.contains("zipTree(") && !buildScript.contains("rewriteAar"))
    }

    private fun assertSdkModuleBoundary(apiRoot: Path, androidRoot: Path) {
        val apiBuild = apiRoot.resolve("build.gradle.kts").readText()
        val androidBuild = androidRoot.resolve("build.gradle.kts").readText()
        assertForbiddenProjectDependency(apiBuild, apiRoot)
        assertForbiddenProjectDependency(androidBuild, androidRoot, allowApi = true)
        assertTrue("$apiRoot must use Kotlin/JVM", apiBuild.contains("libs.plugins.kotlin.jvm"))
        assertTrue("$apiRoot must not use Android Gradle configuration", !apiBuild.contains("android {"))
    }

    private fun assertHostFixtureBuildIsIsolated(fixtureRoot: Path) {
        val buildScript = fixtureRoot.resolve("build.gradle.kts").readText()
        HOST_FIXTURE_PROJECT_DEPENDENCIES.findAll(buildScript).forEach { match ->
            assertTrue(
                "$fixtureRoot must not declare SDK source-project dependencies",
                false,
            )
        }
        assertTrue(
            "$fixtureRoot must not use direct project dependency syntax",
            !DIRECT_PROJECT_DEPENDENCY.containsMatchIn(buildScript),
        )
        HOST_FIXTURE_FORBIDDEN_BUILD_TOKENS.forEach { forbidden ->
            assertTrue("$fixtureRoot has forbidden product/UI/persistence dependency $forbidden", !buildScript.contains(forbidden))
        }
    }

    private fun assertTestSupportBuildIsIsolated(moduleRoot: Path) {
        val buildScript = moduleRoot.resolve("build.gradle.kts").readText()
        TEST_SUPPORT_PROJECT_DEPENDENCIES.findAll(buildScript).forEach { match ->
            assertTrue(
                "$moduleRoot must depend only on the public API project",
                match.groupValues[2] == "agent-sdk-api",
            )
        }
        assertTrue("$moduleRoot must use Kotlin/JVM", buildScript.contains("libs.plugins.kotlin.jvm"))
        TEST_SUPPORT_FORBIDDEN_BUILD_TOKENS.forEach { forbidden ->
            assertTrue("$moduleRoot has forbidden dependency $forbidden", !buildScript.contains(forbidden))
        }
    }

    private fun assertHostFixtureSourcesAreIsolated(fixtureRoot: Path) {
        listOf("src/main", "src/androidTest").forEach { sourceRoot ->
            assertTrue("$fixtureRoot must not have $sourceRoot", !Files.exists(fixtureRoot.resolve(sourceRoot)))
        }
        val testSources = fixtureRoot.resolve("src/test/kotlin")
        if (!Files.exists(testSources)) return
        Files.walk(testSources).use { paths ->
            paths.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }
                .forEach { source ->
                    HOST_FIXTURE_FORBIDDEN_IMPORTS.forEach { forbidden ->
                        assertTrue("$source contains forbidden fixture import $forbidden", !source.readText().contains(forbidden))
                    }
                }
        }
    }

    private fun assertApiSourcesIndependent(sourceRoot: Path) {
        if (!Files.exists(sourceRoot)) return
        Files.walk(sourceRoot).use { paths ->
            paths.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }
                .forEach { source ->
                    FORBIDDEN_IMPORTS.forEach { forbidden ->
                        assertTrue("$source contains forbidden import $forbidden", !source.readText().contains(forbidden))
                    }
                }
        }
    }

    private fun assertTestSupportSourcesAreIsolated(moduleRoot: Path) {
        val sourceRoot = moduleRoot.resolve("src")
        if (!Files.exists(sourceRoot)) return
        Files.walk(sourceRoot).use { paths ->
            paths.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }
                .forEach { source ->
                    TEST_SUPPORT_FORBIDDEN_IMPORTS.forEach { forbidden ->
                        assertTrue("$source contains forbidden test-support import $forbidden", !source.readText().contains(forbidden))
                    }
                }
        }
    }

    private fun assertForbiddenProjectDependency(buildScript: String, source: Path, allowApi: Boolean = false) {
        PROJECT_DEPENDENCIES.findAll(buildScript).forEach { match ->
            val dependency = match.groupValues[1]
            assertTrue(
                "$source has forbidden project dependency :$dependency",
                allowApi && dependency == "agent-sdk-api",
            )
        }
    }

    private fun writeBuildFile(moduleRoot: Path, dependency: String) {
        moduleRoot.createDirectories()
        moduleRoot.resolve("build.gradle.kts").writeText(dependency)
    }

    private fun writeSourceFile(sourceRoot: Path, importLine: String) {
        sourceRoot.createDirectories()
        sourceRoot.resolve("Fixture.kt").writeText("package fixture\n$importLine\n")
    }

    private fun writeHostFixtureBuild(fixtureRoot: Path, contents: String) {
        fixtureRoot.createDirectories()
        fixtureRoot.resolve("build.gradle.kts").writeText(contents)
    }

    private fun writeHostFixtureSource(fixtureRoot: Path, importLine: String) {
        val sourceRoot = fixtureRoot.resolve("src/test/kotlin")
        sourceRoot.createDirectories()
        sourceRoot.resolve("Fixture.kt").writeText("package fixture\n$importLine\n")
    }

    private fun repositoryRoot(): Path {
        var candidate = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize()
        while (candidate.parent != null) {
            if (Files.exists(candidate.resolve("settings.gradle.kts"))) return candidate
            candidate = candidate.parent
        }
        error("Unable to locate repository root from ${System.getProperty("user.dir")}")
    }

    private companion object {
        val PROJECT_DEPENDENCIES = Regex("""project\s*\(\s*[\"']:(agent-sdk-api|agent-sdk-android|app|explorer|explorer-smoke-provider)[\"']\s*\)""")
        val HOST_FIXTURE_PROJECT_DEPENDENCIES = Regex(
            """\b(testImplementation|implementation|api|compileOnly|runtimeOnly)\s*\(\s*project\s*\(\s*[\"']:(agent-sdk-api|agent-sdk-test-support|agent-sdk-android|app|explorer|explorer-smoke-provider)[\"']\s*\)\s*\)""",
        )
        val DIRECT_PROJECT_DEPENDENCY = Regex("""(?<!\.)\bproject\s*\(""")
        val HOST_FIXTURE_FORBIDDEN_BUILD_TOKENS = listOf(
            "androidx.compose",
            "io.github.ole.todo",
            "io.github.ole.funcexplorer",
        )
        val HOST_FIXTURE_FORBIDDEN_IMPORTS = listOf(
            "import android.internal.",
            "import android.os.Bundle",
            "import android.os.Parcelable",
            "import androidx.compose.",
            "import androidx.room.",
            "import io.github.ole.agentsdk.android.internal.",
            "import io.github.ole.agentsdk.testsupport.",
            "import io.github.ole.funcexplorer.",
            "import io.github.ole.todo.",
        )
        val FORBIDDEN_IMPORTS = listOf(
            "import android.",
            "import androidx.",
            "import io.github.ole.todo.",
            "import io.github.ole.funcexplorer.",
            "import android.os.Bundle",
            "import android.os.Parcelable",
            "import androidx.room.",
        )
        val TEST_SUPPORT_PROJECT_DEPENDENCIES = Regex(
            """\b(implementation|api|compileOnly|runtimeOnly|testImplementation)\s*\(\s*project\s*\(\s*[\"']:(agent-sdk-api|agent-sdk-android|app|explorer|explorer-smoke-provider)[\"']\s*\)\s*\)""",
        )
        val TEST_SUPPORT_FORBIDDEN_BUILD_TOKENS = listOf(
            "libs.plugins.android",
            "project(\":agent-sdk-android\")",
            "project(\":app\")",
            "project(\":explorer\")",
            "project(\":explorer-smoke-provider\")",
            "androidx.",
            "room",
        )
        val TEST_SUPPORT_FORBIDDEN_IMPORTS = listOf(
            "import android.",
            "import androidx.",
            "import io.github.ole.agentsdk.android.",
            "import io.github.ole.funcexplorer.",
            "import io.github.ole.todo.",
            "import androidx.room.",
        )
    }
}
