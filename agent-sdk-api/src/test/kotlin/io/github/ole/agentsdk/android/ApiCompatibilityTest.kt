package io.github.ole.agentsdk.android

import android.content.Context
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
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
            "CancellationSignal", "OutcomeReceiver", "AndroidTestDiscovery", "AndroidAuthorityRegistry",
            "AndroidDiscoveryAuthority", "IssuedSelection", "AndroidInvocationDependencies", "DiagnosticStore", "Executor", "CoroutineDispatcher", "Clock",
        )
        assertTrue("Documented factory types leaked an unsupported authority: $signatures", forbidden.none { forbiddenType ->
            signatures.any { signature -> signature.contains(forbiddenType) }
        })
    }

    @Test fun helpersAndReflectionDriversRemainUndocumentedImplementationDetails() {
        val moduleRoot = Path.of("").toAbsolutePath()
        val production = Files.readString(moduleRoot.resolve("src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt"))
        val authorityRegistry = moduleRoot.resolve("src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidAuthorityRegistry.kt")
        val discoveryAuthority = moduleRoot.resolve("src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoveryAuthority.kt")
        val coordinator = moduleRoot.resolve("src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationCoordinator.kt")
        val bridge = moduleRoot.resolve("src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt")
        val testDriver = moduleRoot.resolve("src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt")
        val publicDocs = listOf(
            moduleRoot.parent.resolve("agent-sdk-api/api/agent-sdk-api.api"),
            moduleRoot.parent.resolve("docs/sdk-release-evidence.md"),
            moduleRoot.parent.resolve("docs/agent-sdk-explorer-adoption.md"),
        ).joinToString("\n") { Files.readString(it) }

        assertFalse("Retired v2.3 migration guidance must not remain", Files.exists(moduleRoot.parent.resolve("docs/sdk-v2.3-migration.md")))
        assertTrue("Authority registry must be owned by Android internal production source", Files.isRegularFile(authorityRegistry))
        assertTrue("Discovery authority must be owned by Android internal production source", Files.isRegularFile(discoveryAuthority))
        assertTrue("Coordinator must be owned by Android internal production source", Files.isRegularFile(coordinator))
        assertTrue("Bridge must be owned by Android internal production source", Files.isRegularFile(bridge))
        assertTrue(Files.readString(authorityRegistry).contains("internal data class IssuedSelection"))
        assertTrue(Files.readString(authorityRegistry).contains("IdentityHashMap"))
        assertTrue(Files.readString(discoveryAuthority).contains("AndroidAuthorityRegistry"))
        assertFalse("Authority helpers must not remain in the public facade", production.contains("private class CapabilityRegistry"))
        assertTrue(coordinator.let(Files::readString).contains("AtomicBoolean"))
        assertTrue(bridge.let(Files::readString).contains("executeAppFunction"))
        assertTrue("Reflection driver must stay in test source", Files.isRegularFile(testDriver))
        assertFalse(
            "Test controls must never be compiled into production source",
            Files.walk(moduleRoot.resolve("src/main/kotlin")).use { paths ->
                paths.anyMatch { path -> path.fileName.toString() == "TestInvocationPlatform.kt" }
            },
        )
        listOf("IssuedSelection", "AndroidAuthorityRegistry", "AndroidDiscoveryAuthority", "AndroidTestDiscovery", "AndroidInvocationDependencies", "TestInvocationPlatform")
            .forEach { helper -> assertFalse("Unsupported helper leaked into public SDK docs/API: $helper", publicDocs.contains(helper)) }
    }

    @Test fun checkedAbiBaselineLeavesOnlyTheClientInTheRootPackage() {
        val baseline = Files.readString(
            Path.of("").toAbsolutePath().parent.resolve("agent-sdk-api/api/agent-sdk-api.api"),
        )
        val rootTypes = Regex(
            "(?m)^public (?:abstract |final )?(?:interface |class )io/github/ole/agentsdk/api/([A-Za-z_][A-Za-z0-9_]*)(?:\\$|\\s)",
        ).findAll(baseline).map { it.groupValues[1] }.toSet()

        assertEquals(setOf("AppFunctionSdkClient"), rootTypes)
        listOf("discovery/DiscoveryOutcome", "selection/SelectionOutcome", "preparation/PreparationOutcome", "invocation/InvocationOutcome", "diagnostics/DiagnosticsConfiguration", "model/CallableMetadata", "model/PortableValue", "model/CanonicalFingerprint")
            .forEach { relocated -> assertTrue("ABI baseline is missing $relocated", baseline.contains("io/github/ole/agentsdk/api/$relocated")) }
        listOf("contract/", "schema/", "value/")
            .forEach { retired -> assertFalse("ABI baseline retains retired owner $retired", baseline.contains("io/github/ole/agentsdk/api/$retired")) }
    }
}
