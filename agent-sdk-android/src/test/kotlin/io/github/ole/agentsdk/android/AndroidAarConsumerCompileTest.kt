package io.github.ole.agentsdk.android

import android.content.Context
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import java.io.ByteArrayOutputStream
import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.spi.ToolProvider
import java.util.zip.ZipFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Compiles an ordinary Java consumer against the staged release artifact, never against this
 * module's main or test output. Kotlin `internal` alone is not an artifact boundary guarantee.
 */
class AndroidAarConsumerCompileTest {
    @Test fun stagedAarAllowsFacadeButDeniesEveryPhasePrivateImplementationType() {
        val workspace = Files.createTempDirectory("agent-sdk-aar-consumer")
        try {
            val classesJar = extractReleaseClassesJar(workspace)
            assertEquals(PRIVATE_SOURCE_TYPES, declaredPrivateSourceTypes())

            val classpath = listOf(
                classesJar,
                codeSource(AppFunctionSdkClient::class.java),
                codeSource(Context::class.java),
            ).joinToString(System.getProperty("path.separator"))

            assertCompiles(
                workspace,
                classpath,
                "FacadeControl",
                """
                    import io.github.ole.agentsdk.android.AppFunctionSdk;
                    import io.github.ole.agentsdk.api.AppFunctionSdkClient;
                    class FacadeControl {
                      AppFunctionSdkClient client(android.content.Context context) {
                        return AppFunctionSdk.create(context);
                      }
                    }
                """.trimIndent(),
                expected = true,
            )

            PRIVATE_TYPE_MANIFEST.forEach { privateType ->
                val output = assertCompiles(
                    workspace,
                    classpath,
                    "Denied${privateType.substringAfterLast('.').replace('$', '_')}",
                    deniedConsumerSource(privateType),
                    expected = false,
                )
                assertTrue("Compiler output must identify denied type $privateType: $output", output.contains(privateType.substringAfterLast('.')))
            }
        } finally {
            Files.walk(workspace).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    private fun declaredPrivateSourceTypes(): Set<String> = PRIVATE_SOURCE_FILES.flatMap { (packageName, source) ->
        TYPE_DECLARATION.findAll(Files.readString(Path.of(source))).map { match -> "$packageName.${match.groupValues[1]}" }.toList()
    }.toSet()

    private fun extractReleaseClassesJar(workspace: Path): Path {
        val aar = Path.of("build", "outputs", "aar", "agent-sdk-android-release.aar")
        check(Files.exists(aar)) { "Release AAR must be assembled before consumer compilation: $aar" }
        val classesJar = workspace.resolve("classes.jar")
        ZipFile(aar.toFile()).use { archive ->
            archive.getInputStream(checkNotNull(archive.getEntry("classes.jar"))).use { Files.copy(it, classesJar) }
        }
        return classesJar
    }

    private fun codeSource(type: Class<*>): Path = Path.of(type.protectionDomain.codeSource.location.toURI())

    private fun deniedConsumerSource(type: String): String = when (type) {
        // Room has to retain its abstract database class by name for generated runtime lookup.
        // An artifact consumer still cannot instantiate it or gain a usable persistence route.
        "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase" ->
            "class Denied { Object value = new $type(); }"
        else -> "class Denied { Class<?> type = $type.class; }"
    }

    private fun assertCompiles(workspace: Path, classpath: String, name: String, source: String, expected: Boolean): String {
        val sourceFile = workspace.resolve("$name.java")
        Files.writeString(sourceFile, source)
        val output = ByteArrayOutputStream()
        val exitCode = ToolProvider.findFirst("javac").orElseThrow().run(
            PrintWriter(output, true), PrintWriter(output, true), "-classpath", classpath, sourceFile.toString(),
        )
        assertEquals("Unexpected compiler result for $name: ${output.toString(Charsets.UTF_8)}", expected, exitCode == 0)
        return output.toString(Charsets.UTF_8)
    }

    private companion object {
        private val TYPE_DECLARATION = Regex("(?m)^(?:internal|private) (?:data |sealed |abstract )?(?:class|interface|object) (\\w+)")
        private val PRIVATE_SOURCE_FILES = listOf(
            "io.github.ole.agentsdk.android.internal.authority" to "src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidAuthorityRegistry.kt",
            "io.github.ole.agentsdk.android.internal.authority" to "src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoveryAuthority.kt",
            "io.github.ole.agentsdk.android.internal.invocation" to "src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationCoordinator.kt",
            "io.github.ole.agentsdk.android.internal.invocation" to "src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt",
            "io.github.ole.agentsdk.android.internal.diagnostics" to "src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt",
            "io.github.ole.agentsdk.android.internal.diagnostics" to "src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticCursorCodec.kt",
            "io.github.ole.agentsdk.android.internal.diagnostics" to "src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticHistoryDatabase.kt",
            "io.github.ole.agentsdk.android.internal.diagnostics" to "src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt",
        )
        private val PRIVATE_SOURCE_TYPES = setOf(
            "io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistry",
            "io.github.ole.agentsdk.android.internal.authority.IssuedSelection",
            "io.github.ole.agentsdk.android.internal.authority.AndroidDiscoveryAuthority",
            "io.github.ole.agentsdk.android.internal.authority.AndroidTestDiscovery",
            "io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationCoordinator",
            "io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationPlatformBridge",
            "io.github.ole.agentsdk.android.internal.diagnostics.TerminalDiagnostic",
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController",
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticCursorCodec",
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticEntity",
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticDao",
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase",
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore",
        )
        // This exact FQCN manifest is the consumer-denial matrix: add every new private
        // extraction here and the source inventory assertion prevents silent omissions.
        private val PRIVATE_TYPE_MANIFEST = PRIVATE_SOURCE_TYPES + "io.github.ole.agentsdk.android.TestInvocationPlatform"
    }
}
