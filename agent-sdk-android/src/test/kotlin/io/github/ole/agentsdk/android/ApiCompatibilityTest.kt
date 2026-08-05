package io.github.ole.agentsdk.android

import android.content.Context
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import java.lang.reflect.Modifier
import java.nio.file.Files
import java.nio.file.Path
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiCompatibilityTest {
    @Test fun documentedFacadeDeclaresExactlyTwoPortableCreateFactories() {
        val createMethods = AppFunctionSdk::class.java.declaredMethods
            .filter { it.name == "create" && Modifier.isPublic(it.modifiers) && Modifier.isStatic(it.modifiers) }
            .sortedBy { it.parameterCount }

        assertEquals(2, createMethods.size)
        assertEquals(listOf(Context::class.java), createMethods[0].parameterTypes.toList())
        assertEquals(listOf(Context::class.java, DiagnosticsConfiguration::class.java), createMethods[1].parameterTypes.toList())
        assertTrue(createMethods.all { it.returnType == AppFunctionSdkClient::class.java })
    }

    @Test fun supportedFactorySignaturesDoNotExposeInvocationAuthorityOrTestControls() {
        val signatures = AppFunctionSdk::class.java.declaredMethods
            .filter { it.name == "create" && Modifier.isPublic(it.modifiers) && Modifier.isStatic(it.modifiers) }
            .flatMap { method -> method.parameterTypes.asList() + method.returnType }
            .map(Class<*>::getName)

        val forbidden = listOf(
            "AppFunctionMetadata", "ExecuteAppFunctionRequest", "ExecuteAppFunctionResponse",
            "CancellationSignal", "OutcomeReceiver", "AndroidInvocationTestDiscovery",
            "AndroidInvocationDependencies", "Executor", "CoroutineDispatcher", "Clock",
        )
        assertTrue("Documented factory types leaked an unsupported authority: $signatures", forbidden.none { forbiddenType ->
            signatures.any { signature -> signature.contains(forbiddenType) }
        })
    }

    @Test fun helpersAndReflectionDriversRemainUndocumentedImplementationDetails() {
        val moduleRoot = Path.of("").toAbsolutePath()
        val production = Files.readString(moduleRoot.resolve("src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt"))
        val testDriver = moduleRoot.resolve("src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt")
        val publicDocs = listOf(
            moduleRoot.parent.resolve("agent-sdk-api/api/agent-sdk-api.api"),
            moduleRoot.parent.resolve("docs/sdk-release-evidence.md"),
            moduleRoot.parent.resolve("docs/agent-sdk-explorer-adoption.md"),
        ).joinToString("\n") { Files.readString(it) }

        assertFalse("Retired v2.3 migration guidance must not remain", Files.exists(moduleRoot.parent.resolve("docs/sdk-v2.3-migration.md")))
        assertTrue(production.contains("private data class IssuedSelection"))
        assertTrue(production.contains("private interface AndroidInvocationDependencies"))
        assertTrue("Reflection driver must stay in test source", Files.isRegularFile(testDriver))
        listOf("IssuedSelection", "AndroidInvocationDependencies", "AndroidInvocationTestDiscovery", "TestInvocationPlatform")
            .forEach { helper -> assertFalse("Unsupported helper leaked into public SDK docs/API: $helper", publicDocs.contains(helper)) }
    }
}
