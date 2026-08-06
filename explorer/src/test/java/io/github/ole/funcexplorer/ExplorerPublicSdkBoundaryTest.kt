package io.github.ole.funcexplorer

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

class ExplorerPublicSdkBoundaryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val root: Path by lazy(::repositoryRoot)

    @Test
    fun productionSourcesAndBuildScriptUseOnlyTheDocumentedPublicSdkSurface() {
        assertPublicSdkBoundary(
            root.resolve("explorer/src/main/java"),
            root.resolve("explorer/build.gradle.kts"),
        )
    }

    @Test
    fun boundaryGuardRejectsEachRetiredOrDirectDependencyFamily() {
        DENY_FAMILY_FIXTURES.forEach { (name, source) ->
            val fixture = fixtureRoot(name)
            writeFixture(fixture, source = source)

            assertThrows("$name must be rejected", AssertionError::class.java) {
                assertPublicSdkBoundary(fixture.resolve("src/main/java"), fixture.resolve("build.gradle.kts"))
            }
        }

        val permitted = fixtureRoot("permitted-public-sdk")
        writeFixture(
            permitted,
            source = """
                package io.github.ole.funcexplorer.fixture
                import io.github.ole.agentsdk.api.AppFunctionSdkClient
                import io.github.ole.agentsdk.android.AppFunctionSdk
            """.trimIndent(),
        )
        assertPublicSdkBoundary(permitted.resolve("src/main/java"), permitted.resolve("build.gradle.kts"))
    }

    private fun assertPublicSdkBoundary(sourceRoot: Path, buildFile: Path) {
        assertForbidden(buildFile.readText(), BUILD_DENY_PATTERNS, buildFile)
        Files.walk(sourceRoot).use { paths ->
            paths.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }
                .forEach { source -> assertForbidden(source.readText(), SOURCE_DENY_PATTERNS, source) }
        }
    }

    private fun assertForbidden(content: String, patterns: List<Regex>, file: Path) {
        patterns.forEach { pattern ->
            assertTrue("$file violates the public SDK boundary: ${pattern.pattern}", !pattern.containsMatchIn(content))
        }
    }

    private fun fixtureRoot(name: String): Path = temporaryFolder.newFolder(name).toPath()

    private fun writeFixture(root: Path, source: String) {
        root.createDirectories()
        root.resolve("build.gradle.kts").writeText("implementation(project(\":agent-sdk-android\"))")
        val sourceFile = root.resolve("src/main/java/Fixture.kt")
        sourceFile.parent.createDirectories()
        sourceFile.writeText(source)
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
        val BUILD_DENY_PATTERNS = listOf(
            Regex("""libs\.appfunctions(?:\.testing)?"""),
            Regex("""libs\.room(?:\.[A-Za-z0-9_.]+)?"""),
            Regex("""\bksp\s*\("""),
        )
        val SOURCE_DENY_PATTERNS = listOf(
            Regex("""\bandroidx\.appfunctions(?:\.|\b)"""),
            Regex("""\bandroidx\.room(?:\.|\b)"""),
            Regex("""\bio\.github\.ole\.agentsdk\.(?:internal|android\.internal)(?:\.|\b)"""),
            Regex("""\bandroid\.app\.appfunctions\.(?:AppFunctionMetadata|AppFunctionData|AppFunctionResult|AppFunctionResponse)(?:\b|\.)"""),
            Regex("""\bio\.github\.ole\.funcexplorer\.(?:catalog|platform|readiness|smoke)(?:\.|\b)"""),
            Regex("""\b(?:Catalog(?:Models|Reducer|Repository|Screen|ViewModel)|MetadataNormalizer|AppFunctionArgumentSerializer|ArgumentDraft|FormSchemaModels|FormScreen|FormValidator|FormViewModel|History(?:Dao|Database|Destination|Entities|Recovery|Repository|Sanitizer|Screen|ViewModel)|Invocation(?:Integration|Models|OutcomeScreen|ResultModels|ResultNormalizer|Revalidator|ReviewScreen|ReviewViewModel|StateMachine)|AppFunction(?:DataResultDecoder|Gateway)|AndroidIdentityGateway|ApplicationIdentityGateway|Readiness(?:Repository|Models|Screen|ViewModel)|Smoke(?:Contract|StateMachine))\b"""),
        )
        val DENY_FAMILY_FIXTURES = mapOf(
            "androidx-app-functions" to "import androidx.appfunctions.AppFunctionManager",
            "room" to "import androidx.room.RoomDatabase",
            "sdk-internal" to "import io.github.ole.agentsdk.internal.HiddenAdapter",
            "raw-android-metadata" to "import android.app.appfunctions.AppFunctionMetadata",
            "retired-authority" to "import io.github.ole.funcexplorer.catalog.CatalogRepository",
            "retired-history" to "val history = HistoryRepository()",
            "retired-invocation" to "val invocation = InvocationIntegration()",
            "retired-smoke" to "val smoke = SmokeStateMachine()",
        ).mapValues { (_, source) -> "package io.github.ole.funcexplorer.fixture\n$source" }
    }
}
