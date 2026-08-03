package io.github.ole.agentsdk.android

import java.io.ByteArrayOutputStream
import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.zip.ZipFile
import java.util.spi.ToolProvider
import org.junit.Assert.assertTrue
import org.junit.Test

/** Inspects a normally assembled release AAR without treating implementation visibility as authority. */
class AndroidSdkAbiTest {
    @Test fun releaseAarContainsTheSupportedPortableFactory() {
        val classesJar = extractReleaseClassesJar()
        try {
            val factory = javap(classesJar, "io.github.ole.agentsdk.android.AppFunctionSdk")
            assertTrue(
                "The Kotlin factory must retain the supported Java-callable contract\\n$factory",
                factory.contains("public static final io.github.ole.agentsdk.api.AppFunctionSdkClient create(android.content.Context);"),
            )
            assertTrue(
                "The configured factory must be Java-callable without changing create(Context)\\n$factory",
                factory.contains("public static final io.github.ole.agentsdk.api.AppFunctionSdkClient create(android.content.Context, io.github.ole.agentsdk.api.DiagnosticsConfiguration);"),
            )
            assertTrue(
                "Both supported factories must retain the portable client return type\\n$factory",
                factory.contains("io.github.ole.agentsdk.api.AppFunctionSdkClient create"),
            )
        } finally {
            deleteTemporaryExtraction(classesJar)
        }
    }

    @Test fun releaseAarExportsNoInvocationControlSeams() {
        val classesJar = extractReleaseClassesJar()
        try {
            val forbidden = listOf(
                "AppFunctionMetadata", "IssuedSelection", "AndroidInvocationTestDiscovery",
                "AndroidInvocationDependencies", "CancellationSignal", "OutcomeReceiver",
                "TerminalScheduler", "ElapsedClock", "Executor", "CoroutineDispatcher",
                "CapturePlan", "TerminalObserver",
            )
            val archiveClasses = releaseClassNames(classesJar)
            assertTrue("Release AAR must contain classes.jar entries", archiveClasses.isNotEmpty())
            val leaks = archiveClasses
                // R8 repackages implementation classes. Only retained package names form the
                // consumer-callable ABI; the kept facade below is asserted positively.
                .filter { it.startsWith("io.github.ole.agentsdk.") }
                .flatMap { className ->
                javap(classesJar, className).lineSequence()
                    .filter { it.trim().startsWith("public ") || it.trim().startsWith("protected ") }
                    .filter { declaration -> forbidden.any(declaration::contains) }
                    .map { declaration -> "$className: ${declaration.trim()}" }
                    .toList()
                }
            assertTrue(
                "Release AAR exports invocation-control declarations:\n${leaks.joinToString("\n")}",
                leaks.isEmpty(),
            )
        } finally {
            deleteTemporaryExtraction(classesJar)
        }
    }

    @Test fun releaseAarIsReadOnlyBuildOutput() {
        val aar = Path.of("build", "outputs", "aar", "agent-sdk-android-release.aar")
        assertTrue("Release AAR must be assembled before inspection: $aar", Files.exists(aar))
        val classesJar = extractReleaseClassesJar()
        try {
            assertTrue("Read-only temporary extraction must contain classes.jar", Files.size(classesJar) > 0)
        } finally {
            deleteTemporaryExtraction(classesJar)
        }
    }

    private fun extractReleaseClassesJar(): Path {
        val aar = Path.of("build", "outputs", "aar", "agent-sdk-android-release.aar")
        check(Files.exists(aar)) { "Release AAR must be assembled before ABI inspection: $aar" }
        val directory = Files.createTempDirectory("agent-sdk-release-abi")
        val classesJar = directory.resolve("classes.jar")
        ZipFile(aar.toFile()).use { archive ->
            archive.getInputStream(archive.getEntry("classes.jar")).use { Files.copy(it, classesJar) }
        }
        return classesJar
    }

    private fun deleteTemporaryExtraction(classesJar: Path) {
        Files.walk(classesJar.parent).use { paths ->
            paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
        }
    }

    private fun releaseClassNames(classesJar: Path): List<String> = ZipFile(classesJar.toFile()).use { archive ->
        archive.entries().asSequence()
            .map { it.name }
            .filter { it.endsWith(".class") && !it.endsWith("module-info.class") }
            .map { it.removeSuffix(".class").replace('/', '.') }
            .sorted()
            .toList()
    }

    private fun javap(classesJar: Path, className: String): String {
        val output = ByteArrayOutputStream()
        val exitCode = ToolProvider.findFirst("javap").orElseThrow().run(
            PrintWriter(output, true), PrintWriter(output, true), "-p", "-classpath", classesJar.toString(), className,
        )
        check(exitCode == 0) { "javap failed for $className" }
        return output.toString(Charsets.UTF_8)
    }
}
