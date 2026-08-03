package io.github.ole.agentsdk.android

import android.app.appfunctions.AppFunctionException
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/** Callback-driven proof that a completed dispatch is never retried or replayed by the SDK. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidInvocationNoRetryTest {
    @Test fun cancelledWaitCancelsSignalAndRecordsOneRedactedTerminalEvent() = runTest {
        ShadowLog.clear()
        val platform = TestInvocationPlatform()
        val client = clientFor(platform)
        val invocation = async { prepared(client).invoke() }
        yield()

        assertEquals(1, platform.calls)
        invocation.cancel()
        yield()

        assertTrue(invocation.isCancelled)
        assertEquals(1, platform.calls)
        assertTrue(checkNotNull(platform.signal).isCanceled)
        assertEquals(1, platform.terminalObservations.size)
        val observation = platform.terminalObservations.single()
        assertEquals(InvocationCode.CANCELLED_AFTER_DISPATCH, observation.outcomeCode)
        assertTrue(observation.recordId.isNotBlank())
        assertTrue(ShadowLog.getLogs().none { it.tag == "AgentSdkInvocation" && it.msg.startsWith("cancelled_wait ") })
    }

    @Test fun competingCallbacksKeepFirstTerminalOutcomeAndOneRequest() = runTest {
        val platform = TestInvocationPlatform()
        val client = clientFor(platform)
        val invocation = async { prepared(client).invoke() }
        yield()

        platform.succeed(successResponse())
        platform.fail(AppFunctionException.ERROR_SYSTEM_ERROR)

        val outcome = invocation.await() as InvocationOutcome.Success
        assertTrue(outcome.diagnosticCorrelationId.isNotBlank())
        assertEquals(outcome.diagnosticCorrelationId, platform.terminalObservations.single().recordId)
        assertEquals(1, platform.calls)
        assertEquals(0, platform.scheduler.scheduledCount)
    }

    @Test fun callbackDecodeFailureAfterDispatchIsUncertainAndDoesNotReplay() = runTest {
        val platform = TestInvocationPlatform().apply { forceDecodeFailure = true }
        val client = clientFor(platform)
        val invocation = async { prepared(client).invoke() }
        yield()

        platform.succeed(successResponse())

        val outcome = invocation.await() as InvocationOutcome.UncertainAfterDispatch
        assertEquals(InvocationCode.RESPONSE_DECODE_FAILURE, outcome.code)
        assertTrue(outcome.diagnosticCorrelationId.isNotBlank())
        assertEquals(1, platform.calls)
        assertEquals(0, platform.scheduler.scheduledCount)
    }

    @Test fun watchdogWaitsExactlyThirtySecondsThenSuppressesLateCallback() = runTest {
        ShadowLog.clear()
        val platform = TestInvocationPlatform()
        val client = clientFor(platform)
        val invocation = async { prepared(client).invoke() }
        yield()

        platform.advanceBy(29_999)
        yield()
        assertFalse(invocation.isCompleted)
        assertEquals(1, platform.scheduler.scheduledCount)
        assertTrue(ShadowLog.getLogs().none { it.tag == "AgentSdkInvocation" })

        platform.advanceBy(1)
        val outcome = invocation.await() as InvocationOutcome.UncertainAfterDispatch
        assertEquals(InvocationCode.TERMINAL_TIMEOUT, outcome.code)
        assertTrue(outcome.diagnosticCorrelationId.isNotBlank())
        assertEquals(0, platform.scheduler.scheduledCount)
        platform.succeed(successResponse())
        assertEquals(1, platform.calls)
        assertTrue(ShadowLog.getLogs().none { it.tag == "AgentSdkInvocation" })
    }

    @Test fun onlyLaterExplicitInvocationProducesSecondRequestAfterProviderFailureUncertaintyOrCancelledWait() = runTest {
        enumValues<FirstTerminal>().forEach { terminal ->
            val platform = TestInvocationPlatform()
            val client = clientFor(platform)
            val first = async { prepared(client).invoke() }
            yield()
            when (terminal) {
                FirstTerminal.PROVIDER_FAILURE -> platform.fail(AppFunctionException.ERROR_SYSTEM_ERROR)
                FirstTerminal.UNCERTAIN_TIMEOUT -> platform.advanceBy(30_000)
                FirstTerminal.CANCELLED_WAITER -> {
                    first.cancel()
                    platform.succeed(successResponse())
                    yield()
                    assertTrue(first.isCancelled)
                }
            }
            if (terminal != FirstTerminal.CANCELLED_WAITER) first.await()
            assertEquals(1, platform.calls)

            val second = async { prepared(client).invoke() }
            yield()
            assertEquals(2, platform.calls)
            platform.succeed(successResponse())
            assertTrue(second.await() is InvocationOutcome.Success)
        }
    }

    @Test fun staleExactEvidenceConsumesPreparedAuthorityWithoutRetryOrRediscovery() = runTest {
        listOf(
            "disappearance",
            "duplicate evidence",
            "malformed evidence",
            "identity mismatch",
            "schema mismatch",
            "enabled-state mismatch",
            "scope mismatch",
        ).forEach {
            val platform = TestInvocationPlatform().apply { fresh = ExactRecheck.Stale }
            val prepared = prepared(clientFor(platform))

            val first = prepared.invoke() as InvocationOutcome.LocalRejection
            val second = prepared.invoke() as InvocationOutcome.LocalRejection

            assertEquals(InvocationCode.STALE_SELECTION, first.code)
            assertEquals(InvocationCode.PREPARED_CALL_UNAVAILABLE, second.code)
            assertEquals(1, platform.rechecks)
            assertEquals(0, platform.calls)
            assertEquals(null, platform.packageName)
            assertEquals(null, platform.functionId)
        }
    }

    @Test fun concurrentPreparedCallsHaveOneCoordinatorPathAndOneUnavailableOutcome() = runTest {
        val platform = TestInvocationPlatform()
        val prepared = prepared(clientFor(platform))

        val first = async { prepared.invoke() }
        yield()
        val second = async { prepared.invoke() }

        assertEquals(InvocationCode.PREPARED_CALL_UNAVAILABLE, (second.await() as InvocationOutcome.LocalRejection).code)
        assertEquals(1, platform.calls)
        platform.succeed(successResponse())
        assertTrue(first.await() is InvocationOutcome.Success)
        assertEquals(1, platform.calls)
    }

    @Test fun unknownProviderErrorIsClosedAndDoesNotReuseProviderMessage() {
        val outcome = AndroidInvocationBridge.providerFailureForCode(-999)
        assertEquals(InvocationCode.PROVIDER_UNKNOWN, outcome.code)
        assertEquals("The provider returned an unrecognized terminal error", outcome.message)
        assertFalse(outcome.message.contains("sentinel-provider-message"))
        assertEquals(InvocationCode.POST_DISPATCH_EXCEPTION, AndroidInvocationBridge.postDispatchException().code)
    }

    @Test fun synchronousExecutionFailureIsUncertainCorrelatedAndNeverReplayed() = runTest {
        val platform = TestInvocationPlatform().apply { throwBeforeReturn = true }
        val invocation = async { prepared(clientFor(platform)).invoke() }
        yield()

        val outcome = invocation.await() as InvocationOutcome.UncertainAfterDispatch
        assertEquals(InvocationCode.POST_DISPATCH_EXCEPTION, outcome.code)
        assertTrue(outcome.diagnosticCorrelationId.isNotBlank())
        assertEquals(outcome.diagnosticCorrelationId, platform.terminalObservations.single().recordId)
        assertEquals(1, platform.calls)
    }

    private suspend fun prepared(client: AppFunctionSdkClient): PreparedInvocation {
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(descriptor) as SelectionOutcome.Chosen).function
        return (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
    }

    private fun clientFor(platform: TestInvocationPlatform) = AppFunctionSdk.createStaged(
        androidx.test.core.app.ApplicationProvider.getApplicationContext(), platform,
    ) { AndroidInvocationTestDiscovery(DiscoveryResult.Success(io.github.ole.agentsdk.api.PackageSnapshot.create("com.example.target", listOf(descriptor), emptyList())), mapOf(descriptor to TestInvocationPlatform.metadata())) }

    private fun successResponse() = ExecuteAppFunctionResponse(
        GenericDocument.Builder<GenericDocument.Builder<*>>("namespace", "id", "schema").build(),
    )

    private companion object {
        val descriptor = FunctionDescriptor.fromContract(
            CallableContract("com.example.target", "create", FunctionScope.GLOBAL, true, CallableMetadata()),
        )
    }

    private enum class FirstTerminal { PROVIDER_FAILURE, UNCERTAIN_TIMEOUT, CANCELLED_WAITER }
}
