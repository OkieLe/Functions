package io.github.ole.agentsdk.api

/**
 * Portable, fakeable Phase 12 discovery contract. Discovery is deliberately the only suspending
 * operation: selection and revalidation are local comparisons over caller-provided values.
 */
interface AppFunctionClient {
    suspend fun discover(packageName: String): DiscoveryResult

    fun select(snapshot: PackageSnapshot, descriptor: FunctionDescriptor): SelectionResult =
        io.github.ole.agentsdk.api.select(snapshot, descriptor)

    fun revalidate(
        selection: SelectedFunction,
        freshSnapshot: PackageSnapshot,
    ): RevalidationResult = revalidateSnapshot(selection, freshSnapshot)
}
