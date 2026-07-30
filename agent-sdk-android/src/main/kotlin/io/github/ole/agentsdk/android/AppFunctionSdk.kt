package io.github.ole.agentsdk.android

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.AppFunctionSearchSpec
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionIdentity
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.RejectedFunction
import io.github.ole.agentsdk.api.RejectionCategory
import io.github.ole.agentsdk.api.isValidPackageName
import io.github.ole.agentsdk.android.internal.AndroidMetadataNormalizer
import io.github.ole.agentsdk.android.internal.DiscoveryFailureMapper
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.IdentityHashMap

/**
 * Kotlin implementation detail used only by AppFunctionSdk's Java-private client. It performs
 * discovery but deliberately cannot issue a SelectionResult.Selected value.
 */
internal object AndroidDiscoverySupport {
    private enum class PackageEvidence { ConfirmedPresent, ConfirmedAbsent, ConfirmedVisibilityRestricted, AmbiguousUnavailable }
    private val rawMetadataBySnapshot = IdentityHashMap<PackageSnapshot, Map<FunctionDescriptor, AppFunctionMetadata>>()

    /** Consumed only by the factory's bounded witness record after a successful discovery. */
    @Synchronized
    fun takeRawMetadata(snapshot: PackageSnapshot): Map<FunctionDescriptor, AppFunctionMetadata> =
        rawMetadataBySnapshot.remove(snapshot).orEmpty()

