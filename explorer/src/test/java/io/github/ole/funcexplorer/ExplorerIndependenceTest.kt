package io.github.ole.funcexplorer

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.rules.TemporaryFolder
import org.junit.Rule
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExplorerIndependenceTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val root: Path by lazy(::repositoryRoot)

    @Test
    fun explorerIdentityAndLauncherMatchLockedContract() {
        val buildFile = root.resolve("explorer/build.gradle.kts").readText()
        assertTrue(buildFile.contains("""namespace = "$EXPLORER_PACKAGE""""))
        assertTrue(buildFile.contains("""applicationId = "$EXPLORER_PACKAGE""""))

        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(EXPLORER_PACKAGE, context.packageName)
        assertEquals(
            APP_NAME,
            context.packageManager.getApplicationLabel(context.applicationInfo).toString(),
        )

        val launcherIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(EXPLORER_PACKAGE)
        val launchers = context.packageManager.queryIntentActivities(launcherIntent, 0)
        assertEquals(1, launchers.size)
        assertEquals(
            "$EXPLORER_PACKAGE.MainActivity",
            launchers.single().activityInfo.name,
        )
        assertEquals(
            APP_NAME,
            launchers.single().loadLabel(context.packageManager).toString(),
        )
    }

    @Test
    fun repositoryModulesHaveNoTodoOrProjectCoupling() {
        assertIndependentModule(
            moduleRoot = root.resolve("explorer"),
            allowedPackageRoot = EXPLORER_PACKAGE,
        )
        assertIndependentModule(
            moduleRoot = root.resolve("explorer-smoke-provider"),
            allowedPackageRoot = SMOKE_PROVIDER_PACKAGE,
        )
    }

    @Test
    fun boundaryGuardRejectsInjectedAppDependencyAndTodoImport() {
        val dependencyFixture = temporaryFolder.newFolder("dependency-fixture").toPath()
        writeFixture(
            dependencyFixture,
            buildScript = """implementation(project(":app"))""",
            source = "package $EXPLORER_PACKAGE",
        )
        assertThrows(AssertionError::class.java) {
            assertIndependentModule(dependencyFixture, EXPLORER_PACKAGE)
        }

        val importFixture = temporaryFolder.newFolder("import-fixture").toPath()
        writeFixture(
            importFixture,
            buildScript = "implementation(libs.appfunctions)",
            source = """
                package $EXPLORER_PACKAGE
                import io.github.ole.todo.domain.Todo
            """.trimIndent(),
        )
        assertThrows(AssertionError::class.java) {
            assertIndependentModule(importFixture, EXPLORER_PACKAGE)
        }
    }

    private fun assertIndependentModule(moduleRoot: Path, allowedPackageRoot: String) {
        val buildFile = moduleRoot.resolve("build.gradle.kts").readText()
        assertForbidden(buildFile, PROJECT_DEPENDENCY, moduleRoot.resolve("build.gradle.kts"))

        val sourceRoot = moduleRoot.resolve("src/main/java")
        if (!Files.exists(sourceRoot)) return

        Files.walk(sourceRoot).use { paths ->
            paths
                .filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }
                .forEach { sourceFile ->
                    val source = sourceFile.readText()
                    val packageName = PACKAGE_DECLARATION.find(source)?.groupValues?.get(1)
                    assertTrue(
                        "$sourceFile must declare a package under $allowedPackageRoot",
                        packageName == allowedPackageRoot ||
                            packageName?.startsWith("$allowedPackageRoot.") == true,
                    )
                    assertForbidden(source, TODO_PACKAGE, sourceFile)
                    assertForbidden(source, TODO_IDENTIFIER, sourceFile)
                }
        }
    }

    private fun assertForbidden(content: String, pattern: Regex, source: Path) {
        assertTrue("$source contains forbidden coupling matching ${pattern.pattern}", !pattern.containsMatchIn(content))
    }

    private fun writeFixture(moduleRoot: Path, buildScript: String, source: String) {
        moduleRoot.createDirectories()
        moduleRoot.resolve("build.gradle.kts").writeText(buildScript)
        val sourceFile = moduleRoot.resolve("src/main/java/Fixture.kt")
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
        const val APP_NAME = "App Functions Explorer"
        const val EXPLORER_PACKAGE = "io.github.ole.funcexplorer"
        const val SMOKE_PROVIDER_PACKAGE = "io.github.ole.funcexplorer.smokeprovider"

        val PROJECT_DEPENDENCY = Regex("""project\s*\(\s*["']:?(?:app|explorer|explorer-smoke-provider)["']\s*\)""")
        val TODO_PACKAGE = Regex("""\bio\.github\.ole\.todo(?:\.|\b)""")
        val TODO_IDENTIFIER = Regex("""\bTodo[A-Za-z0-9_]*\b""")
        val PACKAGE_DECLARATION = Regex("""(?m)^\s*package\s+([A-Za-z0-9_.]+)\s*$""")
    }
}
