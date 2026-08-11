package io.github.ole.functions.android

import android.content.Context
import androidx.annotation.RequiresApi
import io.github.ole.functions.android.internal.workflow.AndroidWorkflowEngine
import io.github.ole.functions.android.internal.workflow.StagedWorkflowClientAdapter
import io.github.ole.functions.android.internal.discovery.ProductionAndroidDiscoveryPort
import io.github.ole.functions.android.internal.invocation.ProductionAndroidInvocationPort
import io.github.ole.functions.api.AppFunctionSdkClient
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration

/** Supported Android entry point for the portable staged SDK workflow. */
@RequiresApi(36)
object AppFunctionSdk {
    @JvmStatic
    fun create(context: Context): AppFunctionSdkClient =
        create(context, DiagnosticsConfiguration())

    @JvmStatic
    fun create(context: Context, configuration: DiagnosticsConfiguration): AppFunctionSdkClient =
        StagedWorkflowClientAdapter(
            AndroidWorkflowEngine(
                context.applicationContext,
                ProductionAndroidDiscoveryPort,
                ProductionAndroidInvocationPort,
                configuration = configuration,
            ),
        )
}
