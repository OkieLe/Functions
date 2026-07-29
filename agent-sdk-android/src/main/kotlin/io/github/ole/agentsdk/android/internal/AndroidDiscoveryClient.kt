package io.github.ole.agentsdk.android.internal

import io.github.ole.agentsdk.api.AppFunctionClient
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.RejectedFunction
import io.github.ole.agentsdk.api.RejectionCategory
import io.github.ole.agentsdk.api.isValidPackageName
import kotlinx.coroutines.CancellationException

internal class AndroidDiscoveryClient(private val gateway: PlatformGateway) : AppFunctionClient {
    private val normalizer = AndroidMetadataNormalizer()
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
            val scopes = if (gateway.apiLevel >= 37) gateway.platformScopes(packageName).filter { it.packageName == packageName } else emptyList()
            val scopeGroups = scopes.groupBy { it.packageName to it.functionId }
            val rawGroups = raw.groupBy { it.packageName to it.functionId }
            val rejected = mutableListOf<RejectedFunction>()
            val identities = if (gateway.apiLevel >= 37) rawGroups.keys.union(scopeGroups.keys) else rawGroups.keys
            val descriptors = identities.sortedWith(compareBy<Pair<String, String>> { it.first }.thenBy { it.second }).mapNotNull { identity ->
                val functions = rawGroups[identity].orEmpty()
                val scopeCandidates = scopeGroups[identity].orEmpty()
                if (functions.size != 1) {
                    rejected += RejectedFunction(
                        identity = io.github.ole.agentsdk.api.FunctionIdentity(identity.first, identity.second),
                        category = if (functions.isEmpty()) RejectionCategory.PLATFORM_MISMATCH else RejectionCategory.DUPLICATE_IDENTITY,
                        reason = if (functions.isEmpty()) "Platform scope has no metadata counterpart" else "Duplicate function identity",
                    )
                    return@mapNotNull null
                }
                val function = functions.single()
                val scope = if (gateway.apiLevel >= 37) {
                    if (scopeCandidates.size != 1) {
                        rejected += RejectedFunction(
                            identity = io.github.ole.agentsdk.api.FunctionIdentity(identity.first, identity.second),
                            category = RejectionCategory.PLATFORM_MISMATCH,
                            reason = if (scopeCandidates.isEmpty()) "Platform scope counterpart is missing" else "Platform scope reconciliation is ambiguous",
                        )
                        return@mapNotNull null
                    }
                    scopeCandidates.single().scope
                } else {
                    // API 36 service declarations are standard global functions (D-21).
                    FunctionScope.GLOBAL
                }
                function.metadata?.let { normalizer.normalize(it, scope) } ?: FunctionDescriptor.fromContract(
                    CallableContract(function.packageName, function.functionId, scope, function.enabled, CallableMetadata()),
                )
            }
            DiscoveryResult.Success(PackageSnapshot.create(packageName, descriptors, rejected))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            DiscoveryFailureMapper.map(error)
        }
    }
}
