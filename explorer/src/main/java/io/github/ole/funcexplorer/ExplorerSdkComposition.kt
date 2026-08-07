package io.github.ole.funcexplorer

import android.content.Context
import androidx.annotation.RequiresApi
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration

/** The one production seam that gives Explorer a configured, supported public SDK client. */
object ExplorerSdkComposition {
    const val DIAGNOSTICS_NAMESPACE = "io.github.ole.funcexplorer.sdk-history.v1"

    @RequiresApi(36)
    fun create(context: Context): AppFunctionSdkClient = configured { configuration ->
        AppFunctionSdk.create(context.applicationContext, configuration)
    }

    /** Keeps the stable diagnostics configuration testable without exposing Android transport. */
    fun configured(factory: (DiagnosticsConfiguration) -> AppFunctionSdkClient): AppFunctionSdkClient =
        factory(DiagnosticsConfiguration(namespace = DIAGNOSTICS_NAMESPACE))
}
