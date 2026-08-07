package io.github.ole.agentsdk.api

import io.github.ole.agentsdk.api.contract.*
import io.github.ole.agentsdk.api.diagnostics.*
import io.github.ole.agentsdk.api.discovery.*
import io.github.ole.agentsdk.api.invocation.*
import io.github.ole.agentsdk.api.preparation.*
import io.github.ole.agentsdk.api.schema.*
import io.github.ole.agentsdk.api.selection.*
import io.github.ole.agentsdk.api.value.*

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryModelsTest {
    @Test
    fun discoveryFailuresAreClosedAndPackageInputIsLocallyValidated() {
        assertEquals(DiscoveryCode.INVALID_PACKAGE, DiscoveryResult.InvalidPackage("Package name is invalid").code)
        assertEquals(DiscoveryCode.PACKAGE_UNAVAILABLE, DiscoveryResult.PackageUnavailable("Package availability cannot be confirmed").code)
        assertEquals(DiscoveryCode.UNSUPPORTED_PLATFORM, DiscoveryResult.UnsupportedPlatform("Platform support is unavailable").code)
        assertEquals(DiscoveryCode.MISSING_PRIVILEGE, DiscoveryResult.MissingPrivilege("Discovery privilege is missing").code)
        assertEquals(DiscoveryCode.PACKAGE_NOT_FOUND, DiscoveryResult.PackageNotFound("Package is not installed").code)
        assertEquals(DiscoveryCode.VISIBILITY_RESTRICTED, DiscoveryResult.VisibilityRestricted("Package visibility is restricted").code)
    }

    @Test
    fun snapshotOrdersFunctionsRetainsRejectionsAndRejectsDuplicateIdentities() {
        val alpha = descriptor("alpha")
        val beta = descriptor("beta")
        val snapshot = PackageSnapshot.create(
            packageName = "com.example.provider",
            functions = listOf(beta, alpha),
            rejectedFunctions = listOf(RejectedFunction(FunctionIdentity("com.example.provider", "rejected"), RejectionCategory.UNSUPPORTED_METADATA, "Unsupported metadata node")),
        )

        assertEquals(listOf("alpha", "beta"), snapshot.functions.map { it.functionId })
        assertEquals(1, snapshot.rejectedFunctions.size)
        assertTrue(runCatching { PackageSnapshot.create("com.example.provider", listOf(alpha, alpha)) }.isFailure)
    }

    @Test
    fun descriptorsRemainPortablePresentationValuesWithoutAnAuthorityFactory() {
        val descriptor = descriptor("global")
        val snapshot = PackageSnapshot.create("com.example.provider", listOf(descriptor))

        assertEquals(descriptor, descriptor.copy())
        assertEquals(descriptor, snapshot.functions.single())
        assertTrue(ChosenFunction::class.java.isInterface)
    }

    private fun descriptor(functionId: String) = FunctionDescriptor(
        packageName = "com.example.provider",
        functionId = functionId,
        scope = FunctionScope.GLOBAL,
        enabledAtDiscovery = true,
        fingerprint = functionId.hashCode().toUInt().toString(16).padStart(64, '0'),
    )
}
