package io.github.ole.funcexplorer.workflow

import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.ChosenFunction
import io.github.ole.agentsdk.api.ConfirmationSnapshot
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoveryOutcomeCode
import io.github.ole.agentsdk.api.DiscoverySession
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExplorerWorkflowViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun exactPackageFlowUsesIssuedDescriptorAndInvokesOnlyOnce() = runTest(dispatcher) {
        val descriptor = descriptor()
        val prepared = ScriptedPrepared(descriptor)
        val client = ScriptedClient(descriptor, prepared)
        val viewModel = ExplorerWorkflowViewModel(client, dispatcher)

        viewModel.updatePackageName("io.github.ole.todo")
        viewModel.discover()
        advanceUntilIdle()
        val discovered = viewModel.state.value as ExplorerWorkflowState.Discovered
        assertSame(descriptor, discovered.functions.single())
        assertEquals(1, client.discoverCalls)

        viewModel.select(discovered.functions.single())
        viewModel.updateTracerValue("Buy milk")
        assertTrue(viewModel.state.value is ExplorerWorkflowState.Editing)
        viewModel.prepare()
        assertTrue(viewModel.state.value is ExplorerWorkflowState.Review)

        viewModel.confirm()
        viewModel.confirm()
        advanceUntilIdle()

        assertEquals(1, prepared.invokeCalls)
        assertTrue(viewModel.state.value is ExplorerWorkflowState.Terminal)
        assertSame(descriptor, client.chosenDescriptor)
    }

    @Test
    fun editingEntryAndBackFromReviewDiscardIssuedAuthority() = runTest(dispatcher) {
        val descriptor = descriptor()
        val viewModel = ExplorerWorkflowViewModel(
            ScriptedClient(descriptor, ScriptedPrepared(descriptor)),
            dispatcher,
        )
        viewModel.updatePackageName("io.github.ole.todo")
        viewModel.discover()
        advanceUntilIdle()
        viewModel.select((viewModel.state.value as ExplorerWorkflowState.Discovered).functions.single())
        viewModel.updateTracerValue("value")
        viewModel.prepare()
        viewModel.backFromReview()
        assertTrue(viewModel.state.value is ExplorerWorkflowState.Editing)
        viewModel.updatePackageName("io.github.ole.other")
        assertTrue(viewModel.state.value is ExplorerWorkflowState.Entry)
        assertFalse(viewModel.canPrepare)
    }

    private fun descriptor() = FunctionDescriptor(
        packageName = "io.github.ole.todo",
        functionId = "createTodo",
        scope = FunctionScope.GLOBAL,
        enabledAtDiscovery = true,
        fingerprint = "a".repeat(64),
    )
}

private class ScriptedClient(
    private val descriptor: FunctionDescriptor,
    private val prepared: ScriptedPrepared,
) : AppFunctionSdkClient {
    var discoverCalls = 0
    var chosenDescriptor: FunctionDescriptor? = null

    override suspend fun discover(packageName: String): DiscoveryOutcome {
        discoverCalls++
        return DiscoveryOutcome.Discovered(object : DiscoverySession {
            override val snapshot = PackageSnapshot.create(packageName, listOf(descriptor))
            override fun choose(descriptor: FunctionDescriptor): SelectionOutcome {
                chosenDescriptor = descriptor
                return if (descriptor === this@ScriptedClient.descriptor) {
                    SelectionOutcome.Chosen(object : ChosenFunction {
                        override val descriptor = this@ScriptedClient.descriptor
                        override fun prepare(arguments: PortableValue.Object) = PreparationOutcome.Prepared(prepared)
                    })
                } else {
                    SelectionOutcome.NotIssued
                }
            }
        })
    }

    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) = Unit
    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery) = DiagnosticHistoryResult.Unavailable
    override suspend fun close() = Unit
}

private class ScriptedPrepared(descriptor: FunctionDescriptor) : PreparedInvocation {
    var invokeCalls = 0
    override val confirmation = ConfirmationSnapshot(descriptor, PortableValue.Object(mapOf("title" to PortableValue.StringValue("Buy milk"))))
    override suspend fun invoke(): InvocationOutcome {
        invokeCalls++
        return InvocationOutcome.Success(io.github.ole.agentsdk.api.ResultEnvelope.Empty)
    }
}
