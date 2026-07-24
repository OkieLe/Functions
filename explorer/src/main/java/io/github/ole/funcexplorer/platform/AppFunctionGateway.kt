package io.github.ole.funcexplorer.platform

import android.content.Context
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionDeniedException
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionNotSupportedException
import androidx.appfunctions.AppFunctionPermissionRequiredException
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.appfunctions.metadata.AppFunctionName
import io.github.ole.funcexplorer.smoke.SmokeContract
import io.github.ole.funcexplorer.smoke.SmokeDispatcher
import io.github.ole.funcexplorer.smoke.SmokeFailure
import io.github.ole.funcexplorer.smoke.SmokeGatewayOutcome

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
class AndroidXAppFunctionGateway(context: Context) : AppFunctionGateway, SmokeDispatcher {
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

    override suspend fun executeSmoke(): SmokeGatewayOutcome {
        val response = requireManager().executeAppFunction(
            ExecuteAppFunctionRequest(
                targetPackageName = SmokeContract.PACKAGE_NAME,
                functionIdentifier = SmokeContract.FUNCTION_ID,
                functionParameters = AppFunctionData.EMPTY,
            ),
        )
        return when (response) {
            is ExecuteAppFunctionResponse.Success -> SmokeGatewayOutcome.Success(
                response.returnValue.getStringOrNull(
                    ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE,
                ),
            )
            is ExecuteAppFunctionResponse.Error -> SmokeGatewayOutcome.Error(
                when (response.error) {
                    is AppFunctionDeniedException,
                    is AppFunctionPermissionRequiredException,
                    -> SmokeFailure.SECURITY_ERROR
                    is AppFunctionNotSupportedException -> SmokeFailure.UNSUPPORTED
                    else -> SmokeFailure.PROVIDER_ERROR
                },
            )
        }
    }

    private fun requireManager(): AppFunctionManager =
        checkNotNull(manager) { "App Functions support was not established." }
}
