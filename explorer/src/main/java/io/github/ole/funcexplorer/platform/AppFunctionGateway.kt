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
import io.github.ole.funcexplorer.catalog.CatalogFailure
import io.github.ole.funcexplorer.catalog.CatalogFunction
import io.github.ole.funcexplorer.catalog.MetadataNormalizer
import io.github.ole.funcexplorer.smoke.SmokeContract
import io.github.ole.funcexplorer.smoke.SmokeDispatcher
import io.github.ole.funcexplorer.smoke.SmokeFailure
import io.github.ole.funcexplorer.smoke.SmokeGatewayOutcome
import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.forms.FormSchema
import io.github.ole.funcexplorer.invocation.InvocationResultNode
import io.github.ole.funcexplorer.invocation.InvocationResultNormalizer

interface AppFunctionGateway {
    fun isSupported(): Boolean

    suspend fun searchCatalog(): CatalogSearchResult

    suspend fun hasTargetMetadata(
        packageName: String,
        functionIdentifier: String,
    ): Boolean

    suspend fun isTargetEnabled(
        packageName: String,
        functionIdentifier: String,
    ): Boolean

    suspend fun execute(
        packageName: String,
        functionIdentifier: String,
        schema: FormSchema,
        arguments: CanonicalArguments,
    ): AppFunctionExecutionResult = AppFunctionExecutionResult.Failure
}

sealed interface AppFunctionExecutionResult {
    data class Success(val result: InvocationResultNode) : AppFunctionExecutionResult
    data object Failure : AppFunctionExecutionResult
}

sealed interface CatalogSearchResult {
    data class Success(val functions: List<CatalogFunction>) : CatalogSearchResult

    data class Failure(val category: CatalogFailure) : CatalogSearchResult
}

/**
 * Contains the preview AndroidX App Functions surface so it cannot leak into readiness or UI code.
 */
class AndroidXAppFunctionGateway(
    context: Context,
    private val metadataNormalizer: MetadataNormalizer = MetadataNormalizer(),
) : AppFunctionGateway, SmokeDispatcher {
    private val manager = AppFunctionManager.getInstance(context.applicationContext)

    override fun isSupported(): Boolean = manager != null

    override suspend fun searchCatalog(): CatalogSearchResult = try {
        val metadata = requireManager().searchAppFunctions(AppFunctionSearchSpec())
        CatalogSearchResult.Success(
            metadata.map { source ->
                metadataNormalizer.normalize(source, source.packageName)
            },
        )
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (_: SecurityException) {
        CatalogSearchResult.Failure(CatalogFailure.PERMISSION)
    } catch (error: Exception) {
        CatalogSearchResult.Failure(error.toCatalogFailure())
    }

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

    override suspend fun execute(
        packageName: String,
        functionIdentifier: String,
        schema: FormSchema,
        arguments: CanonicalArguments,
    ): AppFunctionExecutionResult {
        val metadata = requireManager().searchAppFunctions(
            AppFunctionSearchSpec(
                packageNames = setOf(packageName),
                functionNames = setOf(AppFunctionName(packageName, functionIdentifier)),
            ),
        ).firstOrNull { it.packageName == packageName && it.id == functionIdentifier }
            ?: return AppFunctionExecutionResult.Failure
        val serialized = io.github.ole.funcexplorer.forms.AppFunctionArgumentSerializer.serialize(
            schema = schema,
            arguments = arguments,
            parameters = metadata.parameters,
            components = metadata.components,
        )
        val data = (serialized as? io.github.ole.funcexplorer.forms.ArgumentSerializationResult.Success)?.data
            ?: return AppFunctionExecutionResult.Failure
        return when (val response = requireManager().executeAppFunction(
            ExecuteAppFunctionRequest(
                targetPackageName = packageName,
                functionIdentifier = functionIdentifier,
                functionParameters = data,
            ),
        )) {
            is ExecuteAppFunctionResponse.Success -> AppFunctionExecutionResult.Success(
                InvocationResultNormalizer().normalize(
                    AppFunctionDataResultDecoder().decode(response.returnValue),
                ),
            )
            is ExecuteAppFunctionResponse.Error -> AppFunctionExecutionResult.Failure
        }
    }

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

    /**
     * AppSearch is an implementation dependency of alpha10 rather than a public compile
     * dependency. Keep its result-code interpretation inside this preview gateway without adding
     * AppSearch to Explorer's dependency surface.
     */
    private fun Throwable.toCatalogFailure(): CatalogFailure {
        if (javaClass.name != APP_SEARCH_EXCEPTION) return CatalogFailure.PLATFORM_ERROR
        val resultCode = runCatching {
            javaClass.getMethod("getResultCode").invoke(this) as? Int
        }.getOrNull()
        return when (resultCode) {
            APP_SEARCH_SECURITY_ERROR,
            APP_SEARCH_DENIED,
            -> CatalogFailure.PERMISSION
            APP_SEARCH_NOT_FOUND,
            APP_SEARCH_INVALID_SCHEMA,
            -> CatalogFailure.STALE_METADATA
            else -> CatalogFailure.PLATFORM_ERROR
        }
    }

    private companion object {
        const val APP_SEARCH_EXCEPTION = "androidx.appsearch.exceptions.AppSearchException"
        const val APP_SEARCH_NOT_FOUND = 6
        const val APP_SEARCH_INVALID_SCHEMA = 7
        const val APP_SEARCH_SECURITY_ERROR = 8
        const val APP_SEARCH_DENIED = 9
    }
}
