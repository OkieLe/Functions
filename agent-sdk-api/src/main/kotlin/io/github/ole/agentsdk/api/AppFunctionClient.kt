package io.github.ole.agentsdk.api

/**
 * Portable, fakeable Phase 12 contract. D-04 deliberately makes this client, rather than a
 * public structural helper, the authority that decides whether a discovery can select.
 */
interface AppFunctionClient {
    suspend fun discover(packageName: String): DiscoveryResult

    fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult

    fun revalidate(
        selection: SelectedFunction,
        freshSnapshot: PackageSnapshot,
    ): RevalidationResult = revalidateSnapshot(selection, freshSnapshot)
}
