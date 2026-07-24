package io.github.ole.funcexplorer.platform

import android.content.Context
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.metadata.AppFunctionName

interface AppFunctionGateway {
    fun isSupported(): Boolean

    suspend fun hasTargetMetadata(
        packageName: String,
        functionIdentifier: String,
    ): Boolean

    suspend fun isTargetEnabled(
        packageName: String,
        functionIdentifier: String,
    ): Boolean
}

/**
 * Contains the preview AndroidX App Functions surface so it cannot leak into readiness or UI code.
 */
class AndroidXAppFunctionGateway(context: Context) : AppFunctionGateway {
    private val manager = AppFunctionManager.getInstance(context.applicationContext)

    override fun isSupported(): Boolean = manager != null

    override suspend fun hasTargetMetadata(
        packageName: String,
        functionIdentifier: String,
    ): Boolean {
        val searchSpec = AppFunctionSearchSpec(
            packageNames = setOf(packageName),
            functionNames = setOf(
                AppFunctionName(
                    packageName = packageName,
                    functionIdentifier = functionIdentifier,
                ),
            ),
        )
        return requireManager().searchAppFunctions(searchSpec).any {
            it.packageName == packageName && it.id == functionIdentifier
        }
    }

    override suspend fun isTargetEnabled(
        packageName: String,
        functionIdentifier: String,
    ): Boolean = requireManager().isAppFunctionEnabled(packageName, functionIdentifier)

    private fun requireManager(): AppFunctionManager =
        checkNotNull(manager) { "App Functions support was not established." }
}
