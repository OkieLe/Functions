package io.github.ole.functions.android.internal.invocation

import android.content.Context
import androidx.appfunctions.AppFunctionData
import io.github.ole.functions.android.internal.authorization.AndroidSelectionVerifier
import io.github.ole.functions.android.internal.authorization.ExactRecheck
import io.github.ole.functions.android.internal.authorization.IssuedSelection
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.invocation.InvocationOutcome

/** Narrow invocation seam used by the workflow coordinator. */
internal interface AndroidInvocationPort {
    suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck

    suspend fun dispatch(
        context: Context,
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        encodedArguments: AppFunctionData,
        terminalObserver: AndroidInvocationBridge.TerminalObserver?,
    ): InvocationOutcome
}

/** Production adapter for invocation freshness verification and direct dispatch. */
internal object ProductionAndroidInvocationPort : AndroidInvocationPort {
    override suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck =
        AndroidSelectionVerifier.recheckExact(context, selection)

    override suspend fun dispatch(
        context: Context,
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        encodedArguments: AppFunctionData,
        terminalObserver: AndroidInvocationBridge.TerminalObserver?,
    ): InvocationOutcome =
        AndroidInvocationBridge.invoke(context, selection, descriptor, encodedArguments, terminalObserver)
}