    suspend fun discover(context: Context, packageName: String): DiscoveryResult {
            val normalizer = AndroidMetadataNormalizer()
            if (!isValidPackageName(packageName)) return DiscoveryResult.InvalidPackage("Package name is invalid")
            val manager = AppFunctionManager.getInstance(context) ?: return DiscoveryResult.UnsupportedPlatform("App Functions discovery is unsupported")
            when (packageEvidence(context, packageName)) {
                PackageEvidence.ConfirmedAbsent -> return DiscoveryResult.PackageNotFound("Package is not installed")
                PackageEvidence.ConfirmedVisibilityRestricted -> return DiscoveryResult.VisibilityRestricted("Package visibility is restricted")
                PackageEvidence.AmbiguousUnavailable -> return DiscoveryResult.PackageUnavailable("Package availability cannot be determined")
                PackageEvidence.ConfirmedPresent -> Unit
            }
            return try {
                val raw = manager.searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(packageName))).filter { it.packageName == packageName }
                val scopeGroups = platformScopes(context, packageName).mapValues { (_, values) -> values.distinct() }
                val rawGroups = raw.groupBy { it.packageName to it.id }
                val rejected = mutableListOf<RejectedFunction>()
                val identities = if (Build.VERSION.SDK_INT >= 37) rawGroups.keys.union(scopeGroups.keys) else rawGroups.keys
                val rawMetadata = IdentityHashMap<FunctionDescriptor, AppFunctionMetadata>()
                val descriptors = identities.sortedWith(compareBy<Pair<String, String>> { it.first }.thenBy { it.second }).mapNotNull { identity ->
                    val functions = rawGroups[identity].orEmpty()
                    val scopes = scopeGroups[identity].orEmpty()
                    if (functions.size != 1) {
                        rejected += RejectedFunction(FunctionIdentity(identity.first, identity.second), if (functions.isEmpty()) RejectionCategory.PLATFORM_MISMATCH else RejectionCategory.DUPLICATE_IDENTITY, if (functions.isEmpty()) "Platform scope has no metadata counterpart" else "Duplicate function identity")
                        return@mapNotNull null
                    }
                    val scope = if (Build.VERSION.SDK_INT >= 37) {
                        if (scopes.size != 1) {
                            rejected += RejectedFunction(FunctionIdentity(identity.first, identity.second), RejectionCategory.PLATFORM_MISMATCH, if (scopes.isEmpty()) "Platform scope counterpart is missing" else "Platform scope reconciliation is ambiguous")
                            return@mapNotNull null
                        }
                        scopes.single()
                    } else FunctionScope.GLOBAL
                    val function = functions.single()
                    (normalizer.normalize(function, scope) ?: FunctionDescriptor.fromContract(function.let { CallableContract(it.packageName, it.id, scope, it.isEnabled, CallableMetadata()) })).also {
                        rawMetadata[it] = function
                    }
                }
                val snapshot = PackageSnapshot.create(packageName, descriptors, rejected)
                synchronized(this@AndroidDiscoverySupport) { rawMetadataBySnapshot[snapshot] = rawMetadata }
                DiscoveryResult.Success(snapshot)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                DiscoveryFailureMapper.map(error)
            }
        }

    /** Fresh evidence for the original selection only; this never discovers a replacement. */
    internal suspend fun recheckExact(context: Context, selection: io.github.ole.agentsdk.api.SelectedFunction): ExactRecheck {
        val manager = AppFunctionManager.getInstance(context) ?: return ExactRecheck.Availability(io.github.ole.agentsdk.api.InvocationCode.UNSUPPORTED_PLATFORM)
        when (packageEvidence(context, selection.packageName)) {
            PackageEvidence.ConfirmedAbsent, PackageEvidence.ConfirmedVisibilityRestricted, PackageEvidence.AmbiguousUnavailable ->
                return ExactRecheck.Availability(io.github.ole.agentsdk.api.InvocationCode.PACKAGE_UNAVAILABLE)
            PackageEvidence.ConfirmedPresent -> Unit
        }
        return try {
            val matches = manager.searchAppFunctions(
                AppFunctionSearchSpec(packageNames = setOf(selection.packageName)),
            ).filter { it.packageName == selection.packageName && it.id == selection.functionId }
            if (matches.size != 1) return ExactRecheck.LocalRejection
            val scope = if (Build.VERSION.SDK_INT >= 37) {
                val scopes = platformScopes(context, selection.packageName)[selection.packageName to selection.functionId].orEmpty().distinct()
                if (scopes.size != 1 || scopes.single() != FunctionScope.GLOBAL) return ExactRecheck.LocalRejection
                scopes.single()
            } else FunctionScope.GLOBAL
            val raw = matches.single()
            if (!raw.isEnabled) return ExactRecheck.Availability(io.github.ole.agentsdk.api.InvocationCode.TARGET_DISABLED)
            val fresh = AndroidMetadataNormalizer().normalize(raw, scope) ?: return ExactRecheck.LocalRejection
            if (fresh.fingerprint != selection.fingerprint) ExactRecheck.LocalRejection else ExactRecheck.Confirmed(raw)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            ExactRecheck.Availability(io.github.ole.agentsdk.api.InvocationCode.EXECUTION_NOT_PERMITTED)
        } catch (_: Throwable) {
            ExactRecheck.Availability(io.github.ole.agentsdk.api.InvocationCode.PACKAGE_UNAVAILABLE)
        }
    }

    private fun packageEvidence(context: Context, packageName: String): PackageEvidence = try {
            if (Build.VERSION.SDK_INT >= 36 && !context.packageManager.canPackageQuery(context.packageName, packageName)) PackageEvidence.ConfirmedVisibilityRestricted
            else { context.packageManager.getApplicationInfo(packageName, 0); PackageEvidence.ConfirmedPresent }
        } catch (_: PackageManager.NameNotFoundException) { PackageEvidence.ConfirmedAbsent
        } catch (_: SecurityException) { PackageEvidence.AmbiguousUnavailable
        } catch (_: RuntimeException) { PackageEvidence.AmbiguousUnavailable }

    private suspend fun platformScopes(context: Context, packageName: String): Map<Pair<String, String>, List<FunctionScope>> =
            if (Build.VERSION.SDK_INT < 37) emptyMap() else Api37ScopeReader.search(context, packageName)

    @RequiresApi(37)
    private object Api37ScopeReader {
        suspend fun search(context: Context, packageName: String): Map<Pair<String, String>, List<FunctionScope>> = suspendCancellableCoroutine { continuation ->
            val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java)
            val spec = android.app.appfunctions.AppFunctionSearchSpec.Builder().setPackageNames(setOf(packageName)).build()
            manager.searchAppFunctions(spec, Runnable::run, object : OutcomeReceiver<List<android.app.appfunctions.AppFunctionMetadata>, Exception> {
                override fun onResult(result: List<android.app.appfunctions.AppFunctionMetadata>) = continuation.resume(
                    result.filter { it.name.packageName == packageName }.groupBy(
                        keySelector = { it.name.packageName to it.name.functionIdentifier },
                        valueTransform = {
                            when (it.scope) {
                                android.app.appfunctions.AppFunctionMetadata.SCOPE_GLOBAL -> FunctionScope.GLOBAL
                                android.app.appfunctions.AppFunctionMetadata.SCOPE_ACTIVITY -> FunctionScope.ACTIVITY
                                else -> FunctionScope.UNKNOWN
                            }
                        },
                    ),
                )
                override fun onError(error: Exception) = continuation.resumeWithException(error)
            })
        }
    }

}

internal sealed interface ExactRecheck {
    data class Confirmed(val metadata: AppFunctionMetadata) : ExactRecheck
    data class Availability(val code: io.github.ole.agentsdk.api.InvocationCode) : ExactRecheck
    data object LocalRejection : ExactRecheck
}

/** Keeps the Java-private factory client asynchronous without publishing a transport seam. */
internal object AndroidInvocationCoordinator {
    suspend fun invoke(
        context: Context,
        selection: io.github.ole.agentsdk.api.SelectedFunction,
        descriptor: FunctionDescriptor,
        arguments: io.github.ole.agentsdk.api.PortableValue.Object,
    ): io.github.ole.agentsdk.api.InvocationOutcome = when (val fresh = AndroidDiscoverySupport.recheckExact(context, selection)) {
        ExactRecheck.LocalRejection -> io.github.ole.agentsdk.api.InvocationOutcome.LocalRejection(io.github.ole.agentsdk.api.InvocationCode.SELECTION_UNAVAILABLE)
        is ExactRecheck.Availability -> io.github.ole.agentsdk.api.InvocationOutcome.AvailabilityOrPolicy(fresh.code)
        is ExactRecheck.Confirmed -> AndroidInvocationBridge.invoke(context, selection, fresh.metadata, descriptor, arguments)
    }
}
