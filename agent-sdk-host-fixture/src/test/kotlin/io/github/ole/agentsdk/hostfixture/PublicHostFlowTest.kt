package io.github.ole.agentsdk.hostfixture

import io.github.ole.agentsdk.api.AppFunctionClient
import io.github.ole.agentsdk.api.ArgumentPreflightResult
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticRecord
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.ResultEnvelope
import io.github.ole.agentsdk.api.SelectedFunction
import io.github.ole.agentsdk.api.SelectionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicHostFlowTest {
    @Test
    fun hostOwnedFlowDiscoversSelectsConfirmsAndInvokesExactlyOnce() = runTest {
        val client = PublicHostFake()
        val host = HostFlow(client)

        val discovery = host.discover("io.github.example.provider")
        assertEquals(HostScreen.Descriptors, discovery)
        val selected = host.select(host.descriptor)
        assertEquals(HostScreen.Confirmation, selected)

        val rendered = host.confirmAndInvoke(PortableValue.Object(mapOf("title" to PortableValue.StringValue("Buy milk"))))

        assertEquals(HostScreen.Invocation(InvocationCode.SUCCESS), rendered)
        assertEquals(1, client.validateCount)
        assertEquals(1, client.invokeCount)
    }

    @Test
    fun hostRendersEveryClosedInvocationOutcomeWithoutRetrying() = runTest {
        terminalOutcomes().forEach { outcome ->
            val client = PublicHostFake(invocationOutcome = outcome)
            val host = HostFlow(client)
            host.discover("io.github.example.provider")
            host.select(host.descriptor)

            val rendered = host.confirmAndInvoke(PortableValue.Object(emptyMap()))

            assertEquals(HostScreen.Invocation(outcome.code), rendered)
            assertEquals("Each confirmed action makes one attempt", 1, client.invokeCount)
        }
    }

    @Test
    fun hostOwnsExplicitDiagnosticsPolicyAndTypedHistoryViewport() = runTest {
        val client = PublicHostFake()
        val host = HostFlow(client)
        val filters = DiagnosticHistoryQuery(packageName = "io.github.example.provider", limit = 10)

        host.enableBoundedCapture()
        val page = host.history(filters)

        assertTrue(client.configuration.captureEnabled)
        assertEquals(1024, client.configuration.sharedPayloadByteLimit)
        assertEquals(HostScreen.History(records = listOf(client.record), nextCursor = "next"), page)

        client.historyResult = DiagnosticHistoryResult.InvalidCursor
        val restarted = host.history(filters.copy(cursor = "stale"))

        assertEquals(HostScreen.HistoryRestart(filters.copy(cursor = null)), restarted)
        assertEquals(filters.copy(cursor = null), client.historyQueries.last())
    }

    private fun terminalOutcomes(): List<InvocationOutcome> = listOf(
        InvocationOutcome.Success(ResultEnvelope()),
        InvocationOutcome.LocalRejection(InvocationCode.ARGUMENT_REJECTED),
        InvocationOutcome.AvailabilityOrPolicy(InvocationCode.TARGET_UNAVAILABLE),
        InvocationOutcome.ProviderFailure(),
        InvocationOutcome.SystemFailure(),
        InvocationOutcome.UncertainAfterDispatch(),
    )
}

private class HostFlow(private val client: AppFunctionClient) {
    lateinit var descriptor: FunctionDescriptor
        private set
    private lateinit var discovery: DiscoveryResult.Success
    private var selection: SelectedFunction? = null

    suspend fun discover(packageName: String): HostScreen = when (val result = client.discover(packageName)) {
        is DiscoveryResult.Success -> {
            discovery = result
            descriptor = result.snapshot.functions.single()
            HostScreen.Descriptors
        }
        else -> HostScreen.DiscoveryFailure(result.code.name)
    }

