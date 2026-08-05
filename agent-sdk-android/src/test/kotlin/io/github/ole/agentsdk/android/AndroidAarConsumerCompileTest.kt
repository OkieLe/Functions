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
import org.junit.Assert.fail
import org.junit.Test

/**
 * Compiles an ordinary Java consumer against the staged release artifact, never against this
 * module's main or test output. Kotlin `internal` alone is not an artifact boundary guarantee.
 */
class AndroidAarConsumerCompileTest {
    @Test fun sourceInventoryRecognizesNestedInternalFunctionalInterface() {
        assertTrue(
            declaredPrivateSourceTypes().contains(
                "io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge\$TerminalObserver",
            ),
        )
    }

    @Test fun sourceInventoryRecognizesRealPrivateEnumAndCompanions() {
        val discovered = declaredPrivateSourceTypes()

        assertTrue(
            "The private PackageEvidence enum must receive its nested JVM binary name",
            "io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupport\$PackageEvidence" in discovered,
        )
        assertTrue(
            "An unnamed private companion must use Kotlin's Companion binary segment",
            "io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistry\$Companion" in discovered,
        )
        assertTrue(
            "An unnamed private companion must use Kotlin's Companion binary segment",
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController\$Companion" in discovered,
        )
    }

    @Test fun kotlinDeclarationReaderRecognizesSupportedAnnotatedMultilineOwners() {
        val discovered = sourcePrivateTypes(fixtureSource("supported.kt", """
            package fixture

            @Deprecated("class-like words in this string: private class Ignored")
            private
            data
            class Root {
                /* private object IgnoredComment {} */
                @Deprecated("annotation with } and private enum class Ignored")
                internal
                enum
                class NestedEnum { One }
                private interface NestedInterface
                private object NestedObject
                private data object NestedDataObject
                private sealed class NestedSealed
                private abstract class NestedAbstract
                private inner class NestedInner
                private value class NestedValue(val value: String)
                private annotation class NestedAnnotation
                private fun interface NestedFunctional { fun invoke() }
                private companion object
                private object NamedCompanion
            }
        """.trimIndent()))

        assertEquals(
            setOf(
                "fixture.Root",
                "fixture.Root\$NestedEnum",
                "fixture.Root\$NestedInterface",
                "fixture.Root\$NestedObject",
                "fixture.Root\$NestedDataObject",
                "fixture.Root\$NestedSealed",
                "fixture.Root\$NestedAbstract",
                "fixture.Root\$NestedInner",
                "fixture.Root\$NestedValue",
                "fixture.Root\$NestedAnnotation",
                "fixture.Root\$NestedFunctional",
                "fixture.Root\$Companion",
                "fixture.Root\$NamedCompanion",
            ),
            discovered,
        )
    }

    @Test fun kotlinDeclarationReaderRejectsLocalObjectExpressionAndUnsupportedPrivateHeaders() {
        assertSourceRejected("local.kt", """
            package fixture
            fun outer() { private class Local }
        """.trimIndent())
        assertSourceRejected("expression.kt", """
            package fixture
            private val value = object { private class InsideExpression }
        """.trimIndent())
        assertSourceRejected("unsupported.kt", """
            package fixture
            private record class Unsupported
        """.trimIndent())
    }

