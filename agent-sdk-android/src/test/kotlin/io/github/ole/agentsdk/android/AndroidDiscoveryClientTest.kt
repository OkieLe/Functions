package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.AppFunctionClient
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionIdentity
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.RejectedFunction
import io.github.ole.agentsdk.api.RejectionCategory
import io.github.ole.agentsdk.api.SelectionResult
import io.github.ole.agentsdk.api.isValidPackageName
import java.util.IdentityHashMap
import kotlin.Metadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Test-source-only discovery fixture; it is never included in the Android AAR. */
internal enum class TestPackageEvidence { ConfirmedPresent, ConfirmedAbsent, ConfirmedVisibilityRestricted, AmbiguousUnavailable }
internal data class TestRawFunction(val packageName: String, val functionId: String, val enabled: Boolean = true)
internal data class TestPlatformScope(val packageName: String, val functionId: String, val scope: FunctionScope)
internal interface TestGateway {
    val apiLevel: Int
    fun discoverySupport(): Boolean
    fun packageEvidence(packageName: String): TestPackageEvidence
    suspend fun searchPackage(packageName: String): List<TestRawFunction>
    suspend fun platformScopes(packageName: String): List<TestPlatformScope>
}

internal class TestDiscoveryClient(private val gateway: TestGateway) : AppFunctionClient {
    private val discoveries = IdentityHashMap<PackageSnapshot, IdentityHashMap<FunctionDescriptor, Boolean>>()
    override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult {
        val descriptors = discoveries[snapshot.snapshot] ?: return SelectionResult.ProvenanceUnavailable
        if (!descriptors.containsKey(descriptor)) return SelectionResult.ProvenanceUnavailable
        return when {
            !descriptor.enabledAtDiscovery -> SelectionResult.Disabled
            descriptor.scope != FunctionScope.GLOBAL -> SelectionResult.UnsupportedScope(descriptor.scope)
            else -> SelectionResult.Selected(io.github.ole.agentsdk.api.SelectedFunction(descriptor.packageName, descriptor.functionId, descriptor.scope, descriptor.fingerprint))
        }
    }
    override suspend fun discover(packageName: String): DiscoveryResult {
        if (!isValidPackageName(packageName)) return DiscoveryResult.InvalidPackage("Package name is invalid")
        if (!gateway.discoverySupport()) return DiscoveryResult.UnsupportedPlatform("App Functions discovery is unsupported")
        when (gateway.packageEvidence(packageName)) {
            TestPackageEvidence.ConfirmedAbsent -> return DiscoveryResult.PackageNotFound("Package is not installed")
            TestPackageEvidence.ConfirmedVisibilityRestricted -> return DiscoveryResult.VisibilityRestricted("Package visibility is restricted")
            TestPackageEvidence.AmbiguousUnavailable -> return DiscoveryResult.PackageUnavailable("Package availability cannot be determined")
            TestPackageEvidence.ConfirmedPresent -> Unit
        }
        val raw = gateway.searchPackage(packageName).filter { it.packageName == packageName }
        val scopes = if (gateway.apiLevel >= 37) gateway.platformScopes(packageName).filter { it.packageName == packageName } else emptyList()
        val rawGroups = raw.groupBy { it.packageName to it.functionId }
        val scopeGroups = scopes.groupBy { it.packageName to it.functionId }
        val rejected = mutableListOf<RejectedFunction>()
        val identities = if (gateway.apiLevel >= 37) rawGroups.keys.union(scopeGroups.keys) else rawGroups.keys
        val descriptors = identities.sortedWith(compareBy<Pair<String, String>> { it.first }.thenBy { it.second }).mapNotNull { identity ->
            val functions = rawGroups[identity].orEmpty(); val candidates = scopeGroups[identity].orEmpty()
            if (functions.size != 1) {
                rejected += RejectedFunction(FunctionIdentity(identity.first, identity.second), if (functions.isEmpty()) RejectionCategory.PLATFORM_MISMATCH else RejectionCategory.DUPLICATE_IDENTITY, "Platform metadata is inconsistent")
                return@mapNotNull null
            }
            val scope = if (gateway.apiLevel >= 37) {
                if (candidates.size != 1) { rejected += RejectedFunction(FunctionIdentity(identity.first, identity.second), RejectionCategory.PLATFORM_MISMATCH, "Platform scope reconciliation is ambiguous"); return@mapNotNull null }
                candidates.single().scope
            } else FunctionScope.GLOBAL
            val function = functions.single()
            FunctionDescriptor.fromContract(CallableContract(function.packageName, function.functionId, scope, function.enabled, CallableMetadata()))
        }
        val snapshot = PackageSnapshot.create(packageName, descriptors, rejected)
        discoveries[snapshot] = IdentityHashMap<FunctionDescriptor, Boolean>().apply { descriptors.forEach { this[it] = true } }
        return DiscoveryResult.Success(snapshot)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidDiscoveryClientTest {
    @Test fun factoryReturnsStagedPortableClient() {
        val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext())
        assertEquals(AppFunctionSdkClient::class.java, client::class.java.interfaces.single())
    }

    @Test fun factoryKeepsJvmStaticCreateContract() {
        assertEquals(Metadata::class.java, AppFunctionSdk::class.java.getAnnotation(Metadata::class.java)?.annotationClass?.java)
        val create = AppFunctionSdk::class.java.getDeclaredMethod("create", android.content.Context::class.java)
        assertEquals(AppFunctionSdkClient::class.java, create.returnType)
    }

    @Test fun configuredFactoryIsPublicAndStartsWithEmptySafeHistory() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val client = AppFunctionSdk.create(context, DiagnosticsConfiguration())

        assertEquals(20, client.diagnosticHistory().limit)
        assertEquals(emptyList<Any>(), client.diagnosticHistory().records)
        assertEquals(
            AppFunctionSdkClient::class.java,
            AppFunctionSdk::class.java.getDeclaredMethod(
                "create",
                android.content.Context::class.java,
                DiagnosticsConfiguration::class.java,
            ).returnType,
        )
    }

