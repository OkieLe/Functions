package io.github.ole.funcexplorer.catalog

data class CatalogApplicationProjection(
    val application: CatalogApplication,
    val isExpanded: Boolean,
)

data class CatalogProjection(
    val query: String,
    val applications: List<CatalogApplicationProjection>,
    val totalFunctionCount: Int,
    val isEmptyCatalog: Boolean,
    val hasNoMatches: Boolean,
)

/**
 * Pure local transforms over one immutable catalog snapshot.
 *
 * Filtering deliberately owns no platform or repository reference. Query text is treated as a
 * literal substring, and snapshot differences use stable function keys plus complete value
 * equality.
 */
object CatalogReducer {
    fun project(
        snapshot: CatalogSnapshot,
        query: String,
        collapsedPackages: Set<String> = emptySet(),
    ): CatalogProjection {
        val needle = query.trim()
        val totalFunctionCount = snapshot.applications.sumOf { it.functions.size }
        val filteredApplications = if (needle.isEmpty()) {
            snapshot.applications
        } else {
            snapshot.applications.mapNotNull { application ->
                val applicationMatches =
                    application.label.contains(needle, ignoreCase = true) ||
                        application.packageName.contains(needle, ignoreCase = true)
                val matchingFunctions = application.functions.filter { function ->
                    applicationMatches ||
                        function.key.functionId.contains(needle, ignoreCase = true) ||
                        function.metadata.description.matches(needle)
                }
                application.copy(functions = matchingFunctions)
                    .takeIf { matchingFunctions.isNotEmpty() }
            }
        }

        return CatalogProjection(
            query = query,
            applications = filteredApplications.map { application ->
                CatalogApplicationProjection(
                    application = application,
                    isExpanded =
                        needle.isNotEmpty() || application.packageName !in collapsedPackages,
                )
            },
            totalFunctionCount = totalFunctionCount,
            isEmptyCatalog = totalFunctionCount == 0,
            hasNoMatches =
                needle.isNotEmpty() &&
                    totalFunctionCount > 0 &&
                    filteredApplications.isEmpty(),
        )
    }

    fun diff(
        previous: CatalogSnapshot,
        current: CatalogSnapshot,
    ): CatalogDiff? {
        val previousByKey = previous.functionsByKey()
        val currentByKey = current.functionsByKey()
        val difference = CatalogDiff(
            added = currentByKey.keys - previousByKey.keys,
            removed = previousByKey.keys - currentByKey.keys,
            updated = (previousByKey.keys intersect currentByKey.keys)
                .filterTo(linkedSetOf()) { key ->
                    previousByKey.getValue(key) != currentByKey.getValue(key)
                },
        )
        return difference.takeUnless(CatalogDiff::isEmpty)
    }

    private fun CatalogSnapshot.functionsByKey(): Map<FunctionKey, CatalogFunction> =
        applications
            .asSequence()
            .flatMap { it.functions.asSequence() }
            .associateBy(CatalogFunction::key)

    private fun AdvertisedText.matches(needle: String): Boolean =
        this is AdvertisedText.Value && text.contains(needle, ignoreCase = true)
}
