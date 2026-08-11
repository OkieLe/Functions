package io.github.ole.functions.android

import android.app.appfunctions.AppFunctionException
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import androidx.test.core.app.ApplicationProvider
import io.github.ole.functions.api.discovery.DiscoveryOutcome
import io.github.ole.functions.api.invocation.InvocationCode
import io.github.ole.functions.api.invocation.InvocationOutcome
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.preparation.PreparationOutcome
import io.github.ole.functions.api.selection.SelectionOutcome
import io.github.ole.functions.android.internal.authorization.IssuedSelection
import io.github.ole.functions.android.internal.invocation.AndroidArgumentCodec
import io.github.ole.functions.android.internal.invocation.AndroidInvocationBridge
import io.github.ole.functions.api.discovery.FunctionScope
import android.app.appfunctions.ExecuteAppFunctionRequest
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import kotlinx.coroutines.async
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Tests drive the private implementation only through [TestInvocationPlatform]'s test-source reflection. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidInvocationNoRetryTest {
    @Test fun releaseOutcomeCodesRemainClosedAndDocumented() {
        assertEquals(
            setOf(
                InvocationCode.SUCCESS,
                InvocationCode.PREPARED_CALL_UNAVAILABLE,
                InvocationCode.SELECTION_UNAVAILABLE,
                InvocationCode.STALE_SELECTION,
                InvocationCode.ARGUMENT_REJECTED,
                InvocationCode.TARGET_UNAVAILABLE,
                InvocationCode.UNSUPPORTED_PLATFORM,
                InvocationCode.EXECUTION_NOT_PERMITTED,
                InvocationCode.PACKAGE_UNAVAILABLE,
                InvocationCode.TARGET_DISABLED,
                InvocationCode.PROVIDER_UNKNOWN,
                InvocationCode.PROVIDER_PERMISSION_REQUIRED,
                InvocationCode.PROVIDER_NOT_SUPPORTED,
                InvocationCode.PROVIDER_ERROR_UNKNOWN,
                InvocationCode.PRE_DISPATCH_SYSTEM_ERROR,
                InvocationCode.POST_DISPATCH_EXCEPTION,
                InvocationCode.TERMINAL_TIMEOUT,
                InvocationCode.RESPONSE_DECODE_FAILURE,
                InvocationCode.CANCELLED_BEFORE_DISPATCH,
                InvocationCode.CANCELLED_AFTER_DISPATCH,
            ),
            InvocationCode.entries.toSet(),
        )
    }

    @Test fun cancelledWaitCancelsSignalAndRecordsOneTerminalEvent() = runTest {
        val platform = TestInvocationPlatform()
        val invocation = async { prepared(platform).invoke() }
        yield()
        invocation.cancel(); yield()
        assertTrue(invocation.isCancelled)
        assertEquals(1, platform.calls)
        assertTrue(checkNotNull(platform.signal).isCanceled)
        assertEquals(InvocationCode.CANCELLED_AFTER_DISPATCH, platform.terminalObservations.single().outcomeCode)
        assertTrue(platform.terminalObservations.single().recordId.isNotBlank())
    }

    @Test fun cancellationBeforeExecutorPlatformHandoffIsRecordedAsBeforeDispatch() = runTest {
        val terminalCodes = mutableListOf<InvocationCode>()
        lateinit var invocation: Deferred<InvocationOutcome>
        val executor = object : AndroidInvocationBridge.Executor {
            override fun execute(
                request: ExecuteAppFunctionRequest,
                cancellationSignal: CancellationSignal,
                receiver: OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException>,
                onDispatchStarted: () -> Unit,
            ) {
                val cancelled = CountDownLatch(1)
                Thread {
                    invocation.cancel()
                    cancelled.countDown()
                }.start()
                assertTrue(cancelled.await(2, TimeUnit.SECONDS))
            }
        }
        val scheduler = object : AndroidInvocationBridge.TerminalScheduler {
            override fun schedule(delayMillis: Long, runnable: Runnable) = Unit
            override fun cancel(runnable: Runnable) = Unit
        }

        invocation = async {
            AndroidInvocationBridge.invoke(
                selection = IssuedSelection("com.example.target", "create", FunctionScope.GLOBAL, true, "a".repeat(64)),
                descriptor = TestInvocationPlatform.defaultDescriptor(),
                encodedArguments = encodedEmptyArguments(),
                executor = executor,
                scheduler = scheduler,
                terminalObserver = AndroidInvocationBridge.TerminalObserver { terminalCodes += it.outcomeCode },
            )
        }
        yield()

        assertTrue(invocation.isCancelled)
        assertEquals(listOf(InvocationCode.CANCELLED_BEFORE_DISPATCH), terminalCodes)
    }

    @Test fun callbacksAndDecodeFailureChooseOneTerminalAndNeverReplay() = runTest {
        val success = TestInvocationPlatform(); val first = async { prepared(success).invoke() }; yield()
        success.succeed(response()); success.fail(AppFunctionException.ERROR_SYSTEM_ERROR)
        val outcome = first.await() as InvocationOutcome.Success
        assertEquals(outcome.diagnosticCorrelationId, success.terminalObservations.single().recordId)
        assertEquals(1, success.calls)

        val failing = TestInvocationPlatform().apply { forceDecodeFailure = true }; val second = async { prepared(failing).invoke() }; yield()
        failing.succeed(response())
        assertEquals(InvocationCode.RESPONSE_DECODE_FAILURE, (second.await() as InvocationOutcome.UncertainAfterDispatch).code)
        assertEquals(1, failing.calls)
    }

    @Test fun consumedStaleCallCannotRetryAndFreshPreparationIsTheOnlyNewDispatch() = runTest {
        val stale = TestInvocationPlatform().apply { fresh = TestInvocationPlatform.Fresh.STALE }
        val stalePrepared = prepared(stale)

        assertEquals(InvocationCode.STALE_SELECTION, (stalePrepared.invoke() as InvocationOutcome.LocalRejection).code)
        assertEquals(InvocationCode.PREPARED_CALL_UNAVAILABLE, (stalePrepared.invoke() as InvocationOutcome.LocalRejection).code)
        assertEquals(1, stale.rechecks)
        assertEquals(0, stale.calls)

        val platform = TestInvocationPlatform()
        val client = platform.client(ApplicationProvider.getApplicationContext())
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(session.snapshot.functions.single()) as SelectionOutcome.Chosen).function
        val first = async { (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation.invoke() }
        yield()
        platform.fail(AppFunctionException.ERROR_SYSTEM_ERROR)
        assertTrue(first.await() is InvocationOutcome.ProviderFailure)
        assertEquals(1, platform.calls)

        val second = async { (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation.invoke() }
        yield()
        assertEquals(2, platform.calls)
        assertEquals(2, platform.rechecks)
        platform.succeed(response())
        assertTrue(second.await() is InvocationOutcome.Success)
    }

    @Test fun watchdogAndFreshnessFailuresDoNotDispatch() = runTest {
        val timeout = TestInvocationPlatform(); val pending = async { prepared(timeout).invoke() }; yield()
        timeout.advanceBy(30_000)
        assertEquals(InvocationCode.TERMINAL_TIMEOUT, (pending.await() as InvocationOutcome.UncertainAfterDispatch).code)
        assertEquals(1, timeout.calls)

        val stale = TestInvocationPlatform().apply { fresh = TestInvocationPlatform.Fresh.STALE }
        assertEquals(InvocationCode.STALE_SELECTION, (prepared(stale).invoke() as InvocationOutcome.LocalRejection).code)
        assertEquals(0, stale.calls); assertEquals(1, stale.rechecks)
    }

    @Test fun closedProviderAndSynchronousFailureRemainCorrelated() = runTest {
        val platform = TestInvocationPlatform().apply { throwBeforeReturn = true }
        val invocation = async { prepared(platform).invoke() }; yield()
        assertEquals(InvocationCode.POST_DISPATCH_EXCEPTION, (invocation.await() as InvocationOutcome.UncertainAfterDispatch).code)
        assertEquals(1, platform.calls)
        assertEquals(InvocationCode.PROVIDER_UNKNOWN, platform.providerFailureForCode(-99).code)
        assertEquals(InvocationCode.POST_DISPATCH_EXCEPTION, platform.postDispatchException().code)
    }

    private suspend fun prepared(platform: TestInvocationPlatform) = run {
        val client = platform.client(ApplicationProvider.getApplicationContext())
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(session.snapshot.functions.single()) as SelectionOutcome.Chosen).function
        (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
    }
    private fun response() = ExecuteAppFunctionResponse(GenericDocument.Builder<GenericDocument.Builder<*>>("n", "id", "s").build())

    private fun encodedEmptyArguments() = (AndroidArgumentCodec.encode(
        TestInvocationPlatform.metadata(),
        PortableValue.Object(emptyMap()),
    ) as AndroidArgumentCodec.Result.Encoded).data
}
