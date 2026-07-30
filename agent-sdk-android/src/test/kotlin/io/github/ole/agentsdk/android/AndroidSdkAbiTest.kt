package io.github.ole.agentsdk.android

import java.io.ByteArrayOutputStream
import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.zip.ZipFile
import java.util.spi.ToolProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifies JVM flags from the shipped AAR, not Kotlin source visibility metadata. */
class AndroidSdkAbiTest {
    @Test fun releaseAarKeepsAllRawInvocationTransportInsideFactoryNestmates() {
        val classesJar = extractReleaseClassesJar()
        try {
            val rawTransportOwners = classesJarClasses(classesJar).filter { className ->
                val evidence = javap(classesJar, className)
                listOf(
                    "AppFunctionMetadata", "AppFunctionData", "AppFunctionDataTypeMetadata",
                    "ExecuteAppFunctionRequest", "ExecuteAppFunctionResponse", "GenericDocument",
                    "CancellationSignal", "OutcomeReceiver", "Executor", "ExactRecheck",
                ).any(evidence::contains)
            }
            assertTrue("Expected current release AAR to contain invocation transport evidence", rawTransportOwners.isNotEmpty())
            assertTrue(
                "Raw transport must be absent or live only in Java-private AppFunctionSdk nestmates: $rawTransportOwners",
                rawTransportOwners.all { it.startsWith("io.github.ole.agentsdk.android.AppFunctionSdk${'$'}") },
            )
        } finally {
            Files.walk(classesJar.parent).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    @Test fun releaseAarMakesFactoryTheOnlyProductionConstructionRoute() {
        val classesJar = extractReleaseClassesJar()
        try {
            val client = javap(classesJar, "io.github.ole.agentsdk.android.AppFunctionSdk${'$'}AndroidDiscoveryClient")
            val capability = javap(classesJar, "io.github.ole.agentsdk.android.AppFunctionSdk${'$'}ConstructionCapability")
            val factory = javap(classesJar, "io.github.ole.agentsdk.android.AppFunctionSdk")

            assertNonPublicClass(client, "AndroidDiscoveryClient")
            assertPrivateConstructor(client, "AndroidDiscoveryClient")
            assertNonPublicClass(capability, "ConstructionCapability")
            assertPrivateConstructor(capability, "ConstructionCapability")
            assertTrue("The factory must be the only public client route\n$factory", factory.contains("public static io.github.ole.agentsdk.api.AppFunctionClient create(android.content.Context);"))
            assertFalse("The factory must not publish a gateway or raw transport seam\n$factory", factory.contains("PlatformGateway") || factory.contains("RawFunction") || factory.contains("AndroidPlatformGateway"))
            assertTrue("Factory bytecode must create the opaque capability and client\n$factory", factory.contains("ConstructionCapability") && factory.contains("AndroidDiscoveryClient"))

            classesJarClasses(classesJar).filter { it.startsWith("io.github.ole.agentsdk.android.AppFunctionSdk${'$'}") }.forEach { className ->
                val evidence = javap(classesJar, className)
                assertFalse("Release AAR must not retain the gateway injection contract: $className", className.endsWith("PlatformGateway"))
                if (className.contains("AndroidDiscoveryClient") || className.contains("ConstructionCapability")) {
                    assertFalse("No public/protected member may expose production authority: $className\n$evidence", evidence.lineSequence().any { line ->
                        (line.trimStart().startsWith("public ") || line.trimStart().startsWith("protected ")) &&
                            (line.contains("AndroidDiscoveryClient") || line.contains("ConstructionCapability"))
                    })
                }
            }
        } finally {
            Files.walk(classesJar.parent).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    @Test fun releaseAarDoesNotExposeAndroidResultTransportDecoder() {
        val classesJar = extractReleaseClassesJar()
        try {
            val className = "io.github.ole.agentsdk.android.internal.AndroidResultDecoder"
            val evidence = javap(classesJar, className)
            assertFalse("AndroidX/AppSearch transport decoder must not be public API\n$evidence", evidence.lineSequence().first().contains("public class") || evidence.lineSequence().first().contains("public interface"))
        } finally {
            Files.walk(classesJar.parent).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    private fun assertNonPublicClass(evidence: String, name: String) {
        val flags = evidence.lineSequence().first { it.trimStart().startsWith("flags:") }
        assertFalse("$name must not have public/protected class access\n$evidence", flags.contains("ACC_PUBLIC") || flags.contains("ACC_PROTECTED"))
    }

    private fun assertPrivateConstructor(evidence: String, name: String) {
        val lines = evidence.lineSequence().toList()
        val constructor = lines.indexOfFirst { line ->
            val trimmed = line.trimStart()
            trimmed.startsWith("private ") && trimmed.contains("$name(")
        }
        assertTrue("$name must retain an explicit JVM-private constructor\n$evidence", constructor >= 0)
        assertTrue("$name constructor must be ACC_PRIVATE\n$evidence", lines.drop(constructor).take(12).any { it.trimStart().startsWith("flags:") && it.contains("ACC_PRIVATE") })
    }

    private fun classesJarClasses(classesJar: Path): List<String> = ZipFile(classesJar.toFile()).use { archive ->
        archive.entries().asSequence().filter { !it.isDirectory && it.name.endsWith(".class") }
            .map { it.name.removeSuffix(".class").replace('/', '.') }.sorted().toList()
    }

    private fun extractReleaseClassesJar(): Path {
        val aar = Path.of("build", "outputs", "aar", "agent-sdk-android-release.aar")
        check(Files.exists(aar)) { "Release AAR must be assembled before ABI inspection: $aar" }
        val directory = Files.createTempDirectory("agent-sdk-release-abi")
        val classesJar = directory.resolve("classes.jar")
        ZipFile(aar.toFile()).use { archive -> archive.getInputStream(archive.getEntry("classes.jar")).use { Files.copy(it, classesJar) } }
        return classesJar
    }

    private fun javap(classesJar: Path, className: String): String {
        val output = ByteArrayOutputStream()
        val exitCode = ToolProvider.findFirst("javap").orElseThrow().run(PrintWriter(output, true), PrintWriter(output, true), "-p", "-v", "-c", "-classpath", classesJar.toString(), className)
        check(exitCode == 0) { "javap failed for $className" }
        return output.toString(Charsets.UTF_8)
    }
}