    fun select(chosenByUser: FunctionDescriptor): HostScreen = when (val result = client.select(discovery, chosenByUser)) {
        is SelectionResult.Selected -> {
            selection = result.selection
            HostScreen.Confirmation
        }
        else -> HostScreen.SelectionFailure(result::class.simpleName.orEmpty())
    }

    suspend fun confirmAndInvoke(arguments: PortableValue.Object): HostScreen {
        val confirmedSelection = checkNotNull(selection)
        if (client.validateArguments(confirmedSelection, arguments) != ArgumentPreflightResult.Accepted) {
            return HostScreen.PreflightFailure
        }
        return HostScreen.Invocation(client.invoke(confirmedSelection, arguments).code)
    }

    fun enableBoundedCapture() {
        client.updateDiagnosticsConfiguration(
            DiagnosticsConfiguration(captureEnabled = true, sharedPayloadByteLimit = 1024),
        )
    }

    suspend fun history(query: DiagnosticHistoryQuery): HostScreen = when (val result = client.diagnosticHistory(query)) {
        is DiagnosticHistoryResult.Page -> HostScreen.History(result.records, result.nextCursor)
        DiagnosticHistoryResult.InvalidCursor -> {
            val restart = query.copy(cursor = null)
            client.diagnosticHistory(restart)
            HostScreen.HistoryRestart(restart)
        }
    }
}

private sealed interface HostScreen {
    data object Descriptors : HostScreen
    data object Confirmation : HostScreen
    data object PreflightFailure : HostScreen
    data class DiscoveryFailure(val code: String) : HostScreen
    data class SelectionFailure(val reason: String) : HostScreen
    data class Invocation(val code: InvocationCode) : HostScreen
    data class History(val records: List<DiagnosticRecord>, val nextCursor: String?) : HostScreen
    data class HistoryRestart(val query: DiagnosticHistoryQuery) : HostScreen
}

private class PublicHostFake(
    private val invocationOutcome: InvocationOutcome = InvocationOutcome.Success(ResultEnvelope()),
) : AppFunctionClient {
    val descriptor = FunctionDescriptor(
        packageName = "io.github.example.provider",
        functionId = "createTodo",
        scope = FunctionScope.GLOBAL,
        enabledAtDiscovery = true,
        fingerprint = "a".repeat(64),
    )
    val record = DiagnosticRecord(
        recordId = "record-1",
        packageName = descriptor.packageName,
        functionId = descriptor.functionId,
        scope = FunctionScope.GLOBAL,
        outcomeCategory = DiagnosticOutcomeCategory.Success,
        outcomeCode = InvocationCode.SUCCESS,
        terminalCompletedAtEpochMillis = 1L,
        providerOrExceptionDetailAvailable = false,
    )
    var configuration = DiagnosticsConfiguration()
    var historyResult: DiagnosticHistoryResult = DiagnosticHistoryResult.Page(
        records = listOf(record),
        query = DiagnosticHistoryQuery(packageName = descriptor.packageName, limit = 10),
        nextCursor = "next",
    )
    val historyQueries = mutableListOf<DiagnosticHistoryQuery>()
    var validateCount = 0
    var invokeCount = 0

    override suspend fun discover(packageName: String): DiscoveryResult = DiscoveryResult.Success(
        PackageSnapshot.create(packageName, listOf(descriptor)),
    )

    override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult =
        if (snapshot.snapshot.functions.contains(descriptor)) {
            SelectionResult.Selected(SelectedFunction(descriptor.packageName, descriptor.functionId, descriptor.scope, descriptor.fingerprint))
        } else {
            SelectionResult.NotInSnapshot
        }

    override fun validateArguments(selection: SelectedFunction, arguments: PortableValue.Object): ArgumentPreflightResult {
        validateCount += 1
        return ArgumentPreflightResult.Accepted
    }

    override suspend fun invoke(selection: SelectedFunction, arguments: PortableValue.Object): InvocationOutcome {
        invokeCount += 1
        return invocationOutcome
    }

    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) {
        this.configuration = configuration
    }

    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        historyQueries += query
        return historyResult
    }
}
