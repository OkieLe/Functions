package io.github.ole.agentsdk.android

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
        val client = TestDiscoveryClient(FakeGateway(37, listOf(
            TestPlatformScope("com.example.target", "activity", FunctionScope.ACTIVITY),
            TestPlatformScope("com.example.target", "global", FunctionScope.GLOBAL),
        ), listOf(TestRawFunction("com.example.target", "activity"), TestRawFunction("com.example.target", "global"))))
        val result = client.discover("com.example.target") as DiscoveryResult.Success
        assertEquals(FunctionScope.ACTIVITY, result.snapshot.functions.first { it.functionId == "activity" }.scope)
        val activity = result.snapshot.functions.first { it.functionId == "activity" }
        assertTrue(client.select(result, activity) is SelectionResult.UnsupportedScope)
    }

    @Test fun api36DoesNotReadPlatformScopeAndTreatsServiceFunctionsAsGlobal() = runTest {
        val gateway = FakeGateway(36)
        val client = TestDiscoveryClient(gateway)
        val result = client.discover("com.example.target") as DiscoveryResult.Success
        val descriptor = result.snapshot.functions.single()
        assertEquals(FunctionScope.GLOBAL, descriptor.scope)
        assertEquals(0, gateway.scopeCalls)
        assertTrue(client.select(result, descriptor) is SelectionResult.Selected)
    }

    @Test fun selectionRequiresThisClientsExactDiscoveryWitnessAndContract() = runTest {
        val client = TestDiscoveryClient(FakeGateway())
        val result = client.discover("com.example.target") as DiscoveryResult.Success
        val descriptor = result.snapshot.functions.single()

        assertTrue(client.select(result, descriptor) is SelectionResult.Selected)
        assertTrue(client.select(result.copy(snapshot = result.snapshot.copy(packageName = "com.example.other")), descriptor) is SelectionResult.ProvenanceUnavailable)
        assertTrue(client.select(result.copy(snapshot = result.snapshot.copy(functions = listOf(descriptor.copy(enabledAtDiscovery = false)))), descriptor) is SelectionResult.ProvenanceUnavailable)
        assertTrue(TestDiscoveryClient(FakeGateway()).select(result, descriptor) is SelectionResult.ProvenanceUnavailable)
    }

    @Test fun duplicateIdentityBecomesRejectionWhileValidFunctionRemains() = runTest {
        val result = TestDiscoveryClient(FakeGateway(36, raw = listOf(
            TestRawFunction("com.example.target", "same"), TestRawFunction("com.example.target", "same"),
            TestRawFunction("com.example.target", "valid"),
        ))).discover("com.example.target") as DiscoveryResult.Success
        assertEquals(listOf("valid"), result.snapshot.functions.map { it.functionId })
        assertEquals(RejectionCategory.DUPLICATE_IDENTITY, result.snapshot.rejectedFunctions.single().category)
    }

    @Test fun api37PlatformOnlyIdentityIsRetainedAsPlatformMismatch() = runTest {
        val result = TestDiscoveryClient(FakeGateway(37,
            suppliedScopes = listOf(
                TestPlatformScope("com.example.target", "matched", FunctionScope.GLOBAL),
                TestPlatformScope("com.example.target", "platformOnly", FunctionScope.ACTIVITY),
            ),
            raw = listOf(TestRawFunction("com.example.target", "matched")),
        )).discover("com.example.target") as DiscoveryResult.Success

        assertEquals(listOf("matched"), result.snapshot.functions.map { it.functionId })
        val rejection = result.snapshot.rejectedFunctions.single()
        assertEquals("platformOnly", rejection.identity!!.functionId)
        assertEquals(RejectionCategory.PLATFORM_MISMATCH, rejection.category)
    }

    private class FakeGateway(
        override val apiLevel: Int = 36,
        private val suppliedScopes: List<TestPlatformScope> = emptyList(),
        private val raw: List<TestRawFunction> = listOf(TestRawFunction("com.example.target", "global")),
    ) : TestGateway {
        var scopeCalls = 0
        override fun discoverySupport() = true
        override fun packageEvidence(packageName: String) = TestPackageEvidence.ConfirmedPresent
        override suspend fun searchPackage(packageName: String) = raw
        override suspend fun platformScopes(packageName: String): List<TestPlatformScope> { scopeCalls++; return suppliedScopes }
    }
}
