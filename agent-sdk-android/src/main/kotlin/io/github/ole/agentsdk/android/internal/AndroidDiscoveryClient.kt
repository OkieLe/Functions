package io.github.ole.agentsdk.android.internal

import io.github.ole.agentsdk.api.AppFunctionClient
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.isValidPackageName
import kotlinx.coroutines.CancellationException

internal class AndroidDiscoveryClient(private val gateway: PlatformGateway) : AppFunctionClient {
    override suspend fun discover(packageName: String): DiscoveryResult {
        if (!isValidPackageName(packageName)) return DiscoveryResult.InvalidPackage("Package name is invalid")
        if (!gateway.discoverySupport()) return DiscoveryResult.UnsupportedPlatform("App Functions discovery is unsupported")
        when (gateway.packageEvidence(packageName)) {
            PackageEvidence.ConfirmedAbsent -> return DiscoveryResult.PackageNotFound("Package is not installed")
            PackageEvidence.ConfirmedVisibilityRestricted -> return DiscoveryResult.VisibilityRestricted("Package visibility is restricted")
            PackageEvidence.AmbiguousUnavailable -> return DiscoveryResult.PackageUnavailable("Package availability cannot be determined")
            PackageEvidence.ConfirmedPresent -> Unit
        }
        return try {
            val raw = gateway.searchPackage(packageName).filter { it.packageName == packageName }
            val scopes = if (gateway.apiLevel >= 37) gateway.platformScopes(packageName) else emptyList()
            val scopeByIdentity = scopes.associateBy { it.packageName to it.functionId }
            val descriptors = raw.map { function ->
                val scope = if (gateway.apiLevel >= 37) {
                    scopeByIdentity[function.packageName to function.functionId]?.scope ?: FunctionScope.UNKNOWN
                } else {
                    // API 36 service declarations are standard global functions (D-21).
                    FunctionScope.GLOBAL
                }
                FunctionDescriptor.fromContract(
                    CallableContract(function.packageName, function.functionId, scope, function.enabled, CallableMetadata()),
                )
            }
            DiscoveryResult.Success(PackageSnapshot.create(packageName, descriptors))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            DiscoveryFailureMapper.map(error)
        }
    }
}
