package io.github.ole.funcexplorer

import android.content.Context
import androidx.annotation.RequiresApi
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.DiagnosticsConfiguration

/** The one production seam that gives Explorer a configured, supported public SDK client. */
object ExplorerSdkComposition {
    const val DIAGNOSTICS_NAMESPACE = "io.github.ole.funcexplorer.sdk-history.v1"

    @RequiresApi(36)
    fun create(context: Context): AppFunctionSdkClient = AppFunctionSdk.create(
        context.applicationContext,
        DiagnosticsConfiguration(namespace = DIAGNOSTICS_NAMESPACE),
    )
}
