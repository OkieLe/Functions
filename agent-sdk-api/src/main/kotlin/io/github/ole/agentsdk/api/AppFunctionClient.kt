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

    /**
     * Portable preflight seam. Production clients override this after resolving their private
     * selection witness; custom discovery fakes remain source-compatible until they opt in.
     */
    fun validateArguments(
        selection: SelectedFunction,
        arguments: PortableValue.Object,
    ): ArgumentPreflightResult = ArgumentPreflightResult.Unavailable

    /**
     * Explicit, portable invocation seam. Custom discovery fakes retain source compatibility and
     * cannot acquire Android dispatch authority through this default.
     */
    suspend fun invoke(
        selection: SelectedFunction,
        arguments: PortableValue.Object,
    ): InvocationOutcome = InvocationOutcome.SystemFailure()

    /**
     * Replaces prospective diagnostics configuration. Portable fakes deliberately retain this
     * no-op default because they have no persistence authority.
     */
    fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) = Unit

    /**
     * Returns one bounded history viewport. Non-positive limits normalize to 20 and values above
     * 100 normalize to 100; the default fake intentionally has no diagnostic history.
     */
    suspend fun diagnosticHistory(
        limit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT,
    ): DiagnosticHistoryViewport = DiagnosticHistoryViewport.empty(limit)
}
