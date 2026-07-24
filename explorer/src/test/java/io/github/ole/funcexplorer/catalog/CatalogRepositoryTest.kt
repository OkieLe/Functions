package io.github.ole.funcexplorer.catalog

import io.github.ole.funcexplorer.platform.AppFunctionGateway
import io.github.ole.funcexplorer.platform.AndroidIdentityGateway
import io.github.ole.funcexplorer.platform.ApplicationIdentityGateway
import io.github.ole.funcexplorer.platform.CatalogSearchResult
import io.github.ole.funcexplorer.platform.DeviceIdentity
import io.github.ole.funcexplorer.platform.FixtureVisibility
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CatalogRepositoryTest {
    @Test
    fun oneUnfilteredSearchBuildsACompleteDeterministicallyOrderedSnapshot() = runTest {
        val fixture = Fixture(
            searchResult = CatalogSearchResult.Success(
                listOf(
                    function("pkg.b", "function.z", enabled = false),
                    function("pkg.a", "function.z"),
                    function("pkg.c", "function.only"),
                    function("pkg.a", "function.a"),
                ),
            ),
            labels = mapOf(
                "pkg.a" to "Shared",
                "pkg.b" to "Shared",
                "pkg.c" to "Alpha",
            ),
        )

        val result = fixture.repository.load()

        val snapshot = result.success()
        assertEquals(listOf("pkg.c", "pkg.a", "pkg.b"), snapshot.applications.map { it.packageName })
        assertEquals(
            listOf("function.a", "function.z"),
            snapshot.applications[1].functions.map { it.key.functionId },
        )
        assertEquals(
            listOf(
                FunctionKey("pkg.c", "function.only"),
                FunctionKey("pkg.a", "function.a"),
                FunctionKey("pkg.a", "function.z"),
                FunctionKey("pkg.b", "function.z"),
            ),
            snapshot.applications.flatMap { it.functions }.map { it.key },
        )
        assertFalse(snapshot.applications.last().functions.single().metadata.enabled)
        assertEquals(1, fixture.appFunctions.searchCalls)
        assertEquals(
            mapOf("pkg.a" to 1, "pkg.b" to 1, "pkg.c" to 1),
            fixture.identities.lookupCounts,
        )
        assertEquals(listOf("support", "permission", "services", "search"), fixture.calls.take(4))
    }

    @Test
    fun labelLookupFailureFallsBackToAuthoritativePackageName() = runTest {
        val fixture = Fixture(
            searchResult = CatalogSearchResult.Success(
                listOf(function("pkg.fallback", "function.id")),
            ),
            labelFailures = setOf("pkg.fallback"),
        )

        val application = fixture.repository.load().success().applications.single()

        assertEquals("pkg.fallback", application.label)
        assertEquals("pkg.fallback", application.packageName)
        assertEquals("pkg.fallback", application.functions.single().applicationLabel)
        assertEquals(mapOf("pkg.fallback" to 1), fixture.identities.lookupCounts)
    }

    @Test
    fun successfulZeroResultsAreAnAuthoritativeEmptySnapshot() = runTest {
        val fixture = Fixture(searchResult = CatalogSearchResult.Success(emptyList()))

        val result = fixture.repository.load()

        assertTrue(result is CatalogLoadResult.Success)
        assertTrue(result.success().applications.isEmpty())
        assertEquals(1, fixture.appFunctions.searchCalls)
        assertTrue(fixture.identities.lookupCounts.isEmpty())
    }

    @Test
    fun prerequisiteFailuresAreTypedAndStopBeforeSearch() = runTest {
        val permission = Fixture(permissionGranted = false)
        assertFailure(permission.repository.load(), CatalogFailure.PERMISSION)
        assertEquals(0, permission.appFunctions.searchCalls)

        val visibility = Fixture(servicePackages = emptySet())
        assertFailure(visibility.repository.load(), CatalogFailure.VISIBILITY)
        assertEquals(0, visibility.appFunctions.searchCalls)

        val platform = Fixture(supported = false)
        assertFailure(platform.repository.load(), CatalogFailure.PLATFORM_ERROR)
        assertEquals(0, platform.appFunctions.searchCalls)
    }

    @Test
    fun everyTypedSearchFailureRemainsDistinctFromEmptySuccess() = runTest {
        CatalogFailure.entries.forEach { category ->
            val fixture = Fixture(searchResult = CatalogSearchResult.Failure(category))

            val result = fixture.repository.load()

            assertFailure(result, category)
            assertEquals(1, fixture.appFunctions.searchCalls)
            assertTrue(fixture.identities.lookupCounts.isEmpty())
        }
    }

    @Test
    fun unexpectedFailuresAreBoundedAndDoNotLeakRawProviderText() = runTest {
        val secret = "provider said token=raw-secret"
        val fixture = Fixture(searchFailure = IllegalStateException(secret))

        val result = fixture.repository.load()

        val failure = result.failure()
        assertEquals(CatalogFailure.PLATFORM_ERROR, failure.category)
        assertFalse(failure.remediation.contains(secret))
        assertFalse(failure.remediation.contains("provider", ignoreCase = true))
    }

    @Test(expected = CancellationException::class)
    fun cancellationPropagatesInsteadOfBecomingAPlatformFailure() = runTest {
        Fixture(searchFailure = CancellationException("superseded")).repository.load()
    }

    private fun assertFailure(
        result: CatalogLoadResult,
        expected: CatalogFailure,
    ) {
        val failure = result.failure()
        assertEquals(expected, failure.category)
        assertFalse(failure.remediation.isBlank())
    }

    private class Fixture(
        supported: Boolean = true,
        permissionGranted: Boolean = true,
        servicePackages: Set<String> = setOf("visible.provider"),
        searchResult: CatalogSearchResult = CatalogSearchResult.Success(emptyList()),
        searchFailure: Throwable? = null,
        labels: Map<String, String> = emptyMap(),
        labelFailures: Set<String> = emptySet(),
    ) {
        val calls = mutableListOf<String>()
        val appFunctions = FakeAppFunctionGateway(
            supported = supported,
            result = searchResult,
            failure = searchFailure,
            calls = calls,
        )
        val androidIdentity = FakeAndroidIdentityGateway(
            permissionGranted = permissionGranted,
            servicePackages = servicePackages,
            calls = calls,
        )
        val identities = FakeApplicationIdentityGateway(
            labels = labels,
            labelFailures = labelFailures,
            calls = calls,
        )
        val repository = CatalogRepository(androidIdentity, identities, appFunctions)
    }

    private class FakeAppFunctionGateway(
        private val supported: Boolean,
        private val result: CatalogSearchResult,
        private val failure: Throwable?,
        private val calls: MutableList<String>,
    ) : AppFunctionGateway {
        var searchCalls = 0

        override fun isSupported(): Boolean {
            calls += "support"
            return supported
        }

        override suspend fun searchCatalog(): CatalogSearchResult {
            calls += "search"
            searchCalls++
            check(searchCalls == 1) { "Catalog search must be one unfiltered request." }
            failure?.let { throw it }
            return result
        }

        override suspend fun hasTargetMetadata(
            packageName: String,
            functionIdentifier: String,
        ): Boolean = error("Catalog load must not perform targeted metadata queries.")

        override suspend fun isTargetEnabled(
            packageName: String,
            functionIdentifier: String,
        ): Boolean = error("Catalog load must use enabled state returned by the coherent search.")
    }

    private class FakeApplicationIdentityGateway(
        private val labels: Map<String, String>,
        private val labelFailures: Set<String>,
        private val calls: MutableList<String>,
    ) : ApplicationIdentityGateway {
        val lookupCounts = sortedMapOf<String, Int>()

        override fun applicationLabel(packageName: String): String {
            calls += "label:$packageName"
            lookupCounts[packageName] = lookupCounts.getOrDefault(packageName, 0) + 1
            if (packageName in labelFailures) throw IllegalStateException("label unavailable")
            return labels[packageName] ?: packageName
        }
    }

    private class FakeAndroidIdentityGateway(
        private val permissionGranted: Boolean,
        private val servicePackages: Set<String>,
        private val calls: MutableList<String>,
    ) : AndroidIdentityGateway {
        override fun identity(): DeviceIdentity = error("Catalog load does not collect device identity.")

        override fun hasExecutionPermission(): Boolean {
            calls += "permission"
            return permissionGranted
        }

        override fun visibleAppFunctionServicePackages(): Set<String> {
            calls += "services"
            return servicePackages
        }

        override fun canQueryPackage(packageName: String): FixtureVisibility =
            error("Catalog load does not perform provider-specific visibility probes.")
    }

    private companion object {
        fun function(
            packageName: String,
            functionId: String,
            enabled: Boolean = true,
        ): CatalogFunction = CatalogFunction(
            key = FunctionKey(packageName, functionId),
            metadata = FunctionMetadata(
                applicationLabel = packageName,
                description = AdvertisedText.Value("Description for $functionId"),
                schema = AdvertisedText.NotAdvertised,
                parameters = emptyList(),
                response = emptyList(),
                responseDescription = AdvertisedText.NotAdvertised,
                scope = AdvertisedText.NotAdvertised,
                deprecation = AdvertisedText.NotAdvertised,
                enabled = enabled,
            ),
        )

        fun CatalogLoadResult.success(): CatalogSnapshot =
            (this as CatalogLoadResult.Success).snapshot

        fun CatalogLoadResult.failure(): CatalogLoadFailure =
            (this as CatalogLoadResult.Failure).failure
    }
}
