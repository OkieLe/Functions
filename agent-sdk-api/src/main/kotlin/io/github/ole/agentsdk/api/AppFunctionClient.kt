package io.github.ole.agentsdk.api

/**
 * Portable, fakeable Phase 12 discovery contract. Discovery is deliberately the only suspending
 * operation: selection and revalidation are local comparisons over caller-provided values.
 */
interface AppFunctionClient {
    suspend fun discover(packageName: String): DiscoveryResult

    fun select(descriptor: FunctionDescriptor): SelectionResult = selectDescriptor(descriptor)

    fun revalidate(
        selection: SelectedFunction,
        freshSnapshot: PackageSnapshot,
    ): RevalidationResult = revalidateSnapshot(selection, freshSnapshot)
}
