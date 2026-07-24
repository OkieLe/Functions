package io.github.ole.funcexplorer.catalog

import io.github.ole.funcexplorer.platform.AndroidIdentityGateway
import io.github.ole.funcexplorer.platform.AppFunctionGateway
import io.github.ole.funcexplorer.platform.ApplicationIdentityGateway
import io.github.ole.funcexplorer.platform.CatalogSearchResult
import kotlinx.coroutines.CancellationException

data class CatalogLoadFailure(
    val category: CatalogFailure,
    val remediation: String,
)

sealed interface CatalogLoadResult {
    data class Success(val snapshot: CatalogSnapshot) : CatalogLoadResult

    data class Failure(val failure: CatalogLoadFailure) : CatalogLoadResult
}

/**
 * Builds one coherent provider-neutral catalog from one unfiltered platform search.
 *
 * Prerequisites fail closed before discovery. A successful empty search is authoritative, while
 * every failed prerequisite or search remains distinct from empty success.
 */
class CatalogRepository(
    private val androidIdentityGateway: AndroidIdentityGateway,
    private val applicationIdentityGateway: ApplicationIdentityGateway,
    private val appFunctionGateway: AppFunctionGateway,
) {
    suspend fun load(): CatalogLoadResult {
        val supported = boundedRead { appFunctionGateway.isSupported() }
            ?: return failure(CatalogFailure.PLATFORM_ERROR)
        if (!supported) return failure(CatalogFailure.PLATFORM_ERROR)

        val permissionGranted = boundedRead { androidIdentityGateway.hasExecutionPermission() }
            ?: return failure(CatalogFailure.PLATFORM_ERROR)
        if (!permissionGranted) return failure(CatalogFailure.PERMISSION)

        val visibleServices = boundedRead {
            androidIdentityGateway.visibleAppFunctionServicePackages()
        } ?: return failure(CatalogFailure.PLATFORM_ERROR)
        if (visibleServices.isEmpty()) return failure(CatalogFailure.VISIBILITY)

        val search = try {
            appFunctionGateway.searchCatalog()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            return failure(CatalogFailure.PERMISSION)
        } catch (_: Exception) {
            return failure(CatalogFailure.PLATFORM_ERROR)
        }
        if (search is CatalogSearchResult.Failure) return failure(search.category)

        val functions = (search as CatalogSearchResult.Success).functions
        val labels = functions
            .asSequence()
            .map { it.key.packageName }
            .distinct()
            .associateWith(::labelOrPackage)

        val applications = functions
            .groupBy { it.key.packageName }
            .map { (packageName, packageFunctions) ->
                val label = labels.getValue(packageName)
                CatalogApplication(
                    label = label,
                    packageName = packageName,
                    functions = packageFunctions
                        .map { function ->
                            function.copy(
                                metadata = function.metadata.copy(applicationLabel = label),
                            )
                        }
                        .sortedBy { it.key.functionId },
                )
            }
            .sortedWith(compareBy(CatalogApplication::label, CatalogApplication::packageName))

        return CatalogLoadResult.Success(CatalogSnapshot(applications))
    }

    private fun labelOrPackage(packageName: String): String = try {
        applicationIdentityGateway.applicationLabel(packageName)
            .takeIf(String::isNotBlank)
            ?: packageName
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        packageName
    }

    private fun <T> boundedRead(read: () -> T): T? = try {
        read()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private fun failure(category: CatalogFailure): CatalogLoadResult.Failure =
        CatalogLoadResult.Failure(
            CatalogLoadFailure(
                category = category,
                remediation = when (category) {
                    CatalogFailure.PERMISSION ->
                        "Verify Explorer's restricted App Functions permission grant."
                    CatalogFailure.VISIBILITY ->
                        "Verify the scoped App Function service visibility policy."
                    CatalogFailure.STALE_METADATA ->
                        "Refresh after App Function metadata indexing is complete."
                    CatalogFailure.PLATFORM_ERROR ->
                        "Verify Android 16 App Functions support and retry discovery."
                },
            ),
        )
}
