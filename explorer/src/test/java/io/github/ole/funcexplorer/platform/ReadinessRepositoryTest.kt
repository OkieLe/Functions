package io.github.ole.funcexplorer.platform

import io.github.ole.funcexplorer.readiness.ProbeFailure
import io.github.ole.funcexplorer.readiness.ProbeStatus
import io.github.ole.funcexplorer.readiness.ReadinessStage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReadinessRepositoryTest {
    @Test
    fun managerUnavailableStopsBeforePermissionAndAppFunctionCalls() = runTest {
        val fixture = Fixture(appFunction = FakeAppFunctionGateway(supported = false))

        val snapshot = fixture.repository.refresh()

        assertFailure(snapshot, ReadinessStage.SUPPORT, ProbeFailure.UNSUPPORTED)
        assertBlockedAfter(snapshot, ReadinessStage.SUPPORT)
        assertEquals(listOf("identity", "support"), fixture.calls)
        assertFalse(snapshot.isReady)
    }

    @Test
    fun permissionDeniedIsDistinctAndStopsBeforeVisibilityOrMetadata() = runTest {
        val fixture = Fixture(identity = FakeIdentityGateway(permissionGranted = false))

        val snapshot = fixture.repository.refresh()

        assertFailure(
            snapshot,
            ReadinessStage.EXECUTION_PERMISSION,
            ProbeFailure.PERMISSION_DENIED,
        )
        assertBlockedAfter(snapshot, ReadinessStage.EXECUTION_PERMISSION)
        assertEquals(listOf("identity", "support", "permission"), fixture.calls)
    }

    @Test
    fun emptyScopedServiceQueryIsDistinctAndStopsBeforeFixtureProbe() = runTest {
        val fixture = Fixture(identity = FakeIdentityGateway(servicePackages = emptySet()))

        val snapshot = fixture.repository.refresh()

        assertFailure(
            snapshot,
            ReadinessStage.SERVICE_QUERY,
            ProbeFailure.NO_VISIBLE_SERVICES,
        )
        assertBlockedAfter(snapshot, ReadinessStage.SERVICE_QUERY)
        assertEquals(
            listOf("identity", "support", "permission", "services"),
            fixture.calls,
        )
    }

    @Test
    fun fixtureNotFoundOrFilteredIsHonestAndStopsBeforeMetadata() = runTest {
        val fixture = Fixture(
            identity = FakeIdentityGateway(
                fixtureVisibility = FixtureVisibility.NOT_FOUND_OR_FILTERED,
            ),
        )

        val snapshot = fixture.repository.refresh()

        assertFailure(
            snapshot,
            ReadinessStage.FIXTURE_VISIBILITY,
            ProbeFailure.FIXTURE_NOT_FOUND_OR_FILTERED,
        )
        assertBlockedAfter(snapshot, ReadinessStage.FIXTURE_VISIBILITY)
        assertEquals(
            listOf("identity", "support", "permission", "services", "fixture"),
            fixture.calls,
        )
    }

    @Test
    fun emptyTargetedMetadataIsDistinctAndStopsBeforeEnabledCheck() = runTest {
        val fixture = Fixture(
            appFunction = FakeAppFunctionGateway(targetMetadataPresent = false),
        )

        val snapshot = fixture.repository.refresh()

        assertFailure(
            snapshot,
            ReadinessStage.TARGETED_METADATA,
            ProbeFailure.METADATA_NOT_FOUND,
        )
        assertBlockedAfter(snapshot, ReadinessStage.TARGETED_METADATA)
        assertEquals(
            listOf(
                "identity",
                "support",
                "permission",
                "services",
                "fixture",
                "metadata",
            ),
            fixture.calls,
        )
    }

    @Test
    fun disabledFunctionIsDistinctAfterTargetedMetadataPasses() = runTest {
        val fixture = Fixture(
            appFunction = FakeAppFunctionGateway(targetEnabled = false),
        )

        val snapshot = fixture.repository.refresh()

        assertFailure(
            snapshot,
            ReadinessStage.ENABLED_STATE,
            ProbeFailure.FUNCTION_DISABLED,
        )
        assertEquals(expectedReadyCallOrder, fixture.calls)
        assertFalse(snapshot.isReady)
    }

    @Test
    fun allGatesPassForOnlyTheFixedSmokeFixtureWithBoundedIdentityEvidence() = runTest {
        val fixture = Fixture()

        val snapshot = fixture.repository.refresh()

        assertTrue(snapshot.isReady)
        assertEquals(expectedReadyCallOrder, fixture.calls)
        assertTrue(snapshot.probes.all { it.status == ProbeStatus.PASSED })
        assertEquals(EXPLORER_PACKAGE, snapshot.identity.packageName)
        assertEquals(36, snapshot.identity.apiLevel)
        assertEquals(BUILD_FINGERPRINT, snapshot.identity.buildFingerprint)
        assertEquals(EXECUTE_PERMISSION, snapshot.identity.permissionName)
        assertEquals(setOf(FIXTURE_PACKAGE), snapshot.identity.visibleServicePackages)
        assertEquals(FixtureVisibility.VISIBLE, snapshot.identity.fixtureVisibility)
        assertEquals(FIXTURE_PACKAGE, fixture.appFunction.lastMetadataPackage)
        assertEquals(FIXTURE_FUNCTION, fixture.appFunction.lastMetadataFunction)
        assertEquals(FIXTURE_PACKAGE, fixture.appFunction.lastEnabledPackage)
        assertEquals(FIXTURE_FUNCTION, fixture.appFunction.lastEnabledFunction)
        assertEquals(0, fixture.appFunction.executeCalls)
    }

    @Test
    fun gatewayExceptionBecomesBoundedLocalFailureWithoutRawMessage() = runTest {
        val secret = "provider said token=raw-secret"
        val fixture = Fixture(
            appFunction = FakeAppFunctionGateway(metadataFailure = IllegalStateException(secret)),
        )

        val snapshot = fixture.repository.refresh()

        val failed = snapshot.probe(ReadinessStage.TARGETED_METADATA)
        assertEquals(ProbeStatus.FAILED, failed.status)
        assertEquals(ProbeFailure.PLATFORM_ERROR, failed.failure)
        assertFalse(failed.evidence.contains(secret))
        assertFalse(failed.remediation.contains(secret))
        assertBlockedAfter(snapshot, ReadinessStage.TARGETED_METADATA)
        assertEquals(0, fixture.appFunction.enabledCalls)
        assertEquals(0, fixture.appFunction.executeCalls)
    }

    @Test
    fun identityGatewayExceptionIsClassifiedAtItsExactStage() = runTest {
        val fixture = Fixture(
            identity = FakeIdentityGateway(
                serviceFailure = SecurityException("sensitive policy detail"),
            ),
        )

        val snapshot = fixture.repository.refresh()

        val failed = snapshot.probe(ReadinessStage.SERVICE_QUERY)
        assertEquals(ProbeFailure.PLATFORM_ERROR, failed.failure)
        assertEquals("Scoped App Function service query failed.", failed.evidence)
        assertBlockedAfter(snapshot, ReadinessStage.SERVICE_QUERY)
        assertEquals(0, fixture.appFunction.metadataCalls)
        assertEquals(0, fixture.appFunction.executeCalls)
    }

    private fun assertFailure(
        snapshot: io.github.ole.funcexplorer.readiness.ReadinessSnapshot,
        stage: ReadinessStage,
        failure: ProbeFailure,
    ) {
        val probe = snapshot.probe(stage)
        assertEquals(ProbeStatus.FAILED, probe.status)
        assertEquals(failure, probe.failure)
        assertFalse(probe.evidence.isBlank())
        assertFalse(probe.remediation.isBlank())
    }

    private fun assertBlockedAfter(
        snapshot: io.github.ole.funcexplorer.readiness.ReadinessSnapshot,
        failedStage: ReadinessStage,
    ) {
        val failedIndex = ReadinessStage.entries.indexOf(failedStage)
        ReadinessStage.entries.drop(failedIndex + 1).forEach { stage ->
            val probe = snapshot.probe(stage)
            assertEquals("$stage should be blocked", ProbeStatus.BLOCKED, probe.status)
            assertNull(probe.failure)
            assertTrue(probe.evidence.contains(failedStage.displayName))
            assertFalse(probe.remediation.isBlank())
        }
    }

    private class Fixture(
        identity: FakeIdentityGateway = FakeIdentityGateway(),
        appFunction: FakeAppFunctionGateway = FakeAppFunctionGateway(),
    ) {
        val calls = mutableListOf<String>()
        val identity = identity.also { it.calls = calls }
        val appFunction = appFunction.also { it.calls = calls }
        val repository = ReadinessRepository(this.identity, this.appFunction)
    }

    private class FakeIdentityGateway(
        private val permissionGranted: Boolean = true,
        private val servicePackages: Set<String> = setOf(FIXTURE_PACKAGE),
        private val fixtureVisibility: FixtureVisibility = FixtureVisibility.VISIBLE,
        private val serviceFailure: Throwable? = null,
    ) : AndroidIdentityGateway {
        lateinit var calls: MutableList<String>

        override fun identity(): DeviceIdentity {
            calls += "identity"
            return DeviceIdentity(
                packageName = EXPLORER_PACKAGE,
                apiLevel = 36,
                buildFingerprint = BUILD_FINGERPRINT,
                permissionName = EXECUTE_PERMISSION,
            )
        }

        override fun hasExecutionPermission(): Boolean {
            calls += "permission"
            return permissionGranted
        }

        override fun visibleAppFunctionServicePackages(): Set<String> {
            calls += "services"
            serviceFailure?.let { throw it }
            return servicePackages
        }

        override fun canQueryPackage(packageName: String): FixtureVisibility {
            calls += "fixture"
            assertEquals(FIXTURE_PACKAGE, packageName)
            return fixtureVisibility
        }
    }

    private class FakeAppFunctionGateway(
        private val supported: Boolean = true,
        private val targetMetadataPresent: Boolean = true,
        private val targetEnabled: Boolean = true,
        private val metadataFailure: Throwable? = null,
    ) : AppFunctionGateway {
        lateinit var calls: MutableList<String>
        var metadataCalls = 0
        var enabledCalls = 0
        var executeCalls = 0
        var lastMetadataPackage: String? = null
        var lastMetadataFunction: String? = null
        var lastEnabledPackage: String? = null
        var lastEnabledFunction: String? = null

        override fun isSupported(): Boolean {
            calls += "support"
            return supported
        }

        override suspend fun searchCatalog(): CatalogSearchResult =
            error("Readiness must not perform catalog discovery.")

        override suspend fun hasTargetMetadata(
            packageName: String,
            functionIdentifier: String,
        ): Boolean {
            calls += "metadata"
            metadataCalls++
            lastMetadataPackage = packageName
            lastMetadataFunction = functionIdentifier
            metadataFailure?.let { throw it }
            return targetMetadataPresent
        }

        override suspend fun isTargetEnabled(
            packageName: String,
            functionIdentifier: String,
        ): Boolean {
            calls += "enabled"
            enabledCalls++
            lastEnabledPackage = packageName
            lastEnabledFunction = functionIdentifier
            return targetEnabled
        }
    }

    private companion object {
        const val EXPLORER_PACKAGE = "io.github.ole.funcexplorer"
        const val FIXTURE_PACKAGE = "io.github.ole.funcexplorer.smokeprovider"
        const val FIXTURE_FUNCTION =
            "io.github.ole.funcexplorer.smokeprovider.BaseExplorerSmokeAppFunctionService" +
                "#proveCrossPackageExecution"
        const val EXECUTE_PERMISSION = "android.permission.EXECUTE_APP_FUNCTIONS"
        const val BUILD_FINGERPRINT = "generic/sdk_phone64_arm64/36"

        val expectedReadyCallOrder = listOf(
            "identity",
            "support",
            "permission",
            "services",
            "fixture",
            "metadata",
            "enabled",
        )
    }
}
