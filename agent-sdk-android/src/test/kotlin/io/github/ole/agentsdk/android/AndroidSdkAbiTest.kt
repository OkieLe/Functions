package io.github.ole.agentsdk.android

import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.zip.ZipFile
import java.util.spi.ToolProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidSdkAbiTest {
    @Test fun releaseAarHasNoClientMintingOrGatewayInjectionCapabilityBeyondFactory() {
        val classesJar = extractReleaseClassesJar()
        try {
            val classes = classesJarClasses(classesJar)
            val factory = javap(classesJar, "io.github.ole.agentsdk.android.AppFunctionSdk")
            assertTrue(factory.contains("create(android.content.Context)"))

            classes.forEach { className ->
                val abi = javap(classesJar, className)
                assertFalse("Released implementation must not retain an internal client/gateway class: $className", className.contains(".internal.AndroidDiscoveryClient") || className.contains(".internal.AndroidPlatformGateway") || className.contains(".internal.PlatformGateway"))
                assertFalse("Top-level or synthetic Kotlin wiring must not mint a client: $className", className.endsWith("Kt"))
                if (className != "io.github.ole.agentsdk.android.AppFunctionSdk" && !className.startsWith("io.github.ole.agentsdk.android.AppFunctionSdk\$")) {
                    assertFalse("Only AppFunctionSdk may expose the production client: $className", abi.lineSequence().any { it.contains("AppFunctionClient") })
                }
            }
            val clientImplementation = "io.github.ole.agentsdk.android.AppFunctionSdk\$AndroidDiscoveryClient"
            val clientAbi = javap(classesJar, clientImplementation)
            assertFalse("The ABI guard must reject the inverted expectation that a client constructor is a permitted seam", clientAbi.lineSequence().any { it.contains("$clientImplementation(") && it.contains("PlatformGateway") })
            assertTrue(javapVerbose(classesJar, "io.github.ole.agentsdk.android.AppFunctionSdk").contains("private static") && javapVerbose(classesJar, "io.github.ole.agentsdk.android.AppFunctionSdk").contains("AndroidDiscoveryClient"))
            assertEquals(1, classes.count { javap(classesJar, it).contains("io.github.ole.agentsdk.api.AppFunctionClient create(android.content.Context)") })
        } finally {
            Files.walk(classesJar.parent).use { paths ->
                paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
            }
        }
    }

    private fun classesJarClasses(classesJar: Path): List<String> = ZipFile(classesJar.toFile()).use { archive ->
        archive.entries().asSequence()
            .filter { !it.isDirectory && it.name.endsWith(".class") }
            .map { it.name.removeSuffix(".class").replace('/', '.') }
            .toList()
    }

    private fun extractReleaseClassesJar(): Path {
        val aar = Path.of("build", "outputs", "aar", "agent-sdk-android-release.aar")
        check(Files.exists(aar)) { "Release AAR must be assembled before ABI inspection: $aar" }
        val directory = Files.createTempDirectory("agent-sdk-release-abi")
        val classesJar = directory.resolve("classes.jar")
        ZipFile(aar.toFile()).use { archive ->
            archive.getInputStream(archive.getEntry("classes.jar")).use { input -> Files.copy(input, classesJar) }
        }
        return classesJar
    }

    private fun javap(classesJar: Path, className: String): String {
        val output = ByteArrayOutputStream()
        val exitCode = ToolProvider.findFirst("javap").orElseThrow().run(
            java.io.PrintWriter(output, true),
            java.io.PrintWriter(output, true),
            *listOf("-p", "-classpath", classesJar.toString(), className).toTypedArray(),
        )
        check(exitCode == 0) { "javap failed for $className" }
        return output.toString(Charsets.UTF_8)
    }

    private fun javapVerbose(classesJar: Path, className: String): String {
        val output = ByteArrayOutputStream()
        val exitCode = ToolProvider.findFirst("javap").orElseThrow().run(
            java.io.PrintWriter(output, true), java.io.PrintWriter(output, true),
            *listOf("-v", "-p", "-classpath", classesJar.toString(), className).toTypedArray(),
        )
        check(exitCode == 0) { "javap failed for $className" }
        return output.toString(Charsets.UTF_8)
    }
}
