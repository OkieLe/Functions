package io.github.ole.agentsdk.android

import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.zip.ZipFile
import javax.tools.ToolProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A hostile Java caller may claim the SDK package; its access is governed by AAR class flags. */
class PackageSpoofAdversaryTest {
    @Test fun exactPackageAdversariesCannotConstructOrInjectProductionAuthority() {
        val classesJar = extractReleaseClassesJar()
        try {
            listOf(
                "client constructor" to "new AppFunctionSdk.AndroidDiscoveryClient(null, null);",
                "capability constructor" to "new AppFunctionSdk.ConstructionCapability();",
                "client type handle" to "Class<?> type = AppFunctionSdk.AndroidDiscoveryClient.class;",
                "legacy gateway injection" to "AppFunctionSdk.PlatformGateway gateway = null;",
                "legacy raw DTO" to "new AppFunctionSdk.RawFunction(\"p\", \"f\", true, null);",
                "raw discovery handoff" to "AndroidDiscoverySupport.INSTANCE.takeRawMetadata(null);",
                "raw recheck carrier" to "AndroidDiscoverySupport.INSTANCE.recheckExact(null, null, null);",
                "metadata normalizer" to "new io.github.ole.agentsdk.android.internal.AndroidMetadataNormalizer().normalize(null, null);",
                "encoder request route" to "io.github.ole.agentsdk.android.internal.AndroidArgumentEncoder.INSTANCE.encode(null, null);",
                "result decoder route" to "io.github.ole.agentsdk.android.internal.AndroidResultDecoder.INSTANCE.decodeRaw(null, null);",
                "invocation bridge" to "io.github.ole.agentsdk.android.internal.AndroidInvocationBridge.INSTANCE.invoke(null, null, null, null, null, null);",
                "invocation coordinator" to "AndroidInvocationCoordinator.INSTANCE.invoke(null, null, null, null, null);",
            ).forEach { (route, body) ->
                val result = compile(classesJar, "Adversary${route.filter(Char::isLetter).replaceFirstChar(Char::uppercase)}", body)
                assertFalse("$route must be rejected by AAR access checks:\n${result.diagnostics}", result.succeeded)
            }
        } finally {
            Files.walk(classesJar.parent).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    @Test fun documentedFactoryControlStillCompilesAgainstReleaseAar() {
        val classesJar = extractReleaseClassesJar()
        try {
            val result = compile(classesJar, "AllowedHost", "io.github.ole.agentsdk.api.AppFunctionClient client = AppFunctionSdk.create((android.content.Context) null);")
            assertTrue("Factory control must remain usable:\n${result.diagnostics}", result.succeeded)
        } finally {
            Files.walk(classesJar.parent).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    private data class Compilation(val succeeded: Boolean, val diagnostics: String)

    private fun compile(classesJar: Path, className: String, body: String): Compilation {
        val root = Files.createTempDirectory("package-spoof")
        try {
            val source = root.resolve("io/github/ole/agentsdk/android/$className.java")
            Files.createDirectories(source.parent)
            Files.writeString(source, "package io.github.ole.agentsdk.android; public final class $className { void attack() { $body } }")
            val diagnostics = StringBuilder()
            val compiler = ToolProvider.getSystemJavaCompiler()
            val classpath = listOf(classesJar.toString(), System.getProperty("java.class.path")).joinToString(System.getProperty("path.separator"))
            val succeeded = compiler.getTask(PrintWriter(System.err), null, { diagnostics.appendLine(it) }, listOf("-classpath", classpath, "-d", root.resolve("out").toString()), null, compiler.getStandardFileManager(null, null, null).getJavaFileObjects(source.toFile())).call()
            return Compilation(succeeded, diagnostics.toString())
        } finally {
            Files.walk(root).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    private fun extractReleaseClassesJar(): Path {
        val directory = Files.createTempDirectory("agent-sdk-release-adversary")
        val classesJar = directory.resolve("classes.jar")
        ZipFile(Path.of("build", "outputs", "aar", "agent-sdk-android-release.aar").toFile()).use { archive ->
            archive.getInputStream(archive.getEntry("classes.jar")).use { Files.copy(it, classesJar) }
        }
        return classesJar
    }
}
