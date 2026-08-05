package io.github.ole.agentsdk.android.internal.invocation

import android.content.Context
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge
import io.github.ole.agentsdk.android.internal.AndroidInvocationDependencies
import io.github.ole.agentsdk.android.internal.ExactRecheck
import io.github.ole.agentsdk.android.internal.ProductionAndroidInvocationDependencies
import io.github.ole.agentsdk.android.internal.authority.IssuedSelection
import io.github.ole.agentsdk.api.ConfirmationSnapshot
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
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
        issuedRawMetadata: AppFunctionMetadata,
        arguments: PortableValue.Object,
        dependencies: AndroidInvocationDependencies = ProductionAndroidInvocationDependencies,
        capturePlan: AndroidInvocationBridge.CapturePlan = AndroidInvocationBridge.CapturePlan.disabled(),
        terminalObserver: AndroidInvocationBridge.TerminalObserver? = null,
    ): PreparedInvocation {
        val admitted = AtomicBoolean(false)
        return object : PreparedInvocation {
            override val confirmation = ConfirmationSnapshot(descriptor, arguments)

            override suspend fun invoke(): InvocationOutcome = if (!admitted.compareAndSet(false, true)) {
                InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
            } else {
                dispatch(
                    context, selection, descriptor, issuedRawMetadata, arguments, dependencies, capturePlan,
                    terminalObserver,
                )
            }
        }
    }

    /** The exact witness is rechecked directly before the one bridge admission. */
    suspend fun dispatch(
        context: Context,
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        issuedRawMetadata: AppFunctionMetadata,
        arguments: PortableValue.Object,
        dependencies: AndroidInvocationDependencies = ProductionAndroidInvocationDependencies,
        capturePlan: AndroidInvocationBridge.CapturePlan = AndroidInvocationBridge.CapturePlan.disabled(),
        terminalObserver: AndroidInvocationBridge.TerminalObserver? = null,
    ): InvocationOutcome = when (val fresh = dependencies.recheckExact(context, selection)) {
        ExactRecheck.Stale -> InvocationOutcome.LocalRejection(InvocationCode.STALE_SELECTION)
        is ExactRecheck.Availability -> InvocationOutcome.AvailabilityOrPolicy(fresh.code)
        ExactRecheck.Confirmed -> dependencies.dispatch(
            context, selection, issuedRawMetadata, descriptor, arguments, terminalObserver, capturePlan,
        )
    }
}
