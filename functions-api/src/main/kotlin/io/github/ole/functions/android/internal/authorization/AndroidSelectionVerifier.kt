package io.github.ole.functions.android.internal.authorization

import android.app.appfunctions.AppFunctionName
import android.app.appfunctions.AppFunctionState
import android.content.Context
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import io.github.ole.functions.android.internal.discovery.AndroidDiscoveryPlatformSupport
import io.github.ole.functions.android.internal.discovery.AndroidMetadataNormalizer
import io.github.ole.functions.android.internal.discovery.PackageEvidence
import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.invocation.InvocationCode
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

internal sealed interface ExactRecheck {
    data object Confirmed : ExactRecheck
    data class Availability(val code: InvocationCode) : ExactRecheck
    /** Fresh evidence is not exact enough to authorize the issued target. */
    data object Stale : ExactRecheck
}

/** Verifies fresh evidence for an issued selection; it never discovers a replacement target. */
internal object AndroidSelectionVerifier {
    suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck {
        val manager = AppFunctionManager.getInstance(context) ?: return ExactRecheck.Availability(InvocationCode.UNSUPPORTED_PLATFORM)
        when (AndroidDiscoveryPlatformSupport.packageEvidence(context, selection.packageName)) {
            PackageEvidence.ConfirmedAbsent, PackageEvidence.ConfirmedVisibilityRestricted, PackageEvidence.AmbiguousUnavailable ->
                return ExactRecheck.Availability(InvocationCode.PACKAGE_UNAVAILABLE)
            PackageEvidence.ConfirmedPresent -> Unit
        }
        return try {
            val matches = manager.searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(selection.packageName)))
                .filter { it.packageName == selection.packageName && it.id == selection.functionId }
            if (matches.size != 1) return ExactRecheck.Stale
            val scope = if (Build.VERSION.SDK_INT >= 37) {
                val scopes = AndroidDiscoveryPlatformSupport.platformScopes(context, selection.packageName)[selection.packageName to selection.functionId].orEmpty().distinct()
                if (scopes.size != 1 || scopes.single() != selection.scope) return ExactRecheck.Stale
                scopes.single()
            } else FunctionScope.GLOBAL
            val fresh = AndroidMetadataNormalizer().normalize(matches.single(), scope)
            if (fresh.packageName != selection.packageName || fresh.functionId != selection.functionId ||
                fresh.scope != selection.scope || fresh.enabledAtDiscovery != selection.enabledAtIssue ||
                fresh.fingerprint != selection.fingerprint
            ) return ExactRecheck.Stale
            if (Build.VERSION.SDK_INT >= 37) {
                val enabled = Api37StateReader.enabled(context, selection) ?: return ExactRecheck.Stale
                if (enabled != selection.enabledAtIssue || enabled != fresh.enabledAtDiscovery) return ExactRecheck.Stale
            }
            ExactRecheck.Confirmed
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            ExactRecheck.Availability(InvocationCode.EXECUTION_NOT_PERMITTED)
        } catch (_: Throwable) {
            ExactRecheck.Availability(InvocationCode.PACKAGE_UNAVAILABLE)
        }
    }

    /** API 37 exposes current enabled state, but no stable per-function version token. */
    @RequiresApi(37)
    private object Api37StateReader {
        suspend fun enabled(context: Context, selection: IssuedSelection): Boolean? = suspendCancellableCoroutine { continuation ->
            val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java)
            val name = AppFunctionName(selection.packageName, selection.functionId)
            manager.getAppFunctionStates(listOf(name), Runnable::run, object : OutcomeReceiver<List<AppFunctionState>, Exception> {
                override fun onResult(result: List<AppFunctionState>) {
                    val matches = result.filter {
                        it.functionName.packageName == selection.packageName && it.functionName.functionIdentifier == selection.functionId
                    }
                    continuation.resume(matches.singleOrNull()?.isEnabled)
                }
                override fun onError(error: Exception) = continuation.resume(null)
            })
        }
    }
}