    @Test fun stagedAarAllowsFacadeButDeniesEveryPhasePrivateImplementationType() {
        val workspace = Files.createTempDirectory("agent-sdk-aar-consumer")
        try {
            val classesJar = extractReleaseClassesJar(workspace)
            assertEquals(PRIVATE_TYPE_MANIFEST, declaredPrivateSourceTypes() - PUBLIC_JVM_EXCEPTIONS)
            assertEquals(TEST_SOURCE_CONTROLS, TEST_SOURCE_CONTROLS.filter { it.startsWith("io.github.ole.agentsdk.android.") }.toSet())
            assertPublicRoomException(classesJar)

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
                assertAbsentOrNonPublic(classesJar, privateType)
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

    private fun declaredPrivateSourceTypes(): Set<String> = Files.walk(Path.of("src/main")).use { paths ->
        paths.filter { it.toString().endsWith(".kt") || it.toString().endsWith(".java") }
            .flatMap { source -> sourcePrivateTypes(source).stream() }.toList().toSet()
    }

    /** Derives binary FQCNs, including nested `$` paths, from every Android production source. */
    private fun sourcePrivateTypes(source: Path): Set<String> {
        val packageName = PACKAGE_DECLARATION.find(Files.readString(source))?.groupValues?.get(1)
            ?: error("Missing package declaration: $source")
        val types = linkedSetOf<String>()
        val scopes = ArrayDeque<Scope>()
        var depth = 0
        val declaration = if (source.toString().endsWith(".java")) JAVA_PACKAGE_PRIVATE_TYPE else TYPE_DECLARATION
        Files.readAllLines(source).forEach { line ->
            declaration.find(line)?.let { match ->
                val outer = scopes.joinToString("$") { it.name }
                types += "$packageName.${listOf(outer, match.groupValues[1]).filter(String::isNotEmpty).joinToString("$")}" 
                val nextDepth = depth + braceDelta(line)
                if (nextDepth > depth) scopes.addLast(Scope(match.groupValues[1], nextDepth))
            }
            depth += braceDelta(line)
            while (scopes.lastOrNull()?.depth?.let { depth < it } == true) scopes.removeLast()
        }
        return types
    }

    private fun fixtureSource(name: String, source: String): Path {
        val directory = Files.createTempDirectory("kotlin-declaration-fixture")
        return directory.resolve(name).also { Files.writeString(it, source) }
    }

    private fun assertSourceRejected(name: String, source: String) {
        val failure = try {
            sourcePrivateTypes(fixtureSource(name, source))
            null
        } catch (error: IllegalArgumentException) {
            error
        }
        if (failure == null) fail("Expected $name to be rejected with its source location")
        val message = checkNotNull(failure).message.orEmpty()
        assertTrue("Failure must identify $name: $message", message.contains(name))
        assertTrue("Failure must include header location: $message", message.contains(":"))
    }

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

    private fun deniedConsumerSource(type: String): String = "import $type; class Denied { Class<?> type = $type.class; }"

    private fun assertAbsentOrNonPublic(classesJar: Path, type: String) {
        ZipFile(classesJar.toFile()).use { archive ->
            val entry = archive.getEntry(type.replace('.', '/') + ".class") ?: return
            val bytes = archive.getInputStream(entry).readBytes()
            val accessFlags = ((bytes[8].toInt() and 0xff) shl 8) or (bytes[9].toInt() and 0xff)
            assertFalse(
                "Release AAR exposes private type $type as Java-resolvable public bytecode",
                accessFlags and ACC_PUBLIC == ACC_PUBLIC && accessFlags and ACC_SYNTHETIC != ACC_SYNTHETIC,
            )
        }
    }

    private fun assertPublicRoomException(classesJar: Path) {
        val type = PUBLIC_JVM_EXCEPTIONS.single()
        ZipFile(classesJar.toFile()).use { archive ->
            val entry = checkNotNull(archive.getEntry(type.replace('.', '/') + ".class")) {
                "Room runtime exception must remain in the staged release artifact: $type"
            }
            val bytes = archive.getInputStream(entry).readBytes()
            val accessFlags = ((bytes[8].toInt() and 0xff) shl 8) or (bytes[9].toInt() and 0xff)
            assertTrue("Room database exception must stay JVM-public for generated lookup", accessFlags and ACC_PUBLIC == ACC_PUBLIC)
        }
    }

    private fun braceDelta(line: String): Int = line.count { it == '{' } - line.count { it == '}' }

    private data class Scope(val name: String, val depth: Int)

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
        private val PACKAGE_DECLARATION = Regex("(?m)^package\\s+([\\w.]+)")
        private val TYPE_DECLARATION = Regex("^\\s*(?:internal|private)\\s+(?:data\\s+|sealed\\s+|abstract\\s+)?(?:fun\\s+)?(?:class|interface|object)\\s+(\\w+)")
        private val JAVA_PACKAGE_PRIVATE_TYPE = Regex("^\\s*(?:abstract\\s+)?class\\s+(\\w+)")
        private const val ACC_PUBLIC = 0x0001
        private const val ACC_SYNTHETIC = 0x1000
        /** Room requires generated reflection construction; never add another exception here. */
        private val PUBLIC_JVM_EXCEPTIONS = setOf(
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase",
        )
        // This maintained manifest is checked against all Android production source paths before
        // probing. Test-only controls are a separate unavailable-consumer category.
        private val PRIVATE_TYPE_MANIFEST = """
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationCoordinator
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationDependencies
            io.github.ole.agentsdk.android.internal.invocation.ProductionAndroidInvocationDependencies
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARCapturePlan
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARTerminalObservation
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARTerminalObserver
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARExecutor
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARTerminalScheduler
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARElapsedClock
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARSystemElapsedClock
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARHandlerTerminalScheduler
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARCapturedPayload
            io.github.ole.agentsdk.android.internal.invocation.AndroidArgumentEncoder
            io.github.ole.agentsdk.android.internal.invocation.AndroidArgumentEncoderDOLLARResult
            io.github.ole.agentsdk.android.internal.invocation.AndroidResultDecoder
            io.github.ole.agentsdk.android.internal.invocation.AndroidResultDecoderDOLLARDecoder
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationPlatformBridge
            io.github.ole.agentsdk.android.internal.LegacySelection
            io.github.ole.agentsdk.android.internal.LegacyAndroidClient
            io.github.ole.agentsdk.android.internal.AndroidSdkClientComposition
            io.github.ole.agentsdk.android.internal.AndroidSdkClientCompositionDOLLARAndroidDiscoveryClient
            io.github.ole.agentsdk.android.internal.StagedAndroidClient
            io.github.ole.agentsdk.android.internal.diagnostics.TerminalDiagnostic
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARTestHooks
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARRouteGeneration
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARQueueItem
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARQueueTerminal
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARQueueBarrier
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticEntity
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticDao
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticCursorCodec
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore
            io.github.ole.agentsdk.android.internal.authority.IssuedSelection
            io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistry
            io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistryDOLLARSnapshotWitness
            io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistryDOLLARSelectionWitness
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupport
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupportDOLLARApi37ScopeReader
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupportDOLLARApi37StateReader
            io.github.ole.agentsdk.android.internal.authority.ExactRecheck
            io.github.ole.agentsdk.android.internal.authority.AndroidMetadataNormalizer
            io.github.ole.agentsdk.android.internal.authority.Retained
            io.github.ole.agentsdk.android.internal.authority.OutputBudget
            io.github.ole.agentsdk.android.internal.authority.DiscoveryFailureMapper
            io.github.ole.agentsdk.android.internal.authority.AndroidTestDiscovery
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoveryAuthority
        """.trimIndent().replace("DOLLAR", "$").lines().toSet()
        private val TEST_SOURCE_CONTROLS = setOf("io.github.ole.agentsdk.android.TestInvocationPlatform")
    }
}
