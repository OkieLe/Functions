package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.internal.PackageEvidence
import io.github.ole.agentsdk.android.internal.PlatformGateway
import io.github.ole.agentsdk.android.internal.RawFunction
import io.github.ole.agentsdk.android.internal.productionClientFor
import io.github.ole.agentsdk.api.DiscoveryResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidDiscoveryClientTest {
    @Test fun factoryReturnsPortableClient() {
        val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext())
        assertEquals("io.github.ole.agentsdk.android.internal.AndroidDiscoveryClient", client::class.qualifiedName)
    }

    @Test fun invalidPackageNeverCallsGateway() = runTest {
        val gateway = FakeGateway()
        val result = productionClientFor(gateway).discover("not a package")
        assertEquals(DiscoveryResult.InvalidPackage::class, result::class)
        assertEquals(0, gateway.searchCalls)
    }

    @Test fun evidenceMapsClosedOutcomesAndOnlyPresentMayBeEmpty() = runTest {
        val absent = productionClientFor(FakeGateway(evidence = PackageEvidence.ConfirmedAbsent)).discover("com.example.target")
        val restricted = productionClientFor(FakeGateway(evidence = PackageEvidence.ConfirmedVisibilityRestricted)).discover("com.example.target")
        val ambiguous = productionClientFor(FakeGateway(evidence = PackageEvidence.AmbiguousUnavailable)).discover("com.example.target")
        val empty = productionClientFor(FakeGateway(evidence = PackageEvidence.ConfirmedPresent)).discover("com.example.target")
        assertEquals(DiscoveryResult.PackageNotFound::class, absent::class)
        assertEquals(DiscoveryResult.VisibilityRestricted::class, restricted::class)
        assertEquals(DiscoveryResult.PackageUnavailable::class, ambiguous::class)
        assertEquals(DiscoveryResult.Success::class, empty::class)
    }

    @Test(expected = CancellationException::class)
    fun cancellationEscapes() = runTest {
        productionClientFor(FakeGateway(searchError = CancellationException())).discover("com.example.target")
    }

    private class FakeGateway(
        private val evidence: PackageEvidence = PackageEvidence.ConfirmedPresent,
        private val searchError: Throwable? = null,
    ) : PlatformGateway {
        var searchCalls = 0
        override fun discoverySupport() = true
        override fun packageEvidence(packageName: String) = evidence
        override suspend fun searchPackage(packageName: String): List<RawFunction> {
            searchCalls++
            searchError?.let { throw it }
            return listOf(RawFunction("foreign.package", "foreign"))
        }
        override suspend fun platformScopes(packageName: String) = emptyList<io.github.ole.agentsdk.android.internal.PlatformScope>()
        override val apiLevel: Int = 36
    }
}
