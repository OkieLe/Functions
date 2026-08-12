package io.github.ole.functions.api

import io.github.ole.functions.android.internal.discovery.DiscoveryCode
import io.github.ole.functions.android.internal.discovery.DiscoveryResult
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.FunctionIdentity
import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.discovery.PackageApplication
import io.github.ole.functions.api.discovery.PackageSnapshot
import io.github.ole.functions.api.discovery.RejectedFunction
import io.github.ole.functions.api.discovery.RejectionCategory
import io.github.ole.functions.api.selection.ChosenFunction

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
            rejectedFunctions = listOf(
                RejectedFunction(
                    FunctionIdentity(
                        "com.example.provider",
                        "rejected"
                    ), RejectionCategory.PLATFORM_MISMATCH, "Platform scope counterpart is missing"
                )
            ),
        )

        assertEquals(listOf("alpha", "beta"), snapshot.functions.map { it.functionId })
        assertEquals(1, snapshot.rejectedFunctions.size)
        assertTrue(runCatching { PackageSnapshot.create("com.example.provider", listOf(alpha, alpha)) }.isFailure)
        assertTrue(runCatching { snapshot.copy(functions = listOf(beta, alpha)) }.isFailure)
        assertTrue(runCatching { snapshot.copy(functions = listOf(alpha, alpha)) }.isFailure)
        assertTrue(runCatching { snapshot.copy(application = PackageApplication("com.example.other")) }.isFailure)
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
