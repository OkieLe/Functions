package io.github.ole.functions.android.internal.invocation

import android.content.Context
import androidx.appfunctions.AppFunctionData
import io.github.ole.functions.android.internal.authorization.ExactRecheck
import io.github.ole.functions.android.internal.authorization.IssuedSelection
import io.github.ole.functions.api.preparation.ConfirmationSnapshot
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.invocation.InvocationCode
import io.github.ole.functions.api.invocation.InvocationOutcome
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.preparation.PreparedInvocation
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Sole admission point between an identity-issued selection and Android transport.  Each
 * prepared call owns its own guard; it is deliberately independent from bridge terminal races.
 */
internal object AndroidInvocationCoordinator {
    fun prepare(
        context: Context,
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        arguments: PortableValue.Object,
        encodedArguments: AppFunctionData,
        dependencies: AndroidInvocationPort = ProductionAndroidInvocationPort,
        terminalObserver: AndroidInvocationBridge.TerminalObserver? = null,
    ): PreparedInvocation {
        val admitted = AtomicBoolean(false)
        return object : PreparedInvocation {
            override val confirmation = ConfirmationSnapshot(descriptor, arguments)

            override suspend fun invoke(): InvocationOutcome = if (!admitted.compareAndSet(false, true)) {
                InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
            } else {
                dispatch(
                    context, selection, descriptor, encodedArguments, dependencies, terminalObserver,
                )
            }
        }
    }

    /** The exact witness is rechecked directly before the one bridge admission. */
    suspend fun dispatch(
        context: Context,
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        encodedArguments: AppFunctionData,
        dependencies: AndroidInvocationPort = ProductionAndroidInvocationPort,
        terminalObserver: AndroidInvocationBridge.TerminalObserver? = null,
    ): InvocationOutcome = when (val fresh = dependencies.recheckExact(context, selection)) {
        ExactRecheck.Stale -> InvocationOutcome.LocalRejection(InvocationCode.STALE_SELECTION)
        is ExactRecheck.Availability -> InvocationOutcome.AvailabilityOrPolicy(fresh.code)
        ExactRecheck.Confirmed -> dependencies.dispatch(
            context, selection, descriptor, encodedArguments, terminalObserver,
        )
    }
}
