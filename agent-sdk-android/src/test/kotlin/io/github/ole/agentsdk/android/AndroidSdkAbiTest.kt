package io.github.ole.agentsdk.android

import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.zip.ZipFile
import java.util.spi.ToolProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidSdkAbiTest {
    @Test fun releaseAarHidesGatewayInjectedMintingFromJava() {
        val classesJar = extractReleaseClassesJar()
        try {
            val factory = javap(classesJar, "io.github.ole.agentsdk.android.AppFunctionSdk")
            assertTrue(factory.contains("create(android.content.Context)"))

            listOf(
                "io.github.ole.agentsdk.android.internal.AndroidDiscoveryClient",
                "io.github.ole.agentsdk.android.internal.AndroidPlatformGateway",
            ).forEach { className ->
                val abi = javap(classesJar, className, publicOnly = true)
                assertFalse("$className must be package-private to external Java callers", abi.lineSequence().first { it.contains(className) }.startsWith("public "))
            }

            val gateway = javap(classesJar, "io.github.ole.agentsdk.android.internal.PlatformGateway")
            assertFalse("The release ABI must not publish a factory that mints AppFunctionClient", gateway.contains("AppFunctionClient"))
            assertTrue(javap(classesJar, "io.github.ole.agentsdk.android.internal.AndroidDiscoveryClientKt").contains("ACC_SYNTHETIC"))
            assertTrue(javap(classesJar, "io.github.ole.agentsdk.android.internal.PlatformGatewayKt").contains("ACC_SYNTHETIC"))
        } finally {
            Files.walk(classesJar.parent).use { paths ->
                paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
            }
        }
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

    private fun javap(classesJar: Path, className: String, publicOnly: Boolean = false): String {
        val output = ByteArrayOutputStream()
        val options = if (publicOnly) listOf("-public") else listOf("-v", "-p")
        val exitCode = ToolProvider.findFirst("javap").orElseThrow().run(
            java.io.PrintWriter(output, true),
            java.io.PrintWriter(output, true),
            *(options + listOf("-classpath", classesJar.toString(), className)).toTypedArray(),
        )
        check(exitCode == 0) { "javap failed for $className" }
        return output.toString(Charsets.UTF_8)
    }
}
