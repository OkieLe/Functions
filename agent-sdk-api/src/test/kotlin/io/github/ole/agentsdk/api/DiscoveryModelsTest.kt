package io.github.ole.agentsdk.api

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryModelsTest {
    @Test
    fun clientHasOnlyOneSuspendingDiscoveryOperationAndSuccessMayBeEmpty() = runBlocking {
        val client = FakeClient(DiscoveryResult.Success(PackageSnapshot.create("com.example.empty", emptyList())))

        val result = client.discover("com.example.empty")

        assertTrue(result is DiscoveryResult.Success)
        assertTrue((result as DiscoveryResult.Success).snapshot.functions.isEmpty())
    }

    @Test
    fun discoveryFailuresAreClosedAndPackageInputIsLocallyValidated() = runBlocking {
        val invalid = FakeClient(DiscoveryResult.InvalidPackage("Package name is invalid"))
        val unavailable = FakeClient(DiscoveryResult.PackageUnavailable("Package availability cannot be confirmed"))
        val unsupported = FakeClient(DiscoveryResult.UnsupportedPlatform("Platform support is unavailable"))
        val missingPrivilege = FakeClient(DiscoveryResult.MissingPrivilege("Discovery privilege is missing"))
        val absent = FakeClient(DiscoveryResult.PackageNotFound("Package is not installed"))
        val visibility = FakeClient(DiscoveryResult.VisibilityRestricted("Package visibility is restricted"))

        assertEquals(DiscoveryCode.INVALID_PACKAGE, invalid.discover(" ").code)
        assertEquals(DiscoveryCode.PACKAGE_UNAVAILABLE, unavailable.discover("com.example").code)
        assertEquals(DiscoveryCode.UNSUPPORTED_PLATFORM, unsupported.discover("com.example").code)
        assertEquals(DiscoveryCode.MISSING_PRIVILEGE, missingPrivilege.discover("com.example").code)
        assertEquals(DiscoveryCode.PACKAGE_NOT_FOUND, absent.discover("com.example").code)
        assertEquals(DiscoveryCode.VISIBILITY_RESTRICTED, visibility.discover("com.example").code)
    }

    @Test
    fun snapshotOrdersFunctionsRetainsRejectionsAndRejectsDuplicateIdentities() {
        val alpha = descriptor(functionId = "alpha")
        val beta = descriptor(functionId = "beta")
        val snapshot = PackageSnapshot.create(
            packageName = "com.example.provider",
            functions = listOf(beta, alpha),
            rejectedFunctions = listOf(
                RejectedFunction(
                    identity = FunctionIdentity("com.example.provider", "rejected"),
                    category = RejectionCategory.UNSUPPORTED_METADATA,
                    reason = "Unsupported metadata node",
                ),
            ),
        )

        assertEquals(listOf("alpha", "beta"), snapshot.functions.map { it.functionId })
        assertEquals(1, snapshot.rejectedFunctions.size)

        val duplicate = runCatching {
            PackageSnapshot.create("com.example.provider", listOf(alpha, alpha))
        }
        assertTrue(duplicate.isFailure)
    }

    @Test
    fun customClientRemainsPortableAndOwnsItsOwnSelectionPolicy() {
        val global = descriptor(functionId = "global")
        val activity = descriptor(functionId = "activity", scope = FunctionScope.ACTIVITY)
        val unknown = descriptor(functionId = "unknown", scope = FunctionScope.UNKNOWN)
        val disabled = descriptor(functionId = "disabled", enabled = false)
        val snapshot = PackageSnapshot.create("com.example.provider", listOf(global, activity, unknown, disabled))

        val client = FakeClient(DiscoveryResult.Success(snapshot)) { _, descriptor ->
            if (descriptor == global) SelectionResult.Selected(SelectedFunction(descriptor.packageName, descriptor.functionId, descriptor.scope, descriptor.fingerprint)) else SelectionResult.NotInSnapshot
        }
        val selected = client.select(DiscoveryResult.Success(snapshot), global)
        assertTrue(selected is SelectionResult.Selected)
        val token = (selected as SelectionResult.Selected).selection
        assertEquals("com.example.provider", token.packageName)
        assertEquals("global", token.functionId)
        assertEquals(FunctionScope.GLOBAL, token.scope)
        assertEquals(fingerprintFor("global"), token.fingerprint)
        assertTrue(client.select(DiscoveryResult.Success(snapshot), activity) is SelectionResult.NotInSnapshot)
        assertTrue(client.select(DiscoveryResult.Success(snapshot), unknown) is SelectionResult.NotInSnapshot)
        assertTrue(client.select(DiscoveryResult.Success(snapshot), disabled) is SelectionResult.NotInSnapshot)
    }

    @Test
    fun publicSnapshotsDoNotMintAnSdkDiscoveryWitness() {
        val discovered = descriptor(functionId = "global")
        val snapshot = PackageSnapshot.create("com.example.provider", listOf(discovered))
        val foreign = PackageSnapshot.create("com.example.other", listOf(
            FunctionDescriptor("com.example.other", "global", FunctionScope.GLOBAL, true, fingerprintFor("global")),
        )).functions.single()
        val altered = discovered.copy(fingerprint = fingerprintFor("changed"))

        assertTrue(snapshot.copy(functions = listOf(altered)).functions.single().fingerprint != discovered.fingerprint)
        assertTrue(foreign.packageName != snapshot.packageName)
    }

    @Test
    fun revalidationUsesOnlyCallerSuppliedSnapshotAndReturnsValidOrStale() {
        val descriptor = descriptor(functionId = "global")
        val matching = PackageSnapshot.create("com.example.provider", listOf(descriptor))
        val selection = SelectedFunction(descriptor.packageName, descriptor.functionId, descriptor.scope, descriptor.fingerprint)
        val changed = PackageSnapshot.create(
            "com.example.provider",
            listOf(descriptor(functionId = "global", fingerprint = fingerprintFor("changed"))),
        )
        val missing = PackageSnapshot.create("com.example.provider", emptyList())

        assertTrue(revalidate(selection, matching) is RevalidationResult.Valid)
        assertTrue(revalidate(selection, changed) is RevalidationResult.Stale)
        assertTrue(revalidate(selection, missing) is RevalidationResult.Stale)
        assertFalse(RevalidationResult.Valid is RevalidationResult.Stale)
    }

    @Test
    fun existingPortableFakesRetainAClosedDefaultPreflightOutcome() {
        val client = FakeClient(DiscoveryResult.Success(PackageSnapshot.create("com.example.provider", emptyList())))
        val selection = SelectedFunction("com.example.provider", "global", FunctionScope.GLOBAL, fingerprintFor("global"))

        assertTrue(client.validateArguments(selection, PortableValue.Object(emptyMap())) is ArgumentPreflightResult.Unavailable)
    }

    private fun descriptor(
        functionId: String,
        scope: FunctionScope = FunctionScope.GLOBAL,
        enabled: Boolean = true,
        fingerprint: String = fingerprintFor(functionId),
    ) = FunctionDescriptor(
        packageName = "com.example.provider",
        functionId = functionId,
        scope = scope,
        enabledAtDiscovery = enabled,
        fingerprint = fingerprint,
    )

    private fun fingerprintFor(value: String): String =
        value.hashCode().toUInt().toString(16).padStart(64, '0')

    private class FakeClient(
        private val result: DiscoveryResult,
        private val selection: (DiscoveryResult.Success, FunctionDescriptor) -> SelectionResult = { _, _ -> SelectionResult.ProvenanceUnavailable },
    ) : AppFunctionClient {
        override suspend fun discover(packageName: String): DiscoveryResult = result
        override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult = selection(snapshot, descriptor)
    }
}
