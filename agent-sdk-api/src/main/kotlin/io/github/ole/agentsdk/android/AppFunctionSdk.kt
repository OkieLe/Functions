package io.github.ole.agentsdk.android

import android.content.Context
import androidx.annotation.RequiresApi
import io.github.ole.agentsdk.android.internal.AndroidSdkClientComposition
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration

/** Supported Android entry point for the portable staged SDK workflow. */
@RequiresApi(36)
object AppFunctionSdk {
    @JvmStatic
    fun create(context: Context): AppFunctionSdkClient =
        AndroidSdkClientComposition.create(context)

    @JvmStatic
    fun create(context: Context, configuration: DiagnosticsConfiguration): AppFunctionSdkClient =
        AndroidSdkClientComposition.create(context, configuration)
}
