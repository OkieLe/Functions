package io.github.ole.agentsdk.android

import java.io.ByteArrayOutputStream
import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.spi.ToolProvider
import java.util.zip.ZipFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the documented facade only. Kotlin-private helper bytecode may be JVM-visible, but it is
 * unsupported implementation detail rather than a published Android SDK ABI guarantee.
 */
class AndroidSdkAbiTest {
    @Test fun releaseAarRetainsExactlyTheTwoDocumentedFacadeFactories() {
        val classesJar = extractReleaseClassesJar()
        try {
            val factoryDeclarations = javap(classesJar, FACADE).lineSequence()
                .map(String::trim)
                .filter { it.startsWith("public static") && " create(" in it }
                .toList()

            assertEquals(
                "Only the documented AppFunctionSdk factories are a supported release contract",
                setOf(CREATE_CONTEXT, CREATE_CONFIGURED),
                factoryDeclarations.toSet(),
            )
            assertEquals("Each documented factory must occur exactly once", 2, factoryDeclarations.size)
            factoryDeclarations.forEach { declaration ->
                assertTrue(
                    "Supported factories must return the Android-free client contract",
                    declaration.contains("io.github.ole.agentsdk.api.AppFunctionSdkClient"),
                )
            }
        } finally {
            deleteTemporaryExtraction(classesJar)
        }
    }

    @Test fun releaseAarInspectionIsLimitedToTheSupportedFacade() {
        val classesJar = extractReleaseClassesJar()
        try {
            val facade = javap(classesJar, FACADE)
            assertTrue("The checked artifact must contain the documented facade", facade.contains("class $FACADE"))
            // Do not enumerate or allowlist every class in classes.jar: D-18 explicitly leaves
            // Kotlin-private helper bytecode outside the supported ABI contract.
            assertTrue(facade.contains(CREATE_CONTEXT))
            assertTrue(facade.contains(CREATE_CONFIGURED))
        } finally {
            deleteTemporaryExtraction(classesJar)
        }
    }

    private fun extractReleaseClassesJar(): Path {
        val aar = Path.of("build", "outputs", "aar", "agent-sdk-api-release.aar")
        check(Files.exists(aar)) { "Release AAR must be assembled before ABI inspection: $aar" }
        val directory = Files.createTempDirectory("agent-sdk-release-facade")
        val classesJar = directory.resolve("classes.jar")
        ZipFile(aar.toFile()).use { archive ->
            val entry = checkNotNull(archive.getEntry("classes.jar")) {
                "Release AAR must contain classes.jar: $aar"
            }
            archive.getInputStream(entry).use { Files.copy(it, classesJar) }
        }
        return classesJar
    }

    private fun deleteTemporaryExtraction(classesJar: Path) {
        Files.walk(classesJar.parent).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
    }

    private fun javap(classesJar: Path, className: String): String {
        val output = ByteArrayOutputStream()
        val exitCode = ToolProvider.findFirst("javap").orElseThrow().run(
            PrintWriter(output, true), PrintWriter(output, true), "-classpath", classesJar.toString(), className,
        )
        check(exitCode == 0) { "javap failed for $className" }
        return output.toString(Charsets.UTF_8)
    }

    private companion object {
        const val FACADE = "io.github.ole.agentsdk.android.AppFunctionSdk"
        const val CREATE_CONTEXT = "public static final io.github.ole.agentsdk.api.AppFunctionSdkClient create(android.content.Context);"
        const val CREATE_CONFIGURED = "public static final io.github.ole.agentsdk.api.AppFunctionSdkClient create(android.content.Context, io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration);"
    }
}
