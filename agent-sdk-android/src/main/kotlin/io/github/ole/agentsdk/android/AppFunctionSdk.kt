package io.github.ole.agentsdk.android

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.metadata.AppFunctionMetadata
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
import io.github.ole.agentsdk.android.internal.AndroidMetadataNormalizer
import io.github.ole.agentsdk.android.internal.DiscoveryFailureMapper
import java.util.ArrayDeque
import java.util.IdentityHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Android-only construction point. All returned values belong to agent-sdk-api. */
object AppFunctionSdk {
    fun create(context: Context): AppFunctionClient {
        val applicationContext = context.applicationContext
        return AndroidDiscoveryClient(AndroidPlatformGateway(applicationContext))
    }

    private enum class PackageEvidence { ConfirmedPresent, ConfirmedAbsent, ConfirmedVisibilityRestricted, AmbiguousUnavailable }

    private data class RawFunction(
        val packageName: String,
        val functionId: String,
        val enabled: Boolean = true,
        val metadata: AppFunctionMetadata? = null,
    )

    private data class PlatformScope(val packageName: String, val functionId: String, val scope: FunctionScope)

    private interface PlatformGateway {
        val apiLevel: Int
        fun discoverySupport(): Boolean
        fun packageEvidence(packageName: String): PackageEvidence
        suspend fun searchPackage(packageName: String): List<RawFunction>
        suspend fun platformScopes(packageName: String): List<PlatformScope>
    }

    private class AndroidDiscoveryClient(private val gateway: PlatformGateway) : AppFunctionClient {
        private val normalizer = AndroidMetadataNormalizer()
        private val discoveries = IdentityHashMap<PackageSnapshot, DiscoveryRecord>()
        private val discoveryOrder = ArrayDeque<PackageSnapshot>()

        override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): io.github.ole.agentsdk.api.SelectionResult {
            val registered = discoveries[snapshot.snapshot] ?: return io.github.ole.agentsdk.api.SelectionResult.ProvenanceUnavailable
            if (!registered.descriptors.containsKey(descriptor)) return io.github.ole.agentsdk.api.SelectionResult.ProvenanceUnavailable
            return when {
                !descriptor.enabledAtDiscovery -> io.github.ole.agentsdk.api.SelectionResult.Disabled
                descriptor.scope != FunctionScope.GLOBAL -> io.github.ole.agentsdk.api.SelectionResult.UnsupportedScope(descriptor.scope)
                else -> io.github.ole.agentsdk.api.SelectionResult.Selected(
                    io.github.ole.agentsdk.api.SelectedFunction(descriptor.packageName, descriptor.functionId, descriptor.scope, descriptor.fingerprint),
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
                        rejected += RejectedFunction(io.github.ole.agentsdk.api.FunctionIdentity(identity.first, identity.second), if (functions.isEmpty()) RejectionCategory.PLATFORM_MISMATCH else RejectionCategory.DUPLICATE_IDENTITY, if (functions.isEmpty()) "Platform scope has no metadata counterpart" else "Duplicate function identity")
                        return@mapNotNull null
                    }
                    val function = functions.single()
                    val scope = if (gateway.apiLevel >= 37) {
                        if (scopeCandidates.size != 1) {
                            rejected += RejectedFunction(io.github.ole.agentsdk.api.FunctionIdentity(identity.first, identity.second), RejectionCategory.PLATFORM_MISMATCH, if (scopeCandidates.isEmpty()) "Platform scope counterpart is missing" else "Platform scope reconciliation is ambiguous")
                            return@mapNotNull null
                        }
                        scopeCandidates.single().scope
                    } else FunctionScope.GLOBAL
                    function.metadata?.let { normalizer.normalize(it, scope) } ?: FunctionDescriptor.fromContract(
                        CallableContract(function.packageName, function.functionId, scope, function.enabled, CallableMetadata()),
                    )
                }
                val canonicalSnapshot = PackageSnapshot.create(packageName, descriptors, rejected)
                if (discoveryOrder.size >= MAX_WITNESSES) discoveries.remove(discoveryOrder.removeFirst())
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
            val descriptors = IdentityHashMap<FunctionDescriptor, Boolean>().apply { functions.forEach { this[it] = true } }
        }
    }

    private class AndroidPlatformGateway(private val context: Context) : PlatformGateway {
        private val manager: AppFunctionManager? by lazy { AppFunctionManager.getInstance(context) }
        override val apiLevel: Int get() = Build.VERSION.SDK_INT
        override fun discoverySupport(): Boolean = manager != null
        override fun packageEvidence(packageName: String): PackageEvidence = try {
            if (Build.VERSION.SDK_INT >= 36 && !context.packageManager.canPackageQuery(context.packageName, packageName)) PackageEvidence.ConfirmedVisibilityRestricted
            else { context.packageManager.getApplicationInfo(packageName, 0); PackageEvidence.ConfirmedPresent }
        } catch (_: PackageManager.NameNotFoundException) { PackageEvidence.ConfirmedAbsent
        } catch (_: SecurityException) { PackageEvidence.AmbiguousUnavailable
        } catch (_: RuntimeException) { PackageEvidence.AmbiguousUnavailable }
        override suspend fun searchPackage(packageName: String): List<RawFunction> = requireNotNull(manager) { "App Functions discovery is unavailable" }
            .searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(packageName)))
            .asSequence().filter { it.packageName == packageName }.map { RawFunction(it.packageName, it.id, it.isEnabled, it) }.toList()
        override suspend fun platformScopes(packageName: String): List<PlatformScope> = if (apiLevel < 37) emptyList() else Api37ScopeReader.search(context, packageName)
    }

    @RequiresApi(37)
    private object Api37ScopeReader {
        suspend fun search(context: Context, packageName: String): List<PlatformScope> = suspendCancellableCoroutine { continuation ->
            val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java)
            val spec = android.app.appfunctions.AppFunctionSearchSpec.Builder().setPackageNames(setOf(packageName)).build()
            manager.searchAppFunctions(spec, Runnable::run, object : OutcomeReceiver<List<android.app.appfunctions.AppFunctionMetadata>, Exception> {
                override fun onResult(result: List<android.app.appfunctions.AppFunctionMetadata>) = continuation.resume(
                    result.filter { it.name.packageName == packageName }.map {
                        PlatformScope(it.name.packageName, it.name.functionIdentifier, when (it.scope) {
                            android.app.appfunctions.AppFunctionMetadata.SCOPE_GLOBAL -> FunctionScope.GLOBAL
                            android.app.appfunctions.AppFunctionMetadata.SCOPE_ACTIVITY -> FunctionScope.ACTIVITY
                            else -> FunctionScope.UNKNOWN
                        })
                    },
                )
                override fun onError(error: Exception) = continuation.resumeWithException(error)
            })
        }
    }

    private const val MAX_WITNESSES = 64
}
