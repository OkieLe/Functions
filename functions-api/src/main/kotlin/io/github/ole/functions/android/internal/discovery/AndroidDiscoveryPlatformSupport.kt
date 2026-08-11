package io.github.ole.functions.android.internal.discovery

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import io.github.ole.functions.api.discovery.FunctionScope
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

internal enum class PackageEvidence { ConfirmedPresent, ConfirmedAbsent, ConfirmedVisibilityRestricted, AmbiguousUnavailable }

/** Shared Android package and scope evidence used by discovery and exact selection verification. */
internal object AndroidDiscoveryPlatformSupport {
    fun packageEvidence(context: Context, packageName: String): PackageEvidence = try {
        if (Build.VERSION.SDK_INT >= 36 && !context.packageManager.canPackageQuery(context.packageName, packageName)) {
            PackageEvidence.ConfirmedVisibilityRestricted
        } else {
            context.packageManager.getApplicationInfo(packageName, 0)
            PackageEvidence.ConfirmedPresent
        }
    } catch (_: PackageManager.NameNotFoundException) {
        PackageEvidence.ConfirmedAbsent
    } catch (_: SecurityException) {
        PackageEvidence.AmbiguousUnavailable
    } catch (_: RuntimeException) {
        PackageEvidence.AmbiguousUnavailable
    }

    suspend fun platformScopes(context: Context, packageName: String): Map<Pair<String, String>, List<FunctionScope>> =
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
