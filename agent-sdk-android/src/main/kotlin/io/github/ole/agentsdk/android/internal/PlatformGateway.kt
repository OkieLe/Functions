package io.github.ole.agentsdk.android.internal

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.api.FunctionScope
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

internal enum class PackageEvidence { ConfirmedPresent, ConfirmedAbsent, ConfirmedVisibilityRestricted, AmbiguousUnavailable }

internal data class RawFunction(
    val packageName: String,
    val functionId: String,
    val enabled: Boolean = true,
    val metadata: AppFunctionMetadata? = null,
)

internal data class PlatformScope(val packageName: String, val functionId: String, val scope: FunctionScope)

/** Quarantines AndroidX and framework discovery calls from the portable client. */
internal interface PlatformGateway {
    val apiLevel: Int
    fun discoverySupport(): Boolean
    fun packageEvidence(packageName: String): PackageEvidence
    suspend fun searchPackage(packageName: String): List<RawFunction>
    suspend fun platformScopes(packageName: String): List<PlatformScope>
}

private class AndroidPlatformGateway(private val context: Context) : PlatformGateway {
    private val manager: AppFunctionManager? by lazy { AppFunctionManager.getInstance(context) }
    override val apiLevel: Int get() = Build.VERSION.SDK_INT

    override fun discoverySupport(): Boolean = manager != null

    override fun packageEvidence(packageName: String): PackageEvidence = try {
        // A denied query is evidence of a visibility restriction, not proof of absence.
        if (Build.VERSION.SDK_INT >= 36 && !context.packageManager.canPackageQuery(context.packageName, packageName)) {
            PackageEvidence.ConfirmedVisibilityRestricted
        } else {
            context.packageManager.getApplicationInfo(packageName, 0)
            PackageEvidence.ConfirmedPresent
        }
    } catch (_: PackageManager.NameNotFoundException) {
        // The query check above succeeded, so this is a package-manager absence result.
        PackageEvidence.ConfirmedAbsent
    } catch (_: SecurityException) {
        PackageEvidence.AmbiguousUnavailable
    } catch (_: RuntimeException) {
        PackageEvidence.AmbiguousUnavailable
    }

    override suspend fun searchPackage(packageName: String): List<RawFunction> {
        val found = requireNotNull(manager) { "App Functions discovery is unavailable" }
            .searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(packageName)))
        // Defence in depth: never admit a provider response outside the requested package.
        return found.asSequence()
            .filter { it.packageName == packageName }
            .map { RawFunction(it.packageName, it.id, it.isEnabled, it) }
            .toList()
    }

    override suspend fun platformScopes(packageName: String): List<PlatformScope> {
        // API 36 must never enter this path; standard service declarations are global there.
        if (apiLevel < 37) return emptyList()
        return Api37ScopeReader.search(context, packageName)
    }
}

/** Kotlin-only implementation wiring; Java consumers cannot use this synthetic minting seam. */
@JvmSynthetic
internal fun platformGatewayFor(context: Context): PlatformGateway = AndroidPlatformGateway(context)

/** Kept in an API-guarded object so API 37 metadata never becomes an API 36 fallback. */
@RequiresApi(37)
private object Api37ScopeReader {
    suspend fun search(context: Context, packageName: String): List<PlatformScope> = suspendCancellableCoroutine { continuation ->
        val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java)
        val spec = android.app.appfunctions.AppFunctionSearchSpec.Builder().setPackageNames(setOf(packageName)).build()
        manager.searchAppFunctions(spec, Runnable::run, object : OutcomeReceiver<List<android.app.appfunctions.AppFunctionMetadata>, Exception> {
            override fun onResult(result: List<android.app.appfunctions.AppFunctionMetadata>) {
                continuation.resume(result.filter { it.name.packageName == packageName }.map {
                    PlatformScope(it.name.packageName, it.name.functionIdentifier, when (it.scope) {
                        android.app.appfunctions.AppFunctionMetadata.SCOPE_GLOBAL -> FunctionScope.GLOBAL
                        android.app.appfunctions.AppFunctionMetadata.SCOPE_ACTIVITY -> FunctionScope.ACTIVITY
                        else -> FunctionScope.UNKNOWN
                    })
                })
            }
            override fun onError(error: Exception) = continuation.resumeWithException(error)
        })
    }
}
