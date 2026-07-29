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
import java.util.ArrayDeque
import java.util.IdentityHashMap

private class AndroidDiscoveryClient(private val gateway: PlatformGateway) : AppFunctionClient {
    private val normalizer = AndroidMetadataNormalizer()
    private val discoveries = IdentityHashMap<PackageSnapshot, DiscoveryRecord>()
    private val discoveryOrder = ArrayDeque<PackageSnapshot>()

    override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): io.github.ole.agentsdk.api.SelectionResult {
        val registered = discoveries[snapshot.snapshot] ?: return io.github.ole.agentsdk.api.SelectionResult.ProvenanceUnavailable
        // D-17: object identity is a private witness. Copies, serialized payloads, foreign clients,
        // and altered descriptor values cannot recreate this Android client's completed discovery.
        if (!registered.descriptors.containsKey(descriptor)) {
            return io.github.ole.agentsdk.api.SelectionResult.ProvenanceUnavailable
        }
        return when {
            !descriptor.enabledAtDiscovery -> io.github.ole.agentsdk.api.SelectionResult.Disabled
            descriptor.scope != FunctionScope.GLOBAL -> io.github.ole.agentsdk.api.SelectionResult.UnsupportedScope(descriptor.scope)
            else -> io.github.ole.agentsdk.api.SelectionResult.Selected(
                io.github.ole.agentsdk.api.SelectedFunction(
                    descriptor.packageName, descriptor.functionId, descriptor.scope, descriptor.fingerprint,
                ),
            )
        }
    }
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
            val canonicalSnapshot = PackageSnapshot.create(packageName, descriptors, rejected)
            // Deterministic FIFO eviction; old discovery data is never replaced or substituted.
            if (discoveryOrder.size >= maxWitnesses) discoveries.remove(discoveryOrder.removeFirst())
            discoveries[canonicalSnapshot] = DiscoveryRecord(canonicalSnapshot.functions)
            discoveryOrder.addLast(canonicalSnapshot)
            DiscoveryResult.Success(canonicalSnapshot)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            DiscoveryFailureMapper.map(error)
        }
    }

    private data class DiscoveryRecord(val functions: List<FunctionDescriptor>) {
        val descriptors = IdentityHashMap<FunctionDescriptor, Boolean>().apply {
            functions.forEach { this[it] = true }
        }
    }

    private companion object { const val maxWitnesses = 64 }
}

/** Kotlin-only test and factory bridge; ACC_SYNTHETIC keeps gateway injection out of Java callers. */
@JvmSynthetic
internal fun productionClientFor(gateway: PlatformGateway): AppFunctionClient = AndroidDiscoveryClient(gateway)