    @Test fun invalidPackageNeverCallsGateway() = runTest {
        val gateway = FakeGateway(); val result = TestDiscoveryClient(gateway).discover("not a package")
        assertEquals(DiscoveryResult.InvalidPackage::class, result::class); assertEquals(0, gateway.searchCalls)
    }

    @Test fun evidenceMapsClosedOutcomesAndOnlyPresentMayBeEmpty() = runTest {
        assertEquals(DiscoveryResult.PackageNotFound::class, TestDiscoveryClient(FakeGateway(TestPackageEvidence.ConfirmedAbsent)).discover("com.example.target")::class)
        assertEquals(DiscoveryResult.VisibilityRestricted::class, TestDiscoveryClient(FakeGateway(TestPackageEvidence.ConfirmedVisibilityRestricted)).discover("com.example.target")::class)
        assertEquals(DiscoveryResult.PackageUnavailable::class, TestDiscoveryClient(FakeGateway(TestPackageEvidence.AmbiguousUnavailable)).discover("com.example.target")::class)
        assertEquals(DiscoveryResult.Success::class, TestDiscoveryClient(FakeGateway(TestPackageEvidence.ConfirmedPresent)).discover("com.example.target")::class)
    }

    @Test(expected = CancellationException::class) fun cancellationEscapes() = runTest {
        TestDiscoveryClient(FakeGateway(searchError = CancellationException())).discover("com.example.target")
    }

    private class FakeGateway(private val evidence: TestPackageEvidence = TestPackageEvidence.ConfirmedPresent, private val searchError: Throwable? = null) : TestGateway {
        var searchCalls = 0; override val apiLevel = 36; override fun discoverySupport() = true; override fun packageEvidence(packageName: String) = evidence
        override suspend fun searchPackage(packageName: String): List<TestRawFunction> { searchCalls++; searchError?.let { throw it }; return listOf(TestRawFunction("foreign.package", "foreign")) }
        override suspend fun platformScopes(packageName: String) = emptyList<TestPlatformScope>()
    }
}
