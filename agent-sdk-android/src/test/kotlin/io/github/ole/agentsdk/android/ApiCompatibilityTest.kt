package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.android.internal.AndroidDiscoveryClient
import io.github.ole.agentsdk.android.internal.PackageEvidence
import io.github.ole.agentsdk.android.internal.PlatformGateway
import io.github.ole.agentsdk.android.internal.PlatformScope
import io.github.ole.agentsdk.android.internal.RawFunction
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.RejectionCategory
import io.github.ole.agentsdk.api.SelectionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiCompatibilityTest {
    @Test fun api37ScopeIsAuthoritativeAndUnsupportedScopesRemainVisible() = runTest {
        val client = AndroidDiscoveryClient(FakeGateway(37, listOf(
            PlatformScope("com.example.target", "activity", FunctionScope.ACTIVITY),
            PlatformScope("com.example.target", "global", FunctionScope.GLOBAL),
        ), listOf(RawFunction("com.example.target", "activity"), RawFunction("com.example.target", "global"))))
        val result = client.discover("com.example.target") as DiscoveryResult.Success
        assertEquals(FunctionScope.ACTIVITY, result.snapshot.functions.first { it.functionId == "activity" }.scope)
        val activity = result.snapshot.functions.first { it.functionId == "activity" }
        assertTrue(client.select(result, activity) is SelectionResult.UnsupportedScope)
    }

    @Test fun api36DoesNotReadPlatformScopeAndTreatsServiceFunctionsAsGlobal() = runTest {
        val gateway = FakeGateway(36)
        val client = AndroidDiscoveryClient(gateway)
        val result = client.discover("com.example.target") as DiscoveryResult.Success
        val descriptor = result.snapshot.functions.single()
        assertEquals(FunctionScope.GLOBAL, descriptor.scope)
        assertEquals(0, gateway.scopeCalls)
        assertTrue(client.select(result, descriptor) is SelectionResult.Selected)
    }

    @Test fun selectionRequiresThisClientsExactDiscoveryWitnessAndContract() = runTest {
        val client = AndroidDiscoveryClient(FakeGateway())
        val result = client.discover("com.example.target") as DiscoveryResult.Success
        val descriptor = result.snapshot.functions.single()

        assertTrue(client.select(result, descriptor) is SelectionResult.Selected)
        assertTrue(client.select(result.copy(snapshot = result.snapshot.copy(packageName = "com.example.other")), descriptor) is SelectionResult.ProvenanceUnavailable)
        assertTrue(client.select(result.copy(snapshot = result.snapshot.copy(functions = listOf(descriptor.copy(enabledAtDiscovery = false)))), descriptor) is SelectionResult.ProvenanceUnavailable)
        assertTrue(AndroidDiscoveryClient(FakeGateway()).select(result, descriptor) is SelectionResult.ProvenanceUnavailable)
    }

    @Test fun duplicateIdentityBecomesRejectionWhileValidFunctionRemains() = runTest {
        val result = AndroidDiscoveryClient(FakeGateway(36, raw = listOf(
            RawFunction("com.example.target", "same"), RawFunction("com.example.target", "same"),
            RawFunction("com.example.target", "valid"),
        ))).discover("com.example.target") as DiscoveryResult.Success
        assertEquals(listOf("valid"), result.snapshot.functions.map { it.functionId })
        assertEquals(RejectionCategory.DUPLICATE_IDENTITY, result.snapshot.rejectedFunctions.single().category)
    }

    @Test fun api37PlatformOnlyIdentityIsRetainedAsPlatformMismatch() = runTest {
        val result = AndroidDiscoveryClient(FakeGateway(37,
            suppliedScopes = listOf(
                PlatformScope("com.example.target", "matched", FunctionScope.GLOBAL),
                PlatformScope("com.example.target", "platformOnly", FunctionScope.ACTIVITY),
            ),
            raw = listOf(RawFunction("com.example.target", "matched")),
        )).discover("com.example.target") as DiscoveryResult.Success

        assertEquals(listOf("matched"), result.snapshot.functions.map { it.functionId })
        val rejection = result.snapshot.rejectedFunctions.single()
        assertEquals("platformOnly", rejection.identity!!.functionId)
        assertEquals(RejectionCategory.PLATFORM_MISMATCH, rejection.category)
    }

    private class FakeGateway(
        override val apiLevel: Int = 36,
        private val suppliedScopes: List<PlatformScope> = emptyList(),
        private val raw: List<RawFunction> = listOf(RawFunction("com.example.target", "global")),
    ) : PlatformGateway {
        var scopeCalls = 0
        override fun discoverySupport() = true
        override fun packageEvidence(packageName: String) = PackageEvidence.ConfirmedPresent
        override suspend fun searchPackage(packageName: String) = raw
        override suspend fun platformScopes(packageName: String): List<PlatformScope> { scopeCalls++; return suppliedScopes }
    }
}
