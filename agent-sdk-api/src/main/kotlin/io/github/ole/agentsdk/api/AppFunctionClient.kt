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
     * Returns a typed bounded page for an exact-filter query. Portable fakes deliberately have no
     * persistence authority, so their default is an empty first page with normalized metadata.
     */
    suspend fun diagnosticHistory(
        query: DiagnosticHistoryQuery,
    ): DiagnosticHistoryResult = DiagnosticHistoryResult.Page(
        records = emptyList(),
        query = query.normalized(),
    )

    /**
     * Source-compatible one-shot convenience viewport. It delegates through the typed paged seam;
     * invalid cursors cannot arise because this convenience always requests an empty first cursor.
     */
    suspend fun diagnosticHistory(
        limit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT,
    ): DiagnosticHistoryViewport = when (val result = diagnosticHistory(DiagnosticHistoryQuery(limit = limit))) {
        is DiagnosticHistoryResult.Page -> DiagnosticHistoryViewport(result.records, result.query.limit)
        DiagnosticHistoryResult.InvalidCursor -> DiagnosticHistoryViewport.empty(limit)
    }
}
